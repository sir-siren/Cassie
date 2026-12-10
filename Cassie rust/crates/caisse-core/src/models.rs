use std::collections::BTreeMap;

use num_bigint::BigInt;
use num_traits::{Signed, Zero};
use serde::{Deserialize, Serialize};

/// Exact INR denomination specification matching Caisse Android v3.0.4.
#[derive(Debug, Clone, Copy, PartialEq, Eq)]
pub struct DenomSpec {
    pub id: &'static str,
    pub label: &'static str,
    pub value: u64,
    pub is_coin: bool,
    pub badge_light_hex: u32,
    pub badge_dark_hex: u32,
}

impl DenomSpec {
    pub const fn display_kind(self) -> &'static str {
        if self.is_coin { "Coin" } else { "Note" }
    }
}

pub const INR_DENOMINATIONS: [DenomSpec; 11] = [
    DenomSpec {
        id: "N500",
        label: "500",
        value: 500,
        is_coin: false,
        badge_light_hex: 0xD3F2E4,
        badge_dark_hex: 0x1A3B2E,
    },
    DenomSpec {
        id: "N200",
        label: "200",
        value: 200,
        is_coin: false,
        badge_light_hex: 0xFFE6C7,
        badge_dark_hex: 0x452C12,
    },
    DenomSpec {
        id: "N100",
        label: "100",
        value: 100,
        is_coin: false,
        badge_light_hex: 0xE6D8FF,
        badge_dark_hex: 0x2F1E52,
    },
    DenomSpec {
        id: "N50",
        label: "50",
        value: 50,
        is_coin: false,
        badge_light_hex: 0xD0F0FA,
        badge_dark_hex: 0x123947,
    },
    DenomSpec {
        id: "N20",
        label: "20",
        value: 20,
        is_coin: false,
        badge_light_hex: 0xE5F4C1,
        badge_dark_hex: 0x2D3C12,
    },
    DenomSpec {
        id: "N10",
        label: "10",
        value: 10,
        is_coin: false,
        badge_light_hex: 0xF3DFC8,
        badge_dark_hex: 0x3D2B1B,
    },
    DenomSpec {
        id: "C20",
        label: "20",
        value: 20,
        is_coin: true,
        badge_light_hex: 0xFFF2BF,
        badge_dark_hex: 0x3F3310,
    },
    DenomSpec {
        id: "C10",
        label: "10",
        value: 10,
        is_coin: true,
        badge_light_hex: 0xFDE4CF,
        badge_dark_hex: 0x3E2918,
    },
    DenomSpec {
        id: "C5",
        label: "5",
        value: 5,
        is_coin: true,
        badge_light_hex: 0xFCE1E4,
        badge_dark_hex: 0x401D22,
    },
    DenomSpec {
        id: "C2",
        label: "2",
        value: 2,
        is_coin: true,
        badge_light_hex: 0xDFECFF,
        badge_dark_hex: 0x1A2D4A,
    },
    DenomSpec {
        id: "C1",
        label: "1",
        value: 1,
        is_coin: true,
        badge_light_hex: 0xECEAE2,
        badge_dark_hex: 0x29292E,
    },
];

pub const INR_NOTES: &[DenomSpec] = INR_DENOMINATIONS.split_at(6).0;
pub const INR_COINS: &[DenomSpec] = INR_DENOMINATIONS.split_at(6).1;
pub const STEP_PRESETS: [u64; 4] = [1, 10, 50, 100];
pub const SUPPORTED_GST_RATES: [u8; 4] = [5, 12, 18, 28];

pub fn find_denom(id: &str) -> Option<DenomSpec> {
    INR_DENOMINATIONS.iter().copied().find(|d| d.id == id)
}

#[derive(Debug, Clone, Copy, PartialEq, Eq, Serialize, Deserialize, Default)]
pub enum ThemeMode {
    #[default]
    Light,
    Dark,
    System,
}

#[derive(Debug, Clone, Copy, PartialEq, Eq, Serialize, Deserialize, Default)]
pub enum WordsLanguage {
    #[default]
    EnIn,
    EnIntl,
    Hindi,
    Malayalam,
    Tamil,
}

impl WordsLanguage {
    pub const ALL: [Self; 5] = [
        Self::EnIn,
        Self::EnIntl,
        Self::Hindi,
        Self::Malayalam,
        Self::Tamil,
    ];

