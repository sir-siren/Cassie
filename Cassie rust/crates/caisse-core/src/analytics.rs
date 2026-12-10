use std::collections::BTreeMap;

use chrono::{Datelike, Local, NaiveDate, TimeZone, Timelike};
use num_bigint::BigInt;
use num_traits::{Signed, ToPrimitive, Zero};

use crate::models::{AnalyticsRange, CashCountRecord, CashFlowType, DenomSpec, INR_DENOMINATIONS};

#[derive(Debug, Clone)]
pub struct ChartBucket {
    pub label: String,
    pub value: BigInt,
    pub ratio: f32,
}

#[derive(Debug, Clone)]
pub struct TopDenomStat {
    pub spec: DenomSpec,
    pub total_pieces: BigInt,
    pub total_value: BigInt,
    pub ratio: f32,
}

#[derive(Debug, Clone)]
pub struct AnalyticsSnapshot {
    pub range: AnalyticsRange,
    pub slip_count: usize,
    pub total_cash_in: BigInt,
    pub total_cash_out: BigInt,
    pub net_flow: BigInt,
    pub total_count_only: BigInt,
    pub total_upi: BigInt,
    pub total_card: BigInt,
    pub total_bank: BigInt,
    pub total_pieces: BigInt,
    pub average_slip: BigInt,
    pub chart_title: String,
    pub chart_subtitle: String,
    pub buckets: Vec<ChartBucket>,
    pub top_denominations: Vec<TopDenomStat>,
}

impl AnalyticsSnapshot {
    pub fn total_digital(&self) -> BigInt {
        &self.total_upi + &self.total_card + &self.total_bank
    }

    pub fn total_all_channels(&self) -> BigInt {
        &self.total_cash_in + self.total_digital()
    }
}

const TODAY_HOUR_LABELS: [&str; 6] = ["12a", "4a", "8a", "12p", "4p", "8p"];
const MILLIS_PER_DAY: i64 = 86_400_000;

pub fn filter_records_for_range(
    range: AnalyticsRange,
    records: &[CashCountRecord],
    now_millis: i64,
) -> Vec<&CashCountRecord> {
    let Some(cutoff) = range_start_millis(range, now_millis) else {
        return records.iter().collect();
    };
    records
        .iter()
        .filter(|r| r.timestamp_millis >= cutoff)
        .collect()
}

pub fn range_start_millis(range: AnalyticsRange, now_millis: i64) -> Option<i64> {
    let dt = Local.timestamp_millis_opt(now_millis).single()?;
    let today_start = dt
        .date_naive()
        .and_hms_opt(0, 0, 0)?
        .and_local_timezone(Local)
        .earliest()?
        .timestamp_millis();

    match range {
        AnalyticsRange::Today => Some(today_start),
        AnalyticsRange::SevenDays => Some(start_of_days_ago(6, now_millis)),
        AnalyticsRange::ThirtyDays => Some(start_of_days_ago(29, now_millis)),
        AnalyticsRange::ThisMonth => {
            let month_first = NaiveDate::from_ymd_opt(dt.year(), dt.month(), 1)?;
            month_first
                .and_hms_opt(0, 0, 0)?
                .and_local_timezone(Local)
                .earliest()
                .map(|d| d.timestamp_millis())
        }
        AnalyticsRange::AllTime => None,
    }
}

pub fn compute_today_summary(
    records: &[CashCountRecord],
    now_millis: i64,
) -> (usize, BigInt, BigInt, BigInt) {
    let filtered = filter_records_for_range(AnalyticsRange::Today, records, now_millis);
    let mut cash_in = BigInt::zero();
    let mut cash_out = BigInt::zero();
    for r in &filtered {
        match r.flow_type {
            CashFlowType::CashIn => cash_in += &r.cash_total,
            CashFlowType::CashOut => cash_out += &r.cash_total,
            CashFlowType::CountOnly => {}
        }
    }
    let net = &cash_in - &cash_out;
    (filtered.len(), cash_in, cash_out, net)
}

