use std::fs;
use std::path::PathBuf;

use caisse_core::analytics::{AnalyticsSnapshot, compute_analytics, compute_today_summary};
use caisse_core::backup::{
    BackupEncodeResult, BackupImportResult, DEFAULT_PBKDF2_ITERATIONS, DecodedBackupBundle,
    decode_backup, encode_encrypted_backup, encode_plain_backup,
};
use caisse_core::calculator::CalculatorState;
use caisse_core::counter::{CounterState, build_cash_slip_text};
use caisse_core::export::{
    export_history_csv, export_single_slip_csv, render_calc_history_pdf, render_cash_slip_pdf,
    render_cash_slip_png, render_ledger_audit_pdf,
};
use caisse_core::models::{
    AnalyticsRange, CalculationRecord, CashCountRecord, CashFlowType, INR_DENOMINATIONS, ThemeMode,
    UserSettings, WordsLanguage,
};
use caisse_core::storage::{
    PersistedStore, list_backup_files, load_store, save_store, write_backup_string,
    write_export_bytes,
};
use chrono::Local;
use gpui::{ClipboardItem, Context, FocusHandle, KeyDownEvent};
use num_bigint::BigInt;

#[derive(Debug, Clone, Copy, PartialEq, Eq)]
pub enum AppTab {
    Counter,
    Calculator,
    History,
    Settings,
}

impl AppTab {
    pub const ALL: [Self; 4] = [
        Self::Counter,
        Self::Calculator,
        Self::History,
        Self::Settings,
    ];

    pub const fn label(self) -> &'static str {
        match self {
            Self::Counter => "Counter",
            Self::Calculator => "Calculator",
            Self::History => "History",
            Self::Settings => "Settings",
        }
    }

    pub const fn icon_glyph(self) -> &'static str {
        match self {
            Self::Counter => "₹",
            Self::Calculator => "±",
            Self::History => "◷",
            Self::Settings => "⚙",
        }
    }
}

#[derive(Debug, Clone, Copy, PartialEq, Eq)]
pub enum HistorySubTab {
    Ledger,
    Analytics,
}

#[derive(Debug, Clone, Copy, PartialEq, Eq)]
pub enum NoticeTone {
    Success,
    Info,
    Warning,
    Error,
}

#[derive(Debug, Clone)]
pub struct FailsafeNotice {
    pub title: String,
    pub detail: String,
    pub tone: NoticeTone,
}

#[derive(Debug, Clone, PartialEq, Eq)]
pub enum ActiveField {
    None,
    CounterTarget,
    CounterParty,
    CounterRemark,
    DenomQty(&'static str),
    HistorySearch,
    BackupPassphrase,
    RestorePath,
    RestorePassphrase,
}

#[derive(Debug, Clone)]
pub enum ActiveModal {
    None,
    ShareDrawer,
    ConfirmClearCounter,
    CalcTape,
    ConfirmClearCalcTape,
    SlipDetail(i64),
    SlipCompare { slip_a_id: i64, slip_b_id: i64 },
    WhatsNew { expanded: bool },
    BackupCreate,
    BackupRestore,
    ConfirmClearAllData,
}

pub struct CaisseApp {
    pub focus_handle: FocusHandle,
    pub active_tab: AppTab,
    pub settings: UserSettings,
    pub counter: CounterState,
    pub calculator: CalculatorState,

    pub cash_history: Vec<CashCountRecord>,
    pub calc_history: Vec<CalculationRecord>,
    pub next_id: i64,

    pub history_sub_tab: HistorySubTab,
    pub history_search: String,
    pub history_flow_filter: Option<CashFlowType>,
    pub analytics_range: AnalyticsRange,
    pub analytics_cache: Option<(AnalyticsRange, usize, AnalyticsSnapshot)>,

    pub active_field: ActiveField,
    pub active_modal: ActiveModal,
    pub whats_new_drag_start_y: Option<f32>,

    pub backup_encrypted: bool,
    pub backup_passphrase: String,
    pub restore_path_input: String,
    pub restore_passphrase: String,
    pub restore_preview: Option<DecodedBackupBundle>,
    pub available_backups: Vec<PathBuf>,

