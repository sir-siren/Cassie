use std::collections::BTreeMap;
use std::fs;
use std::path::{Path, PathBuf};

use directories::ProjectDirs;
use num_bigint::BigInt;
use serde::{Deserialize, Serialize};

use crate::models::{CalculationRecord, CashCountRecord, UserSettings, bigint_map_serde};

#[derive(Debug, Clone, Default, Serialize, Deserialize)]
pub struct PersistedStore {
    pub settings: UserSettings,
    #[serde(default, with = "bigint_map_serde")]
    pub active_counts: BTreeMap<String, BigInt>,
    #[serde(default)]
    pub active_target: String,
    #[serde(default)]
    pub active_party: String,
    #[serde(default)]
    pub active_remark: String,
    #[serde(default)]
    pub cash_history: Vec<CashCountRecord>,
    #[serde(default)]
    pub calc_history: Vec<CalculationRecord>,
    #[serde(default = "default_next_id")]
    pub next_id: i64,
}

fn default_next_id() -> i64 {
    1
}

pub fn app_data_dir() -> PathBuf {
    if let Some(dirs) = ProjectDirs::from("com", "cashcounter", "caisse") {
        let p = dirs.data_local_dir().to_path_buf();
        let _ = fs::create_dir_all(&p);
        return p;
    }
    let fallback = std::env::temp_dir().join("caisse_desktop_data");
    let _ = fs::create_dir_all(&fallback);
    fallback
}

pub fn exports_dir() -> PathBuf {
    let dir = app_data_dir().join("exports");
    let _ = fs::create_dir_all(&dir);
    dir
}

pub fn backups_dir() -> PathBuf {
    let dir = app_data_dir().join("backups");
    let _ = fs::create_dir_all(&dir);
    dir
}

pub fn store_file_path() -> PathBuf {
    app_data_dir().join("caisse_store_v3.json")
}

pub fn load_store() -> PersistedStore {
    load_store_from(&store_file_path())
}

pub fn load_store_from(path: &Path) -> PersistedStore {
    let Ok(bytes) = fs::read(path) else {
        return PersistedStore::default();
    };
    serde_json::from_slice(&bytes).unwrap_or_default()
}

pub fn save_store(store: &PersistedStore) -> Result<(), String> {
    save_store_to(&store_file_path(), store)
}

pub fn save_store_to(path: &Path, store: &PersistedStore) -> Result<(), String> {
    if let Some(parent) = path.parent() {
        fs::create_dir_all(parent).map_err(|e| format!("Could not create data folder: {e}"))?;
    }
    let payload =
        serde_json::to_vec_pretty(store).map_err(|e| format!("Could not serialize store: {e}"))?;
    let tmp = path.with_extension("json.tmp");
    fs::write(&tmp, &payload).map_err(|e| format!("Could not write temp store: {e}"))?;
    if fs::rename(&tmp, path).is_err() {
        fs::write(path, &payload).map_err(|e| format!("Could not commit store: {e}"))?;
        let _ = fs::remove_file(&tmp);
    }
    Ok(())
}

pub fn write_export_bytes(filename: &str, bytes: &[u8]) -> Result<PathBuf, String> {
    let path = exports_dir().join(filename);
    fs::write(&path, bytes).map_err(|e| format!("Failed writing export: {e}"))?;
    Ok(path)
}

pub fn write_backup_string(filename: &str, json: &str) -> Result<PathBuf, String> {
    let path = backups_dir().join(filename);
    fs::write(&path, json.as_bytes()).map_err(|e| format!("Failed writing backup: {e}"))?;
    Ok(path)
}

pub fn list_backup_files() -> Vec<PathBuf> {
    let Ok(entries) = fs::read_dir(backups_dir()) else {
        return Vec::new();
    };
    let mut files: Vec<(std::time::SystemTime, PathBuf)> = entries
        .flatten()
        .filter_map(|e| {
            let p = e.path();
            if p.extension().and_then(|s| s.to_str()) == Some("caisse") {
                let modified = e
                    .metadata()
                    .and_then(|m| m.modified())
                    .unwrap_or(std::time::SystemTime::UNIX_EPOCH);
                Some((modified, p))
            } else {
                None
            }
        })
        .collect();
    files.sort_by_key(|a| std::cmp::Reverse(a.0));
    files.into_iter().map(|(_, p)| p).collect()
}
