use std::collections::BTreeMap;

use aes_gcm::aead::{Aead, KeyInit};
use aes_gcm::{Aes256Gcm, Nonce};
use base64::Engine;
use base64::engine::general_purpose::STANDARD as B64;
use hmac::Hmac;
use num_bigint::BigInt;
use num_traits::{Signed, Zero};
use pbkdf2::pbkdf2;
use rand::RngCore;
use serde::{Deserialize, Serialize};
use sha2::{Digest, Sha256, Sha512};

use crate::models::{
    CalculationRecord, CashCountRecord, CashFlowType, ThemeMode, UserSettings, WordsLanguage,
    parse_bigint_str,
};

pub const DEFAULT_PBKDF2_ITERATIONS: u32 = 120_000;
const MIN_PBKDF2_ITERATIONS: u32 = 10_000;
const MAX_PBKDF2_ITERATIONS: u32 = 600_000;
const MAX_BACKUP_BYTES: usize = 50 * 1024 * 1024;

#[derive(Debug, Clone, PartialEq, Eq)]
pub enum BackupEncodeResult {
    Success {
        json_content: String,
        cash_count_total: usize,
        calculation_total: usize,
        is_encrypted: bool,
    },
    Error(String),
}

#[derive(Debug, Clone, PartialEq, Eq)]
pub struct DecodedBackupBundle {
    pub exported_at_millis: i64,
    pub schema_version: u32,
    pub is_encrypted: bool,
    pub cash_counts: Vec<CashCountRecord>,
    pub calculations: Vec<CalculationRecord>,
    pub settings: Option<UserSettings>,
    pub active_counts: Option<BTreeMap<String, BigInt>>,
}

#[derive(Debug, Clone, PartialEq, Eq)]
pub enum BackupImportResult {
    Success(DecodedBackupBundle),
    PassphraseRequired,
    Error(String),
}

#[derive(Serialize, Deserialize)]
struct PayloadData {
    #[serde(default)]
    cash_counts: Vec<WireCashCount>,
    #[serde(default)]
    calculations: Vec<WireCalculation>,
    #[serde(default)]
    settings: Option<WireSettings>,
    #[serde(default)]
    active_counts: Option<BTreeMap<String, String>>,
}

#[derive(Serialize, Deserialize)]
struct WireCashCount {
    #[serde(default)]
    id: i64,
    timestamp: i64,
    #[serde(default)]
    counts: BTreeMap<String, String>,
    cash_total: String,
    #[serde(default)]
    total_pieces: String,
    #[serde(default)]
    target_amount: Option<String>,
    #[serde(default)]
    flow_type: String,
    #[serde(default)]
    party_name: String,
    #[serde(default)]
    remark: String,
    #[serde(default)]
    shift_tag: String,
    #[serde(default)]
    upi_amount: String,
    #[serde(default)]
    card_amount: String,
    #[serde(default)]
    bank_amount: String,
}

#[derive(Serialize, Deserialize)]
struct WireCalculation {
    #[serde(default)]
    id: i64,
    expression: String,
    result: String,
    timestamp: i64,
}

#[derive(Serialize, Deserialize)]
struct WireSettings {
    #[serde(default)]
    theme_mode: String,
    #[serde(default)]
    compact_rows: bool,
    #[serde(default = "default_true")]
    confirm_before_clear: bool,
    #[serde(default = "default_true")]
    show_amount_in_words: bool,
    #[serde(default = "default_true")]
    show_coins_section: bool,
    #[serde(default = "default_gst")]
    default_gst_rate: u8,
    #[serde(default)]
    words_language: String,
}

fn default_true() -> bool {
    true
}

fn default_gst() -> u8 {
    18
}

#[derive(Serialize, Deserialize)]
struct PlainEnvelopeV2 {
    app: String,
    schema_version: u32,
    exported_at: i64,
    integrity_sha256: String,
    data: PayloadData,
}

#[derive(Serialize, Deserialize)]
struct EncryptedEnvelopeV3 {
    app: String,
    schema_version: u32,
    exported_at: i64,
    encrypted: bool,
    kdf: String,
    iterations: u32,
    salt_b64: String,
    iv_b64: String,
    ciphertext_b64: String,
}