    pub const fn label(self) -> &'static str {
        match self {
            Self::EnIn => "English (Indian)",
            Self::EnIntl => "English (Intl)",
            Self::Hindi => "हिन्दी (Hindi)",
            Self::Malayalam => "മലയാളം (Malayalam)",
            Self::Tamil => "தமிழ் (Tamil)",
        }
    }

    pub const fn short_label(self) -> &'static str {
        match self {
            Self::EnIn => "EN (IN)",
            Self::EnIntl => "EN (INTL)",
            Self::Hindi => "HI",
            Self::Malayalam => "ML",
            Self::Tamil => "TA",
        }
    }

    pub const fn uses_indian_grouping(self) -> bool {
        !matches!(self, Self::EnIntl)
    }

    pub const fn wire_code(self) -> &'static str {
        match self {
            Self::EnIn => "EN_IN",
            Self::EnIntl => "EN_INTL",
            Self::Hindi => "HI",
            Self::Malayalam => "ML",
            Self::Tamil => "TA",
        }
    }

    pub fn from_wire_code(code: &str) -> Self {
        match code.trim().to_ascii_uppercase().as_str() {
            "EN_INTL" => Self::EnIntl,
            "HI" | "HINDI" => Self::Hindi,
            "ML" | "MALAYALAM" => Self::Malayalam,
            "TA" | "TAMIL" => Self::Tamil,
            _ => Self::EnIn,
        }
    }
}

#[derive(Debug, Clone, Copy, PartialEq, Eq, Serialize, Deserialize, Default)]
pub enum CashFlowType {
    #[default]
    CountOnly,
    CashIn,
    CashOut,
}

impl CashFlowType {
    pub const fn label(self) -> &'static str {
        match self {
            Self::CashIn => "Cash In",
            Self::CashOut => "Cash Out",
            Self::CountOnly => "Count",
        }
    }

    pub const fn wire_code(self) -> &'static str {
        match self {
            Self::CashIn => "CASH_IN",
            Self::CashOut => "CASH_OUT",
            Self::CountOnly => "COUNT_ONLY",
        }
    }

    pub fn from_wire_code(s: &str) -> Self {
        match s.trim().to_ascii_uppercase().as_str() {
            "CASH_IN" | "IN" => Self::CashIn,
            "CASH_OUT" | "OUT" => Self::CashOut,
            _ => Self::CountOnly,
        }
    }
}

#[derive(Debug, Clone, Copy, PartialEq, Eq, Serialize, Deserialize, Default)]
pub enum AnalyticsRange {
    Today,
    #[default]
    SevenDays,
    ThirtyDays,
    ThisMonth,
    AllTime,
}

impl AnalyticsRange {
    pub const ALL: [Self; 5] = [
        Self::Today,
        Self::SevenDays,
        Self::ThirtyDays,
        Self::ThisMonth,
        Self::AllTime,
    ];

    pub const fn label(self) -> &'static str {
        match self {
            Self::Today => "Today",
            Self::SevenDays => "7 Days",
            Self::ThirtyDays => "30 Days",
            Self::ThisMonth => "Month",
            Self::AllTime => "All Time",
        }
    }
}

#[derive(Debug, Clone, PartialEq, Eq, Serialize, Deserialize)]
pub struct UserSettings {
    pub theme_mode: ThemeMode,
    pub compact_rows: bool,
    pub confirm_before_clear: bool,
    pub show_amount_in_words: bool,
    pub show_coins_section: bool,
    pub default_gst_rate: u8,
    pub words_language: WordsLanguage,
    pub last_seen_version: String,
}

impl Default for UserSettings {
    fn default() -> Self {
        Self {
            theme_mode: ThemeMode::Light,
            compact_rows: false,
            confirm_before_clear: true,
            show_amount_in_words: true,
            show_coins_section: true,
            default_gst_rate: 18,
            words_language: WordsLanguage::EnIn,
            last_seen_version: crate::changelog::APP_VERSION.to_string(),
        }
    }
}