    pub failsafe_notice: Option<FailsafeNotice>,
}

impl CaisseApp {
    pub fn new(cx: &mut Context<Self>) -> Self {
        let store = load_store();
        let mut counter = CounterState::default();
        counter.counts = store.active_counts;
        counter.target_input = store.active_target;
        counter.party_name = store.active_party;
        counter.remark = store.active_remark;

        Self {
            focus_handle: cx.focus_handle(),
            active_tab: AppTab::Counter,
            settings: store.settings,
            counter,
            calculator: CalculatorState::default(),
            cash_history: store.cash_history,
            calc_history: store.calc_history,
            next_id: store.next_id.max(1),
            history_sub_tab: HistorySubTab::Ledger,
            history_search: String::new(),
            history_flow_filter: None,
            analytics_range: AnalyticsRange::SevenDays,
            analytics_cache: None,
            active_field: ActiveField::None,
            active_modal: ActiveModal::None,
            whats_new_drag_start_y: None,
            backup_encrypted: false,
            backup_passphrase: String::new(),
            restore_path_input: String::new(),
            restore_passphrase: String::new(),
            restore_preview: None,
            available_backups: Vec::new(),
            failsafe_notice: None,
        }
    }

    pub fn use_indian_grouping(&self) -> bool {
        self.settings.words_language.uses_indian_grouping()
    }

    pub fn show_notice(
        &mut self,
        title: impl Into<String>,
        detail: impl Into<String>,
        tone: NoticeTone,
    ) {
        self.failsafe_notice = Some(FailsafeNotice {
            title: title.into(),
            detail: detail.into(),
            tone,
        });
    }

    pub fn dismiss_notice(&mut self) {
        self.failsafe_notice = None;
    }

    pub fn persist(&mut self) {
        let store = PersistedStore {
            settings: self.settings.clone(),
            active_counts: self.counter.counts.clone(),
            active_target: self.counter.target_input.clone(),
            active_party: self.counter.party_name.clone(),
            active_remark: self.counter.remark.clone(),
            cash_history: self.cash_history.clone(),
            calc_history: self.calc_history.clone(),
            next_id: self.next_id,
        };
        if let Err(err) = save_store(&store) {
            self.show_notice("Storage Failsafe", err, NoticeTone::Error);
        }
    }

    pub fn invalidate_analytics(&mut self) {
        self.analytics_cache = None;
    }

    pub fn get_analytics_snapshot(&mut self) -> AnalyticsSnapshot {
        let range = self.analytics_range;
        let count = self.cash_history.len();
        if let Some((cached_range, cached_len, ref snap)) = self.analytics_cache
            && cached_range == range
            && cached_len == count
        {
            return snap.clone();
        }
        let now = Local::now().timestamp_millis();
        let snap = compute_analytics(range, &self.cash_history, now);
        self.analytics_cache = Some((range, count, snap.clone()));
        snap
    }

    pub fn today_ledger_summary(&self) -> (usize, BigInt, BigInt, BigInt) {
        compute_today_summary(&self.cash_history, Local::now().timestamp_millis())
    }

    pub fn filtered_ledger(&self) -> Vec<&CashCountRecord> {
        let query = self.history_search.trim().to_ascii_lowercase();
        self.cash_history
            .iter()
            .filter(|rec| {
                if let Some(flow) = self.history_flow_filter
                    && rec.flow_type != flow
                {
                    return false;
                }
                if query.is_empty() {
                    return true;
                }
                rec.party_name.to_ascii_lowercase().contains(&query)
                    || rec.remark.to_ascii_lowercase().contains(&query)
                    || rec.shift_tag.to_ascii_lowercase().contains(&query)
                    || rec.cash_total.to_str_radix(10).contains(&query)
            })
            .collect()
    }

    // -------------------------------------------------------------------------
    // Counter Actions
    // -------------------------------------------------------------------------

    pub fn counter_increment(&mut self, denom_id: &'static str, delta: u64) {
        self.counter.increment(denom_id, delta);
        self.persist();
    }

    pub fn counter_decrement(&mut self, denom_id: &'static str, delta: u64) {
        self.counter.decrement(denom_id, delta);
        self.persist();
    }