pub fn encode_plain_backup(
    cash_counts: &[CashCountRecord],
    calculations: &[CalculationRecord],
    settings: Option<&UserSettings>,
    active_counts: Option<&BTreeMap<String, BigInt>>,
    now_millis: i64,
) -> BackupEncodeResult {
    let data = build_payload(cash_counts, calculations, settings, active_counts);
    let data_json = match serde_json::to_string(&data) {
        Ok(j) => j,
        Err(e) => return BackupEncodeResult::Error(format!("Failed to serialize backup: {e}")),
    };
    let digest = sha256_hex(data_json.as_bytes());
    let env = PlainEnvelopeV2 {
        app: "caisse".to_string(),
        schema_version: 2,
        exported_at: now_millis,
        integrity_sha256: digest,
        data,
    };
    match serde_json::to_string_pretty(&env) {
        Ok(json_content) => BackupEncodeResult::Success {
            json_content,
            cash_count_total: cash_counts.len(),
            calculation_total: calculations.len(),
            is_encrypted: false,
        },
        Err(e) => BackupEncodeResult::Error(format!("Failed to encode backup JSON: {e}")),
    }
}

pub fn encode_encrypted_backup(
    cash_counts: &[CashCountRecord],
    calculations: &[CalculationRecord],
    passphrase: &str,
    settings: Option<&UserSettings>,
    active_counts: Option<&BTreeMap<String, BigInt>>,
    now_millis: i64,
    iterations: u32,
) -> BackupEncodeResult {
    let trimmed = passphrase.trim();
    if trimmed.len() < 4 {
        return BackupEncodeResult::Error("Passphrase must be at least 4 characters.".to_string());
    }
    let iter = iterations.clamp(MIN_PBKDF2_ITERATIONS, MAX_PBKDF2_ITERATIONS);
    let data = build_payload(cash_counts, calculations, settings, active_counts);
    let plaintext = match serde_json::to_vec(&data) {
        Ok(v) => v,
        Err(e) => return BackupEncodeResult::Error(format!("Failed to serialize payload: {e}")),
    };

    let mut salt = [0u8; 16];
    let mut iv = [0u8; 12];
    rand::thread_rng().fill_bytes(&mut salt);
    rand::thread_rng().fill_bytes(&mut iv);

    let mut key = [0u8; 32];
    let _ = pbkdf2::<Hmac<Sha512>>(trimmed.as_bytes(), &salt, iter, &mut key);

    let cipher = match Aes256Gcm::new_from_slice(&key) {
        Ok(c) => c,
        Err(e) => return BackupEncodeResult::Error(format!("Cipher init failed: {e}")),
    };
    let ciphertext = match cipher.encrypt(Nonce::from_slice(&iv), plaintext.as_slice()) {
        Ok(ct) => ct,
        Err(_) => return BackupEncodeResult::Error("AES-256-GCM encryption failed.".to_string()),
    };

    let env = EncryptedEnvelopeV3 {
        app: "caisse".to_string(),
        schema_version: 3,
        exported_at: now_millis,
        encrypted: true,
        kdf: "PBKDF2WithHmacSHA512".to_string(),
        iterations: iter,
        salt_b64: B64.encode(salt),
        iv_b64: B64.encode(iv),
        ciphertext_b64: B64.encode(ciphertext),
    };
    match serde_json::to_string_pretty(&env) {
        Ok(json_content) => BackupEncodeResult::Success {
            json_content,
            cash_count_total: cash_counts.len(),
            calculation_total: calculations.len(),
            is_encrypted: true,
        },
        Err(e) => BackupEncodeResult::Error(format!("Failed to write encrypted JSON: {e}")),
    }
}