pub fn compute_analytics(
    range: AnalyticsRange,
    all_records: &[CashCountRecord],
    now_millis: i64,
) -> AnalyticsSnapshot {
    let filtered = filter_records_for_range(range, all_records, now_millis);

    let mut total_cash_in = BigInt::zero();
    let mut total_cash_out = BigInt::zero();
    let mut total_count_only = BigInt::zero();
    let mut total_upi = BigInt::zero();
    let mut total_card = BigInt::zero();
    let mut total_bank = BigInt::zero();
    let mut total_pieces = BigInt::zero();
    let mut total_volume = BigInt::zero();
    let mut denom_totals: BTreeMap<&'static str, BigInt> = BTreeMap::new();

    for rec in &filtered {
        match rec.flow_type {
            CashFlowType::CashIn => total_cash_in += &rec.cash_total,
            CashFlowType::CashOut => total_cash_out += &rec.cash_total,
            CashFlowType::CountOnly => total_count_only += &rec.cash_total,
        }
        total_upi += &rec.upi_amount;
        total_card += &rec.card_amount;
        total_bank += &rec.bank_amount;
        total_pieces += &rec.total_pieces;
        total_volume += &rec.cash_total;

        for spec in INR_DENOMINATIONS {
            if let Some(qty) = rec.counts.get(spec.id)
                && qty.is_positive()
            {
                *denom_totals.entry(spec.id).or_insert_with(BigInt::zero) += qty;
            }
        }
    }

    let slip_count = filtered.len();
    let net_flow = &total_cash_in - &total_cash_out;
    let average_slip = if slip_count > 0 {
        &total_volume / BigInt::from(slip_count as u64)
    } else {
        BigInt::zero()
    };

    let (chart_title, chart_subtitle, buckets) = build_chart_buckets(range, &filtered, now_millis);
    let top_denominations = build_top_denoms(&denom_totals);

    AnalyticsSnapshot {
        range,
        slip_count,
        total_cash_in,
        total_cash_out,
        net_flow,
        total_count_only,
        total_upi,
        total_card,
        total_bank,
        total_pieces,
        average_slip,
        chart_title,
        chart_subtitle,
        buckets,
        top_denominations,
    }
}