    pub fn counter_undo(&mut self) {
        if self.counter.undo() {
            self.persist();
        }
    }

    pub fn counter_redo(&mut self) {
        if self.counter.redo() {
            self.persist();
        }
    }

    pub fn request_clear_counter(&mut self) {
        if !self.counter.has_any_count()
            && self.counter.target_input.is_empty()
            && self.counter.party_name.is_empty()
        {
            return;
        }
        if self.settings.confirm_before_clear {
            self.active_modal = ActiveModal::ConfirmClearCounter;
        } else {
            self.counter.clear_all();
            self.persist();
            self.show_notice(
                "Counter Cleared",
                "All denomination counts reset to zero.",
                NoticeTone::Info,
            );
        }
    }

    pub fn confirm_clear_counter(&mut self) {
        self.counter.clear_all();
        self.active_modal = ActiveModal::None;
        self.persist();
        self.show_notice(
            "Counter Cleared",
            "Register reset safely.",
            NoticeTone::Info,
        );
    }

    pub fn save_counter_to_history(&mut self) {
        if !self.counter.has_any_count() {
            self.show_notice(
                "Nothing to Save",
                "Enter at least one note or coin before saving to History.",
                NoticeTone::Warning,
            );
            return;
        }
        let now = Local::now().timestamp_millis();
        let rec = self.counter.build_record(self.next_id, now);
        self.next_id += 1;
        self.cash_history.insert(0, rec);
        self.invalidate_analytics();
        self.persist();
        self.show_notice(
            "Saved to History",
            "Cash slip added to your daily ledger.",
            NoticeTone::Success,
        );
    }

    pub fn copy_current_slip(&mut self, cx: &mut Context<Self>) {
        if !self.counter.has_any_count() {
            self.show_notice(
                "Empty Register",
                "Count at least one denomination before copying.",
                NoticeTone::Warning,
            );
            return;
        }
        let rec = self
            .counter
            .build_record(0, Local::now().timestamp_millis());
        let text = build_cash_slip_text(&rec, self.settings.words_language);
        cx.write_to_clipboard(ClipboardItem::new_string(text));
        self.show_notice(
            "Copied to Clipboard",
            "Formatted cash slip copied cleanly.",
            NoticeTone::Success,
        );
    }

    pub fn export_current_slip_png(&mut self) {
        if !self.counter.has_any_count() {
            self.show_notice(
                "Empty Register",
                "Add counts before exporting an image.",
                NoticeTone::Warning,
            );
            return;
        }
        let rec = self
            .counter
            .build_record(0, Local::now().timestamp_millis());
        let bytes = render_cash_slip_png(&rec, self.settings.words_language);
        let name = format!("Caisse_Slip_{}.png", Local::now().format("%Y%m%d_%H%M%S"));
        match write_export_bytes(&name, &bytes) {
            Ok(path) => {
                self.active_modal = ActiveModal::None;
                self.show_notice(
                    "White-Theme Image Saved",
                    format!("Exported to {}", path.display()),
                    NoticeTone::Success,
                );
            }
            Err(err) => self.show_notice("Image Export Failed", err, NoticeTone::Error),
        }
    }

    pub fn export_current_slip_pdf(&mut self) {
        if !self.counter.has_any_count() {
            self.show_notice(
                "Empty Register",
                "Add counts before exporting a PDF.",
                NoticeTone::Warning,
            );
            return;
        }
        let rec = self
            .counter
            .build_record(0, Local::now().timestamp_millis());
        let bytes = render_cash_slip_pdf(&rec, self.settings.words_language);
        let name = format!("Caisse_Slip_{}.pdf", Local::now().format("%Y%m%d_%H%M%S"));
        match write_export_bytes(&name, &bytes) {
            Ok(path) => {
                self.active_modal = ActiveModal::None;
                self.show_notice(
                    "White-Theme PDF Saved",
                    format!("Exported to {}", path.display()),
                    NoticeTone::Success,
                );
            }
            Err(err) => self.show_notice("PDF Export Failed", err, NoticeTone::Error),
        }
    }