pub fn decode_backup(raw_bytes: &[u8], passphrase: Option<&str>) -> BackupImportResult {
    if raw_bytes.is_empty() {
        return BackupImportResult::Error("Backup file is empty.".to_string());
    }
    if raw_bytes.len() > MAX_BACKUP_BYTES {
        return BackupImportResult::Error("Backup file exceeds 50 MB safety limit.".to_string());
    }

    let root: serde_json::Value = match serde_json::from_slice(raw_bytes) {
        Ok(v) => v,
        Err(e) => return BackupImportResult::Error(format!("Invalid backup file format: {e}")),
    };

    let app_id = root
        .get("app")
        .and_then(serde_json::Value::as_str)
        .unwrap_or("");
    if !app_id.eq_ignore_ascii_case("caisse") && !app_id.eq_ignore_ascii_case("cashcounter") {
        return BackupImportResult::Error("Not a valid Caisse backup file.".to_string());
    }

    let is_encrypted = root
        .get("encrypted")
        .and_then(serde_json::Value::as_bool)
        .unwrap_or(false);

    if is_encrypted {
        let env: EncryptedEnvelopeV3 = match serde_json::from_value(root) {
            Ok(e) => e,
            Err(e) => {
                return BackupImportResult::Error(format!("Corrupted encrypted header: {e}"));
            }
        };
        let Some(pass) = passphrase.map(str::trim).filter(|s| !s.is_empty()) else {
            return BackupImportResult::PassphraseRequired;
        };
        if !(MIN_PBKDF2_ITERATIONS..=MAX_PBKDF2_ITERATIONS).contains(&env.iterations) {
            return BackupImportResult::Error("Unsupported PBKDF2 iteration count.".to_string());
        }
        let salt = match B64.decode(&env.salt_b64) {
            Ok(s) if s.len() >= 8 => s,
            _ => return BackupImportResult::Error("Corrupted backup salt.".to_string()),
        };
        let iv = match B64.decode(&env.iv_b64) {
            Ok(v) if v.len() == 12 => v,
            _ => return BackupImportResult::Error("Corrupted AES-GCM IV.".to_string()),
        };
        let ciphertext = match B64.decode(&env.ciphertext_b64) {
            Ok(ct) => ct,
            Err(_) => {
                return BackupImportResult::Error("Corrupted ciphertext encoding.".to_string());
            }
        };

        let mut key = [0u8; 32];
        let _ = pbkdf2::<Hmac<Sha512>>(pass.as_bytes(), &salt, env.iterations, &mut key);
        let cipher = match Aes256Gcm::new_from_slice(&key) {
            Ok(c) => c,
            Err(_) => return BackupImportResult::Error("Failed to initialize cipher.".to_string()),
        };
        let plaintext = match cipher.decrypt(Nonce::from_slice(&iv), ciphertext.as_slice()) {
            Ok(pt) => pt,
            Err(_) => {
                return BackupImportResult::Error(
                    "Wrong passphrase or tampered backup file.".to_string(),
                );
            }
        };
        let data: PayloadData = match serde_json::from_slice(&plaintext) {
            Ok(d) => d,
            Err(e) => {
                return BackupImportResult::Error(format!("Decrypted payload invalid: {e}"));
            }
        };
        return BackupImportResult::Success(convert_payload(
            env.exported_at,
            env.schema_version,
            true,
            data,
        ));
    }

    let env: PlainEnvelopeV2 = match serde_json::from_value(root) {
        Ok(e) => e,
        Err(e) => return BackupImportResult::Error(format!("Corrupted plain backup: {e}")),
    };
    if !env.integrity_sha256.is_empty()
        && let Ok(re_ser) = serde_json::to_string(&env.data)
    {
        let computed = sha256_hex(re_ser.as_bytes());
        if !computed.eq_ignore_ascii_case(&env.integrity_sha256) {
            return BackupImportResult::Error(
                "Backup SHA-256 integrity check failed (file modified or corrupted).".to_string(),
            );
        }
    }
    BackupImportResult::Success(convert_payload(
        env.exported_at,
        env.schema_version,
        false,
        env.data,
    ))
}