fn build_chart_buckets(
    range: AnalyticsRange,
    records: &[&CashCountRecord],
    now_millis: i64,
) -> (String, String, Vec<ChartBucket>) {
    let dt_now = Local
        .timestamp_millis_opt(now_millis)
        .single()
        .unwrap_or_else(Local::now);

    let (title, subtitle, raw): (String, String, Vec<(String, BigInt)>) = match range {
        AnalyticsRange::Today => {
            let mut sums: [BigInt; 6] = std::array::from_fn(|_| BigInt::zero());
            for rec in records {
                if let Some(dt) = Local.timestamp_millis_opt(rec.timestamp_millis).single() {
                    let slot = (dt.hour() as usize / 4).min(5);
                    sums[slot] += rec.shift_grand_total();
                }
            }
            let raw = TODAY_HOUR_LABELS
                .iter()
                .zip(sums)
                .map(|(l, v)| ((*l).to_string(), v))
                .collect();
            (
                "Today's Cash Activity".to_string(),
                "4-hour intraday volume buckets".to_string(),
                raw,
            )
        }
        AnalyticsRange::SevenDays => {
            let today = dt_now.date_naive();
            let mut days: Vec<(NaiveDate, BigInt)> = (0..7)
                .rev()
                .filter_map(|offset| {
                    today
                        .checked_sub_days(chrono::Days::new(offset))
                        .map(|d| (d, BigInt::zero()))
                })
                .collect();
            for rec in records {
                if let Some(dt) = Local.timestamp_millis_opt(rec.timestamp_millis).single() {
                    let d = dt.date_naive();
                    if let Some((_, sum)) = days.iter_mut().find(|(day, _)| *day == d) {
                        *sum += rec.shift_grand_total();
                    }
                }
            }
            let raw = days
                .into_iter()
                .map(|(d, v)| (d.format("%a").to_string(), v))
                .collect();
            (
                "7-Day Daily Volume".to_string(),
                "Real calendar daily totals".to_string(),
                raw,
            )
        }
        AnalyticsRange::ThirtyDays => {
            let today = dt_now.date_naive();
            let mut sums: [BigInt; 6] = std::array::from_fn(|_| BigInt::zero());
            let mut labels: Vec<String> = Vec::with_capacity(6);
            for bucket in 0..6 {
                let start_ago = (5 - bucket) * 5 + 4;
                let end_ago = (5 - bucket) * 5;
                let start_d = today
                    .checked_sub_days(chrono::Days::new(start_ago as u64))
                    .unwrap_or(today);
                let end_d = today
                    .checked_sub_days(chrono::Days::new(end_ago as u64))
                    .unwrap_or(today);
                labels.push(format!("{}-{}", start_d.day(), end_d.day()));
            }
            for rec in records {
                if let Some(dt) = Local.timestamp_millis_opt(rec.timestamp_millis).single() {
                    let delta = (today - dt.date_naive()).num_days();
                    if (0..30).contains(&delta) {
                        let slot = (5 - (delta as usize / 5)).min(5);
                        sums[slot] += rec.shift_grand_total();
                    }
                }
            }
            let raw = labels.into_iter().zip(sums).collect();
            (
                "30-Day Rolling Volume".to_string(),
                "Six 5-day calendar windows".to_string(),
                raw,
            )
        }
        AnalyticsRange::ThisMonth => {
            let month_name = dt_now.format("%b %Y").to_string();
            let mut sums: [BigInt; 5] = std::array::from_fn(|_| BigInt::zero());
            let labels = ["1–7", "8–14", "15–21", "22–28", "29+"];
            for rec in records {
                if let Some(dt) = Local.timestamp_millis_opt(rec.timestamp_millis).single() {
                    let slot = ((dt.day().saturating_sub(1)) as usize / 7).min(4);
                    sums[slot] += rec.shift_grand_total();
                }
            }
            let raw = labels
                .iter()
                .zip(sums)
                .map(|(l, v)| ((*l).to_string(), v))
                .collect();
            (
                format!("{month_name} Weekly Breakdown"),
                "Real month-to-date weekly buckets".to_string(),
                raw,
            )
        }
        AnalyticsRange::AllTime => {
            let mut year_map: BTreeMap<i32, BigInt> = BTreeMap::new();
            let mut month_map: BTreeMap<(i32, u32), BigInt> = BTreeMap::new();
            for rec in records {
                if let Some(dt) = Local.timestamp_millis_opt(rec.timestamp_millis).single() {
                    let amt = rec.shift_grand_total();
                    *year_map.entry(dt.year()).or_insert_with(BigInt::zero) += &amt;
                    *month_map
                        .entry((dt.year(), dt.month()))
                        .or_insert_with(BigInt::zero) += amt;
                }
            }
            if year_map.len() > 1 {
                let raw = year_map
                    .into_iter()
                    .map(|(y, v)| (y.to_string(), v))
                    .collect();
                (
                    "All-Time Yearly Volume".to_string(),
                    "Real multi-year cash flow".to_string(),
                    raw,
                )
            } else {
                let mut months = Vec::with_capacity(6);
                let mut cur_y = dt_now.year();
                let mut cur_m = dt_now.month();
                for _ in 0..6 {
                    let val = month_map
                        .get(&(cur_y, cur_m))
                        .cloned()
                        .unwrap_or_else(BigInt::zero);
                    let label = NaiveDate::from_ymd_opt(cur_y, cur_m, 1)
                        .map(|d| d.format("%b").to_string())
                        .unwrap_or_else(|| format!("M{cur_m}"));
                    months.push((label, val));
                    if cur_m == 1 {
                        cur_m = 12;
                        cur_y -= 1;
                    } else {
                        cur_m -= 1;
                    }
                }
                months.reverse();
                (
                    "All-Time Monthly Trend".to_string(),
                    "Real 6-month calendar volume".to_string(),
                    months,
                )
            }
        }
    };

    let max_val = raw
        .iter()
        .map(|(_, v)| v)
        .max()
        .cloned()
        .unwrap_or_else(BigInt::zero);

    let buckets = raw
        .into_iter()
        .map(|(label, value)| {
            let ratio = bigint_ratio(&value, &max_val);
            ChartBucket {
                label,
                value,
                ratio,
            }
        })
        .collect();

    (title, subtitle, buckets)
}