    pub fn export_current_slip_csv(&mut self) {
        if !self.counter.has_any_count() {
            self.show_notice(
                "Empty Register",
                "Add counts before exporting CSV.",
                NoticeTone::Warning,
            );
            return;
        }
        let rec = self
            .counter
            .build_record(0, Local::now().timestamp_millis());
        let csv = export_single_slip_csv(&rec);
        let name = format!("Caisse_Slip_{}.csv", Local::now().format("%Y%m%d_%H%M%S"));
        match write_export_bytes(&name, csv.as_bytes()) {
            Ok(path) => {
                self.active_modal = ActiveModal::None;
                self.show_notice(
                    "CSV File Saved",
                    format!("Exported to {}", path.display()),
                    NoticeTone::Success,
                );
            }
            Err(err) => self.show_notice("CSV Export Failed", err, NoticeTone::Error),
        }
    }

    // -------------------------------------------------------------------------
    // Calculator Actions
    // -------------------------------------------------------------------------

    pub fn calc_evaluate(&mut self) {
        let indian = self.use_indian_grouping();
        if let Some((expr, result)) = self.calculator.evaluate(indian) {
            self.push_calc_tape(expr, result);
        }
    }

    pub fn calc_add_gst(&mut self) {
        if !self.calculator.has_input() {
            return;
        }
        let indian = self.use_indian_grouping();
        let rate = self.settings.default_gst_rate;
        if let Some((expr, result)) = self.calculator.apply_add_gst(rate, indian) {
            self.push_calc_tape(expr, result);
        }
    }

    pub fn calc_round(&mut self) {
        if !self.calculator.has_input() {
            return;
        }
        let indian = self.use_indian_grouping();
        if let Some((expr, result)) = self.calculator.apply_round(indian) {
            self.push_calc_tape(expr, result);
        }
    }

    pub fn calc_set_as_target(&mut self) {
        if let Some(target) = self.calculator.target_whole_bigint() {
            self.counter.target_input = target.to_str_radix(10);
            self.active_tab = AppTab::Counter;
            self.persist();
            self.show_notice(
                "Target Updated",
                format!("Expected Cash target set to ₹{}", self.counter.target_input),
                NoticeTone::Success,
            );
        } else {
            self.show_notice(
                "No Positive Value",
                "Calculate a positive number to set as Target.",
                NoticeTone::Warning,
            );
        }
    }

    pub fn calc_copy_result(&mut self, cx: &mut Context<Self>) {
        let txt = self.calculator.display_primary(self.use_indian_grouping());
        cx.write_to_clipboard(ClipboardItem::new_string(txt.clone()));
        self.show_notice(
            "Copied Value",
            format!("Copied {txt} to clipboard."),
            NoticeTone::Success,
        );
    }

    pub fn request_clear_calc_tape(&mut self) {
        if self.calc_history.is_empty() {
            return;
        }
        if self.settings.confirm_before_clear {
            self.active_modal = ActiveModal::ConfirmClearCalcTape;
        } else {
            self.calc_history.clear();
            self.persist();
            self.show_notice(
                "Tape Cleared",
                "Calculation tape cleared.",
                NoticeTone::Info,
            );
        }
    }

    pub fn confirm_clear_calc_tape(&mut self) {
        self.calc_history.clear();
        self.active_modal = ActiveModal::None;
        self.persist();
        self.show_notice(
            "Tape Cleared",
            "All calculation history entries removed.",
            NoticeTone::Info,
        );
    }

    fn push_calc_tape(&mut self, expression: String, result: String) {
        self.calc_history.insert(
            0,
            CalculationRecord {
                id: self.next_id,
                expression,
                result,
                timestamp_millis: Local::now().timestamp_millis(),
            },
        );
        self.next_id += 1;
        if self.calc_history.len() > 200 {
            self.calc_history.truncate(200);
        }
        self.persist();
    }

    // -------------------------------------------------------------------------
    // History & Export Actions
    // -------------------------------------------------------------------------

    pub fn find_slip(&self, id: i64) -> Option<&CashCountRecord> {
        self.cash_history.iter().find(|r| r.id == id)
    }

    pub fn reload_slip_into_counter(&mut self, id: i64) {
        let Some(rec) = self.find_slip(id).cloned() else {
            return;
        };
        self.counter.load_from_record(&rec);
        self.active_modal = ActiveModal::None;
        self.active_tab = AppTab::Counter;
        self.persist();
        self.show_notice(
            "Slip Loaded",
            "Counts and metadata restored in Counter.",
            NoticeTone::Success,
        );
    }

