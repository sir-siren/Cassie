use std::collections::{BTreeMap, VecDeque};

use chrono::{Local, TimeZone, Timelike};
use num_bigint::BigInt;
use num_traits::{Signed, Zero};

use crate::currency::format_whole;
use crate::models::{
    CashCountRecord, CashFlowType, INR_COINS, INR_DENOMINATIONS, INR_NOTES, WordsLanguage,
    find_denom, parse_bigint_str,
};
use crate::words::amount_in_words;

const MAX_UNDO_STEPS: usize = 20;

#[derive(Debug, Clone, PartialEq, Eq)]
pub enum VarianceStatus {
    NoTarget,
    ExactMatch,
    Excess(BigInt),
    Shortage(BigInt),
}

#[derive(Debug, Clone)]
pub struct CounterState {
    pub counts: BTreeMap<String, BigInt>,
    pub target_input: String,
    pub note_step: u64,
    pub coin_step: u64,
    pub flow_type: CashFlowType,
    pub shift_tag: String,
    pub party_name: String,
    pub remark: String,
    undo_stack: VecDeque<BTreeMap<String, BigInt>>,
    redo_stack: VecDeque<BTreeMap<String, BigInt>>,
}

impl Default for CounterState {
    fn default() -> Self {
        Self {
            counts: BTreeMap::new(),
            target_input: String::new(),
            note_step: 1,
            coin_step: 1,
            flow_type: CashFlowType::CountOnly,
            shift_tag: default_shift_tag_now().to_string(),
            party_name: String::new(),
            remark: String::new(),
            undo_stack: VecDeque::with_capacity(MAX_UNDO_STEPS),
            redo_stack: VecDeque::with_capacity(MAX_UNDO_STEPS),
        }
    }
}

pub fn default_shift_tag_now() -> &'static str {
    let hour = Local::now().hour();
    if hour < 15 {
        "Morning Shift"
    } else {
        "Evening Shift"
    }
}

impl CounterState {
    pub fn count_of(&self, denom_id: &str) -> BigInt {
        self.counts
            .get(denom_id)
            .cloned()
            .unwrap_or_else(BigInt::zero)
    }

    pub fn subtotal_of(&self, denom_id: &str) -> BigInt {
        let Some(spec) = find_denom(denom_id) else {
            return BigInt::zero();
        };
        self.count_of(denom_id) * BigInt::from(spec.value)
    }

    pub fn grand_total(&self) -> BigInt {
        let mut total = BigInt::zero();
        for spec in INR_DENOMINATIONS {
            if let Some(qty) = self.counts.get(spec.id)
                && qty.is_positive()
            {
                total += qty * BigInt::from(spec.value);
            }
        }
        total
    }

    pub fn notes_total(&self) -> BigInt {
        let mut total = BigInt::zero();
        for spec in INR_NOTES {
            if let Some(qty) = self.counts.get(spec.id)
                && qty.is_positive()
            {
                total += qty * BigInt::from(spec.value);
            }
        }
        total
    }

    pub fn coins_total(&self) -> BigInt {
        let mut total = BigInt::zero();
        for spec in INR_COINS {
            if let Some(qty) = self.counts.get(spec.id)
                && qty.is_positive()
            {
                total += qty * BigInt::from(spec.value);
            }
        }
        total
    }

    pub fn total_pieces(&self) -> BigInt {
        let mut pieces = BigInt::zero();
        for qty in self.counts.values() {
            if qty.is_positive() {
                pieces += qty;
            }
        }
        pieces
    }

    pub fn has_any_count(&self) -> bool {
        self.counts.values().any(Signed::is_positive)
    }

    pub fn target_amount(&self) -> Option<BigInt> {
        let val = parse_bigint_str(&self.target_input);
        if val.is_positive() { Some(val) } else { None }
    }

    pub fn variance_status(&self) -> VarianceStatus {
        let Some(target) = self.target_amount() else {
            return VarianceStatus::NoTarget;
        };
        let diff = self.grand_total() - target;
        if diff.is_zero() {
            VarianceStatus::ExactMatch
        } else if diff.is_positive() {
            VarianceStatus::Excess(diff)
        } else {
            VarianceStatus::Shortage(diff.abs())
        }
    }

    pub fn can_undo(&self) -> bool {
        !self.undo_stack.is_empty()
    }

    pub fn can_redo(&self) -> bool {
        !self.redo_stack.is_empty()
    }

    fn push_undo_snapshot(&mut self) {
        if self.undo_stack.len() >= MAX_UNDO_STEPS {
            self.undo_stack.pop_front();
        }
        self.undo_stack.push_back(self.counts.clone());
        self.redo_stack.clear();
    }

    pub fn increment(&mut self, denom_id: &str, delta: u64) {
        if delta == 0 || find_denom(denom_id).is_none() {
            return;
        }
        self.push_undo_snapshot();
        let entry = self
            .counts
            .entry(denom_id.to_string())
            .or_insert_with(BigInt::zero);
        *entry += BigInt::from(delta);
    }

    pub fn decrement(&mut self, denom_id: &str, delta: u64) {
        if delta == 0 {
            return;
        }
        let current = self.count_of(denom_id);
        if !current.is_positive() {
            return;
        }
        self.push_undo_snapshot();
        let next = current - BigInt::from(delta);
        if next.is_positive() {
            self.counts.insert(denom_id.to_string(), next);
        } else {
            self.counts.remove(denom_id);
        }
    }