fn build_top_denoms(totals: &BTreeMap<&'static str, BigInt>) -> Vec<TopDenomStat> {
    let mut stats: Vec<(DenomSpec, BigInt, BigInt)> = INR_DENOMINATIONS
        .iter()
        .filter_map(|spec| {
            let pieces = totals.get(spec.id)?.clone();
            if !pieces.is_positive() {
                return None;
            }
            let val = &pieces * BigInt::from(spec.value);
            Some((*spec, pieces, val))
        })
        .collect();

    stats.sort_by(|a, b| b.2.cmp(&a.2));
    stats.truncate(5);

    let max_val = stats
        .first()
        .map(|(_, _, v)| v.clone())
        .unwrap_or_else(BigInt::zero);

    stats
        .into_iter()
        .map(|(spec, total_pieces, total_value)| {
            let ratio = bigint_ratio(&total_value, &max_val);
            TopDenomStat {
                spec,
                total_pieces,
                total_value,
                ratio,
            }
        })
        .collect()
}

pub fn frequent_parties(records: &[CashCountRecord], max_count: usize) -> Vec<String> {
    let mut freq: BTreeMap<String, (usize, i64)> = BTreeMap::new();
    for rec in records {
        let name = rec.party_name.trim();
        if name.is_empty() {
            continue;
        }
        let entry = freq.entry(name.to_string()).or_insert((0, 0));
        entry.0 += 1;
        entry.1 = entry.1.max(rec.timestamp_millis);
    }
    let mut ranked: Vec<(String, usize, i64)> =
        freq.into_iter().map(|(k, (c, ts))| (k, c, ts)).collect();
    ranked.sort_by(|a, b| b.1.cmp(&a.1).then_with(|| b.2.cmp(&a.2)));
    ranked
        .into_iter()
        .take(max_count)
        .map(|(k, _, _)| k)
        .collect()
}

#[derive(Debug, Clone)]
pub struct SlipDiffRow {
    pub spec: DenomSpec,
    pub qty_a: BigInt,
    pub qty_b: BigInt,
    pub qty_delta: BigInt,
    pub value_delta: BigInt,
}

#[derive(Debug, Clone)]
pub struct SlipComparison {
    pub total_delta: BigInt,
    pub pieces_delta: BigInt,
    pub rows: Vec<SlipDiffRow>,
}

pub fn compare_slips(slip_a: &CashCountRecord, slip_b: &CashCountRecord) -> SlipComparison {
    let mut rows = Vec::new();
    for spec in INR_DENOMINATIONS {
        let qa = slip_a
            .counts
            .get(spec.id)
            .cloned()
            .unwrap_or_else(BigInt::zero);
        let qb = slip_b
            .counts
            .get(spec.id)
            .cloned()
            .unwrap_or_else(BigInt::zero);
        if qa.is_zero() && qb.is_zero() {
            continue;
        }
        let qty_delta = &qb - &qa;
        let value_delta = &qty_delta * BigInt::from(spec.value);
        rows.push(SlipDiffRow {
            spec,
            qty_a: qa,
            qty_b: qb,
            qty_delta,
            value_delta,
        });
    }
    SlipComparison {
        total_delta: &slip_b.cash_total - &slip_a.cash_total,
        pieces_delta: &slip_b.total_pieces - &slip_a.total_pieces,
        rows,
    }
}

pub fn bigint_ratio(part: &BigInt, whole: &BigInt) -> f32 {
    if !part.is_positive() || !whole.is_positive() {
        return 0.0;
    }
    let scaled = (part * 1000u64) / whole;
    let clamped = scaled.to_u32().unwrap_or(1000).min(1000);
    (clamped as f32) / 1000.0
}

fn start_of_days_ago(days: i64, now_millis: i64) -> i64 {
    let approx = now_millis - days * MILLIS_PER_DAY;
    Local
        .timestamp_millis_opt(approx)
        .single()
        .and_then(|dt| dt.date_naive().and_hms_opt(0, 0, 0))
        .and_then(|ndt| ndt.and_local_timezone(Local).earliest())
        .map(|dt| dt.timestamp_millis())
        .unwrap_or(approx)
}