    pub fn delete_slip(&mut self, id: i64) {
        self.cash_history.retain(|r| r.id != id);
        self.active_modal = ActiveModal::None;
        self.invalidate_analytics();
        self.persist();
        self.show_notice(
            "Slip Deleted",
            "Removed entry from ledger.",
            NoticeTone::Info,
        );
    }

    pub fn copy_slip_by_id(&mut self, id: i64, cx: &mut Context<Self>) {
        let Some(rec) = self.find_slip(id).cloned() else {
            return;
        };
        let txt = build_cash_slip_text(&rec, self.settings.words_language);
        cx.write_to_clipboard(ClipboardItem::new_string(txt));
        self.show_notice(
            "Slip Copied",
            "Cash slip copied to clipboard.",
            NoticeTone::Success,
        );
    }

    pub fn export_slip_pdf_by_id(&mut self, id: i64) {
        let Some(rec) = self.find_slip(id).cloned() else {
            return;
        };
        let bytes = render_cash_slip_pdf(&rec, self.settings.words_language);
        let name = format!("Caisse_Slip_{id}.pdf");
        match write_export_bytes(&name, &bytes) {
            Ok(path) => self.show_notice(
                "PDF Exported",
                format!("Saved to {}", path.display()),
                NoticeTone::Success,
            ),
            Err(err) => self.show_notice("PDF Export Failed", err, NoticeTone::Error),
        }
    }

    pub fn export_audit_pdf(&mut self) {
        let bytes = render_ledger_audit_pdf(
            &self.cash_history,
            "LEDGER AUDIT REPORT",
            self.use_indian_grouping(),
        );
        let name = format!("Caisse_Audit_{}.pdf", Local::now().format("%Y%m%d_%H%M%S"));
        match write_export_bytes(&name, &bytes) {
            Ok(path) => self.show_notice(
                "Audit PDF Ready",
                format!("Saved to {}", path.display()),
                NoticeTone::Success,
            ),
            Err(err) => self.show_notice("Audit PDF Failed", err, NoticeTone::Error),
        }
    }

    pub fn export_history_csv_file(&mut self) {
        let csv = export_history_csv(&self.cash_history);
        let name = format!("Caisse_Ledger_{}.csv", Local::now().format("%Y%m%d_%H%M%S"));
        match write_export_bytes(&name, csv.as_bytes()) {
            Ok(path) => self.show_notice(
                "History CSV Ready",
                format!("Saved to {}", path.display()),
                NoticeTone::Success,
            ),
            Err(err) => self.show_notice("CSV Export Failed", err, NoticeTone::Error),
        }
    }

    pub fn export_calc_tape_pdf(&mut self) {
        let bytes = render_calc_history_pdf(&self.calc_history);
        let name = format!(
            "Caisse_CalcTape_{}.pdf",
            Local::now().format("%Y%m%d_%H%M%S")
        );
        match write_export_bytes(&name, &bytes) {
            Ok(path) => self.show_notice(
                "Calc Tape PDF Ready",
                format!("Saved to {}", path.display()),
                NoticeTone::Success,
            ),
            Err(err) => self.show_notice("Calc PDF Failed", err, NoticeTone::Error),
        }
    }

    // -------------------------------------------------------------------------
    // Settings & Backup Actions
    // -------------------------------------------------------------------------

    pub fn set_theme_mode(&mut self, mode: ThemeMode) {
        self.settings.theme_mode = mode;
        self.persist();
    }

    pub fn set_compact_rows(&mut self, compact: bool) {
        self.settings.compact_rows = compact;
        self.persist();
    }

    pub fn set_words_language(&mut self, lang: WordsLanguage) {
        self.settings.words_language = lang;
        self.calculator.refresh_preview(self.use_indian_grouping());
        self.persist();
    }

    pub fn set_default_gst(&mut self, rate: u8) {
        self.settings.default_gst_rate = rate;
        self.persist();
    }

