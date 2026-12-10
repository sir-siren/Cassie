use std::cell::RefCell;
use std::collections::VecDeque;

use num_bigint::BigInt;
use num_traits::{Signed, Zero};
use rust_decimal::Decimal;

/// Bounded 128-entry LRU cache to avoid redundant allocations during 60fps GPUI repaints
/// on 8 GB DDR3 / Intel i3-3310 systems.
const CACHE_CAPACITY: usize = 128;

thread_local! {
    static FORMAT_CACHE: RefCell<VecDeque<(String, String)>> =
        RefCell::new(VecDeque::with_capacity(CACHE_CAPACITY));
}

pub fn format_whole(amount: &BigInt, use_indian: bool) -> String {
    let key = format!("W:{}:{}", u8::from(use_indian), amount);
    cached_or_compute(key, || {
        let negative = amount.is_negative();
        let abs_digits = amount.abs().to_str_radix(10);
        let grouped = group_digits(&abs_digits, use_indian);
        if negative {
            format!("-₹{grouped}")
        } else {
            format!("₹{grouped}")
        }
    })
}

pub fn format_signed_delta(delta: &BigInt, use_indian: bool) -> String {
    if delta.is_zero() {
        return "₹0".to_string();
    }
    let abs_digits = delta.abs().to_str_radix(10);
    let grouped = group_digits(&abs_digits, use_indian);
    if delta.is_positive() {
        format!("+₹{grouped}")
    } else {
        format!("-₹{grouped}")
    }
}

pub fn format_decimal_string(raw: &str, use_indian: bool) -> String {
    let trimmed = raw.trim();
    if trimmed.is_empty() {
        return "0".to_string();
    }
    let key = format!("D:{}:{trimmed}", u8::from(use_indian));
    cached_or_compute(key, || {
        let (negative, rest) = match trimmed.strip_prefix('-') {
            Some(r) => (true, r),
            None => (false, trimmed),
        };
        let (int_part, frac_part) = match rest.split_once('.') {
            Some((i, f)) => (i, Some(f)),
            None => (rest, None),
        };
        let grouped = group_digits(int_part, use_indian);
        let mut out = String::with_capacity(grouped.len() + 12);
        if negative {
            out.push('-');
        }
        out.push_str(&grouped);
        if let Some(frac) = frac_part
            && !frac.is_empty()
        {
            out.push('.');
            out.push_str(frac);
        }
        out
    })
}

pub fn format_decimal(value: Decimal, use_indian: bool) -> String {
    let normalized = value.normalize();
    let s = normalized.to_string();
    format_decimal_string(&s, use_indian)
}

pub fn format_compact_rupee(amount: &BigInt, use_indian: bool) -> String {
    let neg = amount.is_negative();
    let abs_val = amount.abs();
    let sign = if neg { "-" } else { "" };

    if use_indian {
        let crore = BigInt::from(10_000_000u64);
        let lakh = BigInt::from(100_000u64);
        let thousand = BigInt::from(1_000u64);
        if abs_val >= crore {
            let scaled = (&abs_val * 10u64) / &crore;
            return format!("{sign}₹{}Cr", format_tenths(&scaled));
        }
        if abs_val >= lakh {
            let scaled = (&abs_val * 10u64) / &lakh;
            return format!("{sign}₹{}L", format_tenths(&scaled));
        }
        if abs_val >= thousand {
            let scaled = (&abs_val * 10u64) / &thousand;
            return format!("{sign}₹{}k", format_tenths(&scaled));
        }
    } else {
        let billion = BigInt::from(1_000_000_000u64);
        let million = BigInt::from(1_000_000u64);
        let thousand = BigInt::from(1_000u64);
        if abs_val >= billion {
            let scaled = (&abs_val * 10u64) / &billion;
            return format!("{sign}₹{}B", format_tenths(&scaled));
        }
        if abs_val >= million {
            let scaled = (&abs_val * 10u64) / &million;
            return format!("{sign}₹{}M", format_tenths(&scaled));
        }
        if abs_val >= thousand {
            let scaled = (&abs_val * 10u64) / &thousand;
            return format!("{sign}₹{}k", format_tenths(&scaled));
        }
    }
    format_whole(amount, use_indian)
}

pub fn group_digits(digits: &str, use_indian: bool) -> String {
    let clean: String = digits.chars().filter(char::is_ascii_digit).collect();
    if clean.len() <= 3 {
        return if clean.is_empty() {
            "0".to_string()
        } else {
            clean
        };
    }

    let bytes = clean.as_bytes();
    let len = bytes.len();
    let mut out = String::with_capacity(len + len / 2);

    if use_indian {
        let split = len - 3;
        let head = &bytes[..split];
        let tail = &bytes[split..];
        let first_len = if head.len().is_multiple_of(2) { 2 } else { 1 };
        push_ascii(&mut out, &head[..first_len]);
        let mut idx = first_len;
        while idx < head.len() {
            out.push(',');
            push_ascii(&mut out, &head[idx..idx + 2]);
            idx += 2;
        }
        out.push(',');
        push_ascii(&mut out, tail);
    } else {
        let rem = len % 3;
        let first_len = if rem == 0 { 3 } else { rem };
        push_ascii(&mut out, &bytes[..first_len]);
        let mut idx = first_len;
        while idx < len {
            out.push(',');
            push_ascii(&mut out, &bytes[idx..idx + 3]);
            idx += 3;
        }
    }

    out
}

fn push_ascii(out: &mut String, slice: &[u8]) {
    for &b in slice {
        out.push(b as char);
    }
}

fn format_tenths(tenths: &BigInt) -> String {
    let whole = tenths / 10u64;
    let rem = tenths % 10u64;
    if rem.is_zero() {
        whole.to_str_radix(10)
    } else {
        format!("{whole}.{rem}")
    }
}

fn cached_or_compute<F: FnOnce() -> String>(key: String, f: F) -> String {
    FORMAT_CACHE.with(|cache| {
        let mut guard = cache.borrow_mut();
        if let Some(pos) = guard.iter().position(|(k, _)| *k == key)
            && let Some(entry) = guard.remove(pos)
        {
            let val = entry.1.clone();
            guard.push_back(entry);
            return val;
        }
        let val = f();
        if guard.len() >= CACHE_CAPACITY {
            guard.pop_front();
        }
        guard.push_back((key, val.clone()));
        val
    })
}