fn build_payload(
    cash_counts: &[CashCountRecord],
    calculations: &[CalculationRecord],
    settings: Option<&UserSettings>,
    active_counts: Option<&BTreeMap<String, BigInt>>,
) -> PayloadData {
    PayloadData {
        cash_counts: cash_counts
            .iter()
            .map(|r| WireCashCount {
                id: r.id,
                timestamp: r.timestamp_millis,
                counts: r
                    .counts
                    .iter()
                    .filter(|(_, v)| v.is_positive())
                    .map(|(k, v)| (k.clone(), v.to_str_radix(10)))
                    .collect(),
                cash_total: r.cash_total.to_str_radix(10),
                total_pieces: r.total_pieces.to_str_radix(10),
                target_amount: r.target_amount.as_ref().map(|v| v.to_str_radix(10)),
                flow_type: r.flow_type.wire_code().to_string(),
                party_name: r.party_name.clone(),
                remark: r.remark.clone(),
                shift_tag: r.shift_tag.clone(),
                upi_amount: r.upi_amount.to_str_radix(10),
                card_amount: r.card_amount.to_str_radix(10),
                bank_amount: r.bank_amount.to_str_radix(10),
            })
            .collect(),
        calculations: calculations
            .iter()
            .map(|c| WireCalculation {
                id: c.id,
                expression: c.expression.clone(),
                result: c.result.clone(),
                timestamp: c.timestamp_millis,
            })
            .collect(),
        settings: settings.map(|s| WireSettings {
            theme_mode: match s.theme_mode {
                ThemeMode::Light => "LIGHT".to_string(),
                ThemeMode::Dark => "DARK".to_string(),
                ThemeMode::System => "SYSTEM".to_string(),
            },
            compact_rows: s.compact_rows,
            confirm_before_clear: s.confirm_before_clear,
            show_amount_in_words: s.show_amount_in_words,
            show_coins_section: s.show_coins_section,
            default_gst_rate: s.default_gst_rate,
            words_language: s.words_language.wire_code().to_string(),
        }),
        active_counts: active_counts.map(|m| {
            m.iter()
                .filter(|(_, v)| v.is_positive())
                .map(|(k, v)| (k.clone(), v.to_str_radix(10)))
                .collect()
        }),
    }
}

fn convert_payload(
    exported_at: i64,
    schema_version: u32,
    is_encrypted: bool,
    data: PayloadData,
) -> DecodedBackupBundle {
    let cash_counts = data
        .cash_counts
        .into_iter()
        .enumerate()
        .map(|(i, w)| {
            let mut counts = BTreeMap::new();
            for (k, v) in w.counts {
                let parsed = parse_bigint_str(&v);
                if parsed.is_positive() {
                    counts.insert(k, parsed);
                }
            }
            let total_pieces = if w.total_pieces.is_empty() {
                counts.values().fold(BigInt::zero(), |acc, x| acc + x)
            } else {
                parse_bigint_str(&w.total_pieces)
            };
            CashCountRecord {
                id: if w.id > 0 { w.id } else { (i + 1) as i64 },
                timestamp_millis: w.timestamp,
                counts,
                cash_total: parse_bigint_str(&w.cash_total),
                total_pieces,
                target_amount: w
                    .target_amount
                    .map(|s| parse_bigint_str(&s))
                    .filter(Signed::is_positive),
                flow_type: CashFlowType::from_wire_code(&w.flow_type),
                party_name: w.party_name,
                remark: w.remark,
                shift_tag: w.shift_tag,
                upi_amount: parse_bigint_str(&w.upi_amount),
                card_amount: parse_bigint_str(&w.card_amount),
                bank_amount: parse_bigint_str(&w.bank_amount),
            }
        })
        .collect();

    let calculations = data
        .calculations
        .into_iter()
        .enumerate()
        .map(|(i, c)| CalculationRecord {
            id: if c.id > 0 { c.id } else { (i + 1) as i64 },
            expression: c.expression,
            result: c.result,
            timestamp_millis: c.timestamp,
        })
        .collect();

    let settings = data.settings.map(|w| UserSettings {
        theme_mode: match w.theme_mode.to_ascii_uppercase().as_str() {
            "DARK" => ThemeMode::Dark,
            "SYSTEM" => ThemeMode::System,
            _ => ThemeMode::Light,
        },
        compact_rows: w.compact_rows,
        confirm_before_clear: w.confirm_before_clear,
        show_amount_in_words: w.show_amount_in_words,
        show_coins_section: w.show_coins_section,
        default_gst_rate: if [5, 12, 18, 28].contains(&w.default_gst_rate) {
            w.default_gst_rate
        } else {
            18
        },
        words_language: WordsLanguage::from_wire_code(&w.words_language),
        last_seen_version: crate::changelog::APP_VERSION.to_string(),
    });

    let active_counts = data.active_counts.map(|m| {
        m.into_iter()
            .filter_map(|(k, v)| {
                let p = parse_bigint_str(&v);
                if p.is_positive() { Some((k, p)) } else { None }
            })
            .collect()
    });

    DecodedBackupBundle {
        exported_at_millis: exported_at,
        schema_version,
        is_encrypted,
        cash_counts,
        calculations,
        settings,
        active_counts,
    }
}

fn sha256_hex(bytes: &[u8]) -> String {
    let hash = Sha256::digest(bytes);
    let mut out = String::with_capacity(64);
    for b in hash {
        out.push_str(&format!("{b:02x}"));
    }
    out
}