    pub fn open_backup_create_modal(&mut self) {
        self.backup_passphrase.clear();
        self.active_field = ActiveField::None;
        self.active_modal = ActiveModal::BackupCreate;
    }

    pub fn execute_create_backup(&mut self) {
        let now = Local::now().timestamp_millis();
        let res = if self.backup_encrypted {
            encode_encrypted_backup(
                &self.cash_history,
                &self.calc_history,
                &self.backup_passphrase,
                Some(&self.settings),
                Some(&self.counter.counts),
                now,
                DEFAULT_PBKDF2_ITERATIONS,
            )
        } else {
            encode_plain_backup(
                &self.cash_history,
                &self.calc_history,
                Some(&self.settings),
                Some(&self.counter.counts),
                now,
            )
        };
        match res {
            BackupEncodeResult::Success {
                json_content,
                cash_count_total,
                calculation_total,
                is_encrypted,
            } => {
                let tag = if is_encrypted { "enc_v3" } else { "v2" };
                let filename = format!(
                    "caisse_backup_{tag}_{}.caisse",
                    Local::now().format("%Y%m%d_%H%M%S")
                );
                match write_backup_string(&filename, &json_content) {
                    Ok(path) => {
                        self.backup_passphrase.clear();
                        self.active_modal = ActiveModal::None;
                        self.show_notice(
                            if is_encrypted {
                                "Encrypted Backup Created"
                            } else {
                                "Backup Created"
                            },
                            format!(
                                "{cash_count_total} slips, {calculation_total} calcs -> {}",
                                path.display()
                            ),
                            NoticeTone::Success,
                        );
                    }
                    Err(err) => self.show_notice("Backup Write Failed", err, NoticeTone::Error),
                }
            }
            BackupEncodeResult::Error(err) => {
                self.show_notice("Backup Error", err, NoticeTone::Error)
            }
        }
    }

    pub fn open_backup_restore_modal(&mut self) {
        self.available_backups = list_backup_files();
        self.restore_preview = None;
        self.restore_passphrase.clear();
        if let Some(latest) = self.available_backups.first() {
            self.restore_path_input = latest.display().to_string();
        } else {
            self.restore_path_input.clear();
        }
        self.active_field = ActiveField::None;
        self.active_modal = ActiveModal::BackupRestore;
    }

    pub fn inspect_restore_backup(&mut self) {
        let path = self.restore_path_input.trim();
        if path.is_empty() {
            self.show_notice(
                "Missing Path",
                "Select a .caisse backup file or enter its path.",
                NoticeTone::Warning,
            );
            return;
        }
        let bytes = match fs::read(path) {
            Ok(b) => b,
            Err(e) => {
                self.show_notice(
                    "File Read Error",
                    format!("Could not read backup: {e}"),
                    NoticeTone::Error,
                );
                return;
            }
        };
        let pass = if self.restore_passphrase.trim().is_empty() {
            None
        } else {
            Some(self.restore_passphrase.as_str())
        };
        match decode_backup(&bytes, pass) {
            BackupImportResult::Success(bundle) => {
                self.restore_preview = Some(bundle);
                self.show_notice(
                    "Backup Verified",
                    "Integrity check passed. Choose Merge or Replace.",
                    NoticeTone::Success,
                );
            }
            BackupImportResult::PassphraseRequired => {
                self.restore_preview = None;
                self.active_field = ActiveField::RestorePassphrase;
                self.show_notice(
                    "Encrypted Backup",
                    "Enter the passphrase to unlock this v3 backup.",
                    NoticeTone::Info,
                );
            }
            BackupImportResult::Error(err) => {
                self.restore_preview = None;
                self.show_notice("Restore Verification Failed", err, NoticeTone::Error);
            }
        }
    }