/// Persisted cash slip record (compatible with Android Caisse v3.0.4 schema).
#[derive(Debug, Clone, PartialEq, Eq, Serialize, Deserialize)]
pub struct CashCountRecord {
    pub id: i64,
    pub timestamp_millis: i64,
    #[serde(with = "bigint_map_serde")]
    pub counts: BTreeMap<String, BigInt>,
    #[serde(with = "bigint_serde")]
    pub cash_total: BigInt,
    #[serde(with = "bigint_serde")]
    pub total_pieces: BigInt,
    #[serde(with = "opt_bigint_serde")]
    pub target_amount: Option<BigInt>,
    pub flow_type: CashFlowType,
    pub party_name: String,
    pub remark: String,
    pub shift_tag: String,
    #[serde(with = "bigint_serde")]
    pub upi_amount: BigInt,
    #[serde(with = "bigint_serde")]
    pub card_amount: BigInt,
    #[serde(with = "bigint_serde")]
    pub bank_amount: BigInt,
}

impl CashCountRecord {
    pub fn digital_total(&self) -> BigInt {
        &self.upi_amount + &self.card_amount + &self.bank_amount
    }

    pub fn shift_grand_total(&self) -> BigInt {
        &self.cash_total + self.digital_total()
    }

    pub fn variance(&self) -> Option<BigInt> {
        self.target_amount
            .as_ref()
            .filter(|t| t.is_positive())
            .map(|t| &self.cash_total - t)
    }

    pub fn has_digital(&self) -> bool {
        self.upi_amount.is_positive()
            || self.card_amount.is_positive()
            || self.bank_amount.is_positive()
    }
}

#[derive(Debug, Clone, PartialEq, Eq, Serialize, Deserialize)]
pub struct CalculationRecord {
    pub id: i64,
    pub expression: String,
    pub result: String,
    pub timestamp_millis: i64,
}

pub fn parse_bigint_str(raw: &str) -> BigInt {
    let cleaned: String = raw
        .chars()
        .filter(|c| c.is_ascii_digit() || *c == '-')
        .collect();
    cleaned.parse::<BigInt>().unwrap_or_else(|_| BigInt::zero())
}

pub mod bigint_serde {
    use num_bigint::BigInt;
    use num_traits::Zero;
    use serde::{Deserialize, Deserializer, Serializer};

    pub fn serialize<S: Serializer>(val: &BigInt, serializer: S) -> Result<S::Ok, S::Error> {
        serializer.serialize_str(&val.to_str_radix(10))
    }

    pub fn deserialize<'de, D: Deserializer<'de>>(deserializer: D) -> Result<BigInt, D::Error> {
        let s = String::deserialize(deserializer)?;
        Ok(s.trim()
            .parse::<BigInt>()
            .unwrap_or_else(|_| BigInt::zero()))
    }
}

pub mod opt_bigint_serde {
    use num_bigint::BigInt;
    use serde::{Deserialize, Deserializer, Serializer};

    pub fn serialize<S: Serializer>(
        val: &Option<BigInt>,
        serializer: S,
    ) -> Result<S::Ok, S::Error> {
        match val {
            Some(v) => serializer.serialize_some(&v.to_str_radix(10)),
            None => serializer.serialize_none(),
        }
    }

    pub fn deserialize<'de, D: Deserializer<'de>>(
        deserializer: D,
    ) -> Result<Option<BigInt>, D::Error> {
        let opt = Option::<String>::deserialize(deserializer)?;
        Ok(opt.and_then(|s| s.trim().parse::<BigInt>().ok()))
    }
}

pub mod bigint_map_serde {
    use std::collections::BTreeMap;

    use num_bigint::BigInt;
    use num_traits::{Signed, Zero};
    use serde::{Deserialize, Deserializer, Serialize, Serializer};

    pub fn serialize<S: Serializer>(
        map: &BTreeMap<String, BigInt>,
        serializer: S,
    ) -> Result<S::Ok, S::Error> {
        let string_map: BTreeMap<&String, String> = map
            .iter()
            .filter(|(_, v)| v.is_positive())
            .map(|(k, v)| (k, v.to_str_radix(10)))
            .collect();
        string_map.serialize(serializer)
    }

    pub fn deserialize<'de, D: Deserializer<'de>>(
        deserializer: D,
    ) -> Result<BTreeMap<String, BigInt>, D::Error> {
        let raw = BTreeMap::<String, String>::deserialize(deserializer)?;
        let mut out = BTreeMap::new();
        for (k, v) in raw {
            let parsed = v
                .trim()
                .parse::<BigInt>()
                .unwrap_or_else(|_| BigInt::zero());
            if parsed.is_positive() {
                out.insert(k, parsed);
            }
        }
        Ok(out)
    }
}