    pub fn set_count(&mut self, denom_id: &str, raw_value: &str) {
        if find_denom(denom_id).is_none() {
            return;
        }
        let parsed = parse_bigint_str(raw_value);
        let current = self.count_of(denom_id);
        if parsed == current || (parsed <= BigInt::zero() && current.is_zero()) {
            return;
        }
        self.push_undo_snapshot();
        if parsed.is_positive() {
            self.counts.insert(denom_id.to_string(), parsed);
        } else {
            self.counts.remove(denom_id);
        }
    }

    pub fn undo(&mut self) -> bool {
        let Some(prev) = self.undo_stack.pop_back() else {
            return false;
        };
        if self.redo_stack.len() >= MAX_UNDO_STEPS {
            self.redo_stack.pop_front();
        }
        self.redo_stack.push_back(self.counts.clone());
        self.counts = prev;
        true
    }

    pub fn redo(&mut self) -> bool {
        let Some(next) = self.redo_stack.pop_back() else {
            return false;
        };
        if self.undo_stack.len() >= MAX_UNDO_STEPS {
            self.undo_stack.pop_front();
        }
        self.undo_stack.push_back(self.counts.clone());
        self.counts = next;
        true
    }

    pub fn clear_all(&mut self) {
        if self.has_any_count() {
            self.push_undo_snapshot();
        }
        self.counts.clear();
        self.target_input.clear();
        self.party_name.clear();
        self.remark.clear();
    }

    pub fn load_from_record(&mut self, record: &CashCountRecord) {
        self.push_undo_snapshot();
        self.counts = record.counts.clone();
        self.target_input = record
            .target_amount
            .as_ref()
            .filter(|v| v.is_positive())
            .map(|v| v.to_str_radix(10))
            .unwrap_or_default();
        self.flow_type = record.flow_type;
        self.party_name = record.party_name.clone();
        self.remark = record.remark.clone();
        if !record.shift_tag.is_empty() {
            self.shift_tag = record.shift_tag.clone();
        }
    }

    pub fn build_record(&self, id: i64, now_millis: i64) -> CashCountRecord {
        CashCountRecord {
            id,
            timestamp_millis: now_millis,
            counts: self
                .counts
                .iter()
                .filter(|(_, v)| v.is_positive())
                .map(|(k, v)| (k.clone(), v.clone()))
                .collect(),
            cash_total: self.grand_total(),
            total_pieces: self.total_pieces(),
            target_amount: self.target_amount(),
            flow_type: self.flow_type,
            party_name: self.party_name.trim().to_string(),
            remark: self.remark.trim().to_string(),
            shift_tag: self.shift_tag.trim().to_string(),
            upi_amount: BigInt::zero(),
            card_amount: BigInt::zero(),
            bank_amount: BigInt::zero(),
        }
    }
}

pub fn build_cash_slip_text(record: &CashCountRecord, language: WordsLanguage) -> String {
    let indian = language.uses_indian_grouping();
    let mut lines = Vec::with_capacity(20);
    lines.push("━━━ CAISSE CASH SLIP ━━━".to_string());
    lines.push(format!(
        "Date: {}",
        format_datetime(record.timestamp_millis)
    ));
    lines.push(format!("Type: {}", record.flow_type.label()));
    if !record.shift_tag.is_empty() {
        lines.push(format!("Shift: {}", record.shift_tag));
    }
    if !record.party_name.is_empty() {
        lines.push(format!("Party: {}", record.party_name));
    }
    if !record.remark.is_empty() {
        lines.push(format!("Remark: {}", record.remark));
    }
    lines.push("────────────────────────".to_string());

    for spec in INR_NOTES.iter().chain(INR_COINS.iter()) {
        if let Some(qty) = record.counts.get(spec.id)
            && qty.is_positive()
        {
            let sub = qty * BigInt::from(spec.value);
            lines.push(format!(
                "₹{:>3} {:<4} × {:<5} = {}",
                spec.label,
                spec.display_kind(),
                qty,
                format_whole(&sub, indian)
            ));
        }
    }

    lines.push("────────────────────────".to_string());
    lines.push(format!(
        "Total Cash: {} ({} pcs)",
        format_whole(&record.cash_total, indian),
        record.total_pieces
    ));
    if let Some(target) = record.target_amount.as_ref().filter(|v| v.is_positive()) {
        let diff = &record.cash_total - target;
        let status = if diff.is_zero() {
            "Exact Match".to_string()
        } else if diff.is_positive() {
            format!("Excess +{}", format_whole(&diff, indian))
        } else {
            format!("Shortage -{}", format_whole(&diff.abs(), indian))
        };
        lines.push(format!(
            "Target: {} ({status})",
            format_whole(target, indian)
        ));
    }
    lines.push(format!(
        "In Words: {}",
        amount_in_words(&record.cash_total, language)
    ));
    lines.join("\n")
}

pub fn format_datetime(timestamp_millis: i64) -> String {
    Local
        .timestamp_millis_opt(timestamp_millis)
        .single()
        .map(|dt| dt.format("%d %b %Y, %I:%M %p").to_string())
        .unwrap_or_else(|| "Unknown Date".to_string())
}