    pub fn apply_restore_bundle(&mut self, replace_existing: bool) {
        let Some(bundle) = self.restore_preview.take() else {
            return;
        };
        if replace_existing {
            self.cash_history = bundle.cash_counts;
            self.calc_history = bundle.calculations;
        } else {
            for mut rec in bundle.cash_counts {
                rec.id = self.next_id;
                self.next_id += 1;
                self.cash_history.push(rec);
            }
            self.cash_history
                .sort_by_key(|a| std::cmp::Reverse(a.timestamp_millis));
            for mut calc in bundle.calculations {
                calc.id = self.next_id;
                self.next_id += 1;
                self.calc_history.push(calc);
            }
            self.calc_history
                .sort_by_key(|a| std::cmp::Reverse(a.timestamp_millis));
        }
        if let Some(s) = bundle.settings {
            self.settings = s;
        }
        if let Some(counts) = bundle.active_counts {
            self.counter.counts = counts;
        }
        self.next_id = self
            .cash_history
            .iter()
            .map(|r| r.id)
            .chain(self.calc_history.iter().map(|c| c.id))
            .max()
            .unwrap_or(0)
            + 1;
        self.active_modal = ActiveModal::None;
        self.invalidate_analytics();
        self.persist();
        self.show_notice(
            "Backup Restored",
            if replace_existing {
                "Replaced local data with verified backup."
            } else {
                "Merged backup entries into your ledger."
            },
            NoticeTone::Success,
        );
    }

    pub fn clear_all_data(&mut self) {
        self.cash_history.clear();
        self.calc_history.clear();
        self.counter.clear_all();
        self.calculator.clear();
        self.active_modal = ActiveModal::None;
        self.invalidate_analytics();
        self.persist();
        self.show_notice(
            "All Data Cleared",
            "Ledger, tape, and active counts wiped cleanly.",
            NoticeTone::Info,
        );
    }

    // -------------------------------------------------------------------------
    // Hardware Keyboard Routing
    // -------------------------------------------------------------------------

    pub fn handle_key_down(&mut self, event: &KeyDownEvent, cx: &mut Context<Self>) -> bool {
        let key = event.keystroke.key.as_str();
        let ctrl_or_cmd = event.keystroke.modifiers.control || event.keystroke.modifiers.platform;

        if key == "escape" && !matches!(self.active_modal, ActiveModal::None) {
            self.active_modal = ActiveModal::None;
            self.active_field = ActiveField::None;
            return true;
        }

        if self.active_field != ActiveField::None {
            return self.handle_text_field_key(event, cx);
        }

        if ctrl_or_cmd && matches!(self.active_modal, ActiveModal::None) {
            match key {
                "1" => {
                    self.active_tab = AppTab::Counter;
                    return true;
                }
                "2" => {
                    self.active_tab = AppTab::Calculator;
                    return true;
                }
                "3" => {
                    self.active_tab = AppTab::History;
                    return true;
                }
                "4" => {
                    self.active_tab = AppTab::Settings;
                    return true;
                }
                "z" | "Z" if self.active_tab == AppTab::Counter => {
                    self.counter_undo();
                    return true;
                }
                "y" | "Y" if self.active_tab == AppTab::Counter => {
                    self.counter_redo();
                    return true;
                }
                "s" | "S" if self.active_tab == AppTab::Counter => {
                    self.save_counter_to_history();
                    return true;
                }
                _ => {}
            }
        }

        if self.active_tab == AppTab::Calculator && matches!(self.active_modal, ActiveModal::None) {
            let indian = self.use_indian_grouping();
            match key {
                "enter" | "=" => {
                    self.calc_evaluate();
                    return true;
                }
                "backspace" => {
                    self.calculator.backspace(indian);
                    return true;
                }
                "escape" | "delete" => {
                    self.calculator.clear();
                    return true;
                }
                _ => {}
            }
            if let Some(kc) = event.keystroke.key_char.as_deref()
                && let Some(ch) = kc.chars().next()
            {
                match ch {
                    '0'..='9' => {
                        self.calculator.input_digit(ch, indian);
                        return true;
                    }
                    '.' => {
                        self.calculator.input_dot(indian);
                        return true;
                    }
                    '+' | '-' | '*' | '/' => {
                        self.calculator.input_operator(ch, indian);
                        return true;
                    }
                    '%' => {
                        self.calculator.input_percent(indian);
                        return true;
                    }
                    _ => {}
                }
            }
        }

        false
    }

    fn handle_text_field_key(&mut self, event: &KeyDownEvent, cx: &mut Context<Self>) -> bool {
        let key = event.keystroke.key.as_str();
        let ctrl_or_cmd = event.keystroke.modifiers.control || event.keystroke.modifiers.platform;

        if key == "tab" {
            self.active_field = ActiveField::None;
            return false;
        }

        if key == "escape" {
            self.active_field = ActiveField::None;
            return true;
        }

        if ctrl_or_cmd
            && key.eq_ignore_ascii_case("v")
            && let Some(clip) = cx.read_from_clipboard().and_then(|c| c.text())
        {
            self.append_to_active_field(&clip);
            return true;
        }

        if key == "backspace" {
            self.backspace_active_field();
            return true;
        }

        if key == "enter" {
            match self.active_field {
                ActiveField::BackupPassphrase => self.execute_create_backup(),
                ActiveField::RestorePath | ActiveField::RestorePassphrase => {
                    self.inspect_restore_backup();
                }
                _ => self.active_field = ActiveField::None,
            }
            return true;
        }

        if let Some(kc) = event.keystroke.key_char.as_deref()
            && !ctrl_or_cmd
        {
            self.append_to_active_field(kc);
            return true;
        }

        false
    }

    fn append_to_active_field(&mut self, text: &str) {
        let clean: String = text.chars().filter(|c| !c.is_control()).collect();
        if clean.is_empty() {
            return;
        }
        match self.active_field {
            ActiveField::None => {}
            ActiveField::CounterTarget => {
                let digits: String = clean.chars().filter(char::is_ascii_digit).collect();
                if self.counter.target_input.len() + digits.len() <= 15 {
                    self.counter.target_input.push_str(&digits);
                    self.persist();
                }
            }
            ActiveField::CounterParty => {
                if self.counter.party_name.len() < 48 {
                    self.counter.party_name.push_str(&clean);
                    self.persist();
                }
            }
            ActiveField::CounterRemark => {
                if self.counter.remark.len() < 96 {
                    self.counter.remark.push_str(&clean);
                    self.persist();
                }
            }
            ActiveField::DenomQty(denom_id) => {
                let digits: String = clean.chars().filter(char::is_ascii_digit).collect();
                if digits.is_empty() {
                    return;
                }
                let mut cur = self.counter.count_of(denom_id).to_str_radix(10);
                if cur == "0" {
                    cur.clear();
                }
                if cur.len() + digits.len() <= 9 {
                    cur.push_str(&digits);
                    self.counter.set_count(denom_id, &cur);
                    self.persist();
                }
            }
            ActiveField::HistorySearch => {
                if self.history_search.len() < 48 {
                    self.history_search.push_str(&clean);
                }
            }
            ActiveField::BackupPassphrase => {
                if self.backup_passphrase.len() < 64 {
                    self.backup_passphrase.push_str(&clean);
                }
            }
            ActiveField::RestorePath => {
                if self.restore_path_input.len() < 260 {
                    self.restore_path_input.push_str(&clean);
                }
            }
            ActiveField::RestorePassphrase => {
                if self.restore_passphrase.len() < 64 {
                    self.restore_passphrase.push_str(&clean);
                }
            }
        }
    }

    fn backspace_active_field(&mut self) {
        match self.active_field {
            ActiveField::None => {}
            ActiveField::CounterTarget => {
                self.counter.target_input.pop();
                self.persist();
            }
            ActiveField::CounterParty => {
                self.counter.party_name.pop();
                self.persist();
            }
            ActiveField::CounterRemark => {
                self.counter.remark.pop();
                self.persist();
            }
            ActiveField::DenomQty(denom_id) => {
                let mut cur = self.counter.count_of(denom_id).to_str_radix(10);
                if cur != "0" {
                    cur.pop();
                    self.counter.set_count(denom_id, &cur);
                    self.persist();
                }
            }
            ActiveField::HistorySearch => {
                self.history_search.pop();
            }
            ActiveField::BackupPassphrase => {
                self.backup_passphrase.pop();
            }
            ActiveField::RestorePath => {
                self.restore_path_input.pop();
            }
            ActiveField::RestorePassphrase => {
                self.restore_passphrase.pop();
            }
        }
    }

    pub fn active_denom_count(&self) -> usize {
        INR_DENOMINATIONS
            .iter()
            .filter(|d| self.counter.count_of(d.id) > BigInt::from(0u8))
            .count()
    }
}
