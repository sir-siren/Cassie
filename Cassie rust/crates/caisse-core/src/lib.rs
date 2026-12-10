pub mod analytics;
pub mod backup;
pub mod calculator;
pub mod changelog;
pub mod counter;
pub mod currency;
pub mod export;
pub mod models;
pub mod storage;
pub mod words;

#[cfg(test)]
mod tests {
    use chrono::Local;
    use num_bigint::BigInt;

    use crate::analytics::{compare_slips, compute_analytics, frequent_parties};
    use crate::backup::{
        BackupEncodeResult, BackupImportResult, decode_backup, encode_encrypted_backup,
        encode_plain_backup,
    };
    use crate::calculator::{CalculatorState, EvalResult, evaluate_expression};
    use crate::counter::{CounterState, VarianceStatus, build_cash_slip_text};
    use crate::currency::{format_compact_rupee, format_whole};
    use crate::export::{
        export_history_csv, render_calc_history_pdf, render_cash_slip_pdf, render_cash_slip_png,
        sanitize_spreadsheet_cell,
    };
    use crate::models::{
        AnalyticsRange, CalculationRecord, CashFlowType, UserSettings, WordsLanguage,
    };
    use crate::storage::{PersistedStore, load_store_from, save_store_to};
    use crate::words::amount_in_words;

    #[test]
    fn formats_indian_and_international_currency() {
        assert_eq!(format_whole(&BigInt::from(1234567), true), "₹12,34,567");
        assert_eq!(format_whole(&BigInt::from(1234567), false), "₹1,234,567");
        assert_eq!(format_whole(&BigInt::from(-50000), true), "-₹50,000");
        assert_eq!(format_compact_rupee(&BigInt::from(250000), true), "₹2.5L");
    }

    #[test]
    fn converts_amount_in_words_all_five_languages() {
        let amt = BigInt::from(125500);
        assert_eq!(
            amount_in_words(&amt, WordsLanguage::EnIn),
            "One Lakh Twenty Five Thousand Five Hundred Rupees Only"
        );
        assert_eq!(
            amount_in_words(&amt, WordsLanguage::EnIntl),
            "One Hundred Twenty Five Thousand Five Hundred Rupees Only"
        );
        assert!(amount_in_words(&amt, WordsLanguage::Hindi).contains("लाख"));
        assert!(amount_in_words(&amt, WordsLanguage::Malayalam).contains("ലക്ഷം"));
        assert!(amount_in_words(&amt, WordsLanguage::Tamil).contains("லட்சம்"));
    }

    #[test]
    fn evaluates_exact_decimal_expressions_and_smart_percent() {
        assert_eq!(
            evaluate_expression("12+56"),
            EvalResult::Value(rust_decimal::Decimal::from(68))
        );
        assert_eq!(
            evaluate_expression("1000+18%"),
            EvalResult::Value(rust_decimal::Decimal::from(1180))
        );
        assert_eq!(
            evaluate_expression("1000-10%"),
            EvalResult::Value(rust_decimal::Decimal::from(900))
        );
        assert!(matches!(
            evaluate_expression("50/0"),
            EvalResult::Error("Cannot divide by 0")
        ));

        let mut calc = CalculatorState::default();
        assert!(!calc.has_input());
        calc.input_digit('2', true);
        calc.input_digit('5', true);
        calc.input_digit('0', true);
        assert!(calc.has_input());
        let res = calc.apply_add_gst(18, true);
        assert_eq!(res.map(|(_, r)| r), Some("295".to_string()));
    }

    #[test]
    fn counter_tracks_totals_undo_redo_and_variance() {
        let mut c = CounterState::default();
        c.increment("N500", 4);
        c.increment("C10", 5);
        assert_eq!(c.grand_total(), BigInt::from(2050));
        assert_eq!(c.total_pieces(), BigInt::from(9));

        c.target_input = "2050".to_string();
        assert_eq!(c.variance_status(), VarianceStatus::ExactMatch);

        c.target_input = "2000".to_string();
        assert_eq!(
            c.variance_status(),
            VarianceStatus::Excess(BigInt::from(50))
        );

        assert!(c.undo());
        assert_eq!(c.grand_total(), BigInt::from(2000));
        assert!(c.redo());
        assert_eq!(c.grand_total(), BigInt::from(2050));

        let rec = c.build_record(1, Local::now().timestamp_millis());
        let slip = build_cash_slip_text(&rec, WordsLanguage::EnIn);
        assert!(slip.contains("CAISSE CASH SLIP"));
        assert!(slip.contains("₹2,050"));
    }

    #[test]
    fn analytics_produces_real_buckets_for_every_range_and_slip_diff() {
        let now = Local::now().timestamp_millis();
        let mut c1 = CounterState::default();
        c1.increment("N500", 10);
        c1.flow_type = CashFlowType::CashIn;
        c1.party_name = "Ravi Traders".to_string();
        let r1 = c1.build_record(1, now);

        let mut c2 = CounterState::default();
        c2.increment("N500", 6);
        c2.increment("N100", 5);
        c2.flow_type = CashFlowType::CashOut;
        c2.party_name = "Ravi Traders".to_string();
        let r2 = c2.build_record(2, now - 86_400_000);

        let all = vec![r1.clone(), r2.clone()];
        for range in AnalyticsRange::ALL {
            let snap = compute_analytics(range, &all, now);
            assert!(!snap.buckets.is_empty());
        }

        let diff = compare_slips(&r1, &r2);
        assert_eq!(diff.total_delta, BigInt::from(-1500));
        assert_eq!(frequent_parties(&all, 5), vec!["Ravi Traders".to_string()]);
    }

    #[test]
    fn backup_v2_plain_and_v3_encrypted_roundtrip() {
        let now = Local::now().timestamp_millis();
        let mut c = CounterState::default();
        c.increment("N200", 5);
        c.party_name = "Gupta Stores".to_string();
        let rec = c.build_record(1, now);
        let calcs = vec![CalculationRecord {
            id: 1,
            expression: "100+18%".to_string(),
            result: "118".to_string(),
            timestamp_millis: now,
        }];
        let settings = UserSettings::default();

        let plain = encode_plain_backup(
            std::slice::from_ref(&rec),
            &calcs,
            Some(&settings),
            Some(&c.counts),
            now,
        );
        assert!(matches!(plain, BackupEncodeResult::Success { .. }));
        if let BackupEncodeResult::Success { json_content, .. } = plain {
            let decoded = decode_backup(json_content.as_bytes(), None);
            assert!(matches!(decoded, BackupImportResult::Success(_)));
            if let BackupImportResult::Success(bundle) = decoded {
                assert_eq!(bundle.cash_counts.len(), 1);
                assert_eq!(bundle.calculations.len(), 1);
                assert_eq!(bundle.cash_counts[0].cash_total, BigInt::from(1000));
            }
        }

        let enc = encode_encrypted_backup(
            std::slice::from_ref(&rec),
            &calcs,
            "strongpass123",
            Some(&settings),
            Some(&c.counts),
            now,
            10_000,
        );
        assert!(matches!(
            enc,
            BackupEncodeResult::Success {
                is_encrypted: true,
                ..
            }
        ));
        if let BackupEncodeResult::Success {
            json_content: enc_json,
            is_encrypted,
            ..
        } = enc
        {
            assert!(is_encrypted);
            assert_eq!(
                decode_backup(enc_json.as_bytes(), None),
                BackupImportResult::PassphraseRequired
            );
            assert!(matches!(
                decode_backup(enc_json.as_bytes(), Some("wrongpass")),
                BackupImportResult::Error(_)
            ));
            let dec = decode_backup(enc_json.as_bytes(), Some("strongpass123"));
            assert!(matches!(dec, BackupImportResult::Success(_)));
            if let BackupImportResult::Success(bundle) = dec {
                assert!(bundle.is_encrypted);
                assert_eq!(bundle.cash_counts[0].party_name, "Gupta Stores");
            }
        }
    }

    #[test]
    fn exports_pdf_png_csv_and_storage_atomic_roundtrip() {
        let now = Local::now().timestamp_millis();
        let mut c = CounterState::default();
        c.increment("N500", 3);
        c.party_name = "=HYPERLINK(\"bad\")".to_string();
        let rec = c.build_record(1, now);

        let csv = export_history_csv(std::slice::from_ref(&rec));
        assert!(csv.starts_with('\u{FEFF}'));
        assert!(sanitize_spreadsheet_cell("=SUM(A1)").starts_with('\''));

        let pdf = render_cash_slip_pdf(&rec, WordsLanguage::EnIn);
        assert!(pdf.starts_with(b"%PDF-1.4"));
        assert!(pdf.ends_with(b"%%EOF\n"));

        let png = render_cash_slip_png(&rec, WordsLanguage::EnIn);
        assert_eq!(&png[0..8], &[137, 80, 78, 71, 13, 10, 26, 10]);

        let calc_pdf = render_calc_history_pdf(&[CalculationRecord {
            id: 1,
            expression: "50×2".to_string(),
            result: "100".to_string(),
            timestamp_millis: now,
        }]);
        assert!(calc_pdf.starts_with(b"%PDF-1.4"));

        let tmp = std::env::temp_dir().join("caisse_test_store_v3.json");
        let store = PersistedStore {
            settings: UserSettings::default(),
            active_counts: c.counts.clone(),
            active_target: "1500".to_string(),
            active_party: "Test Shop".to_string(),
            active_remark: String::new(),
            cash_history: vec![rec],
            calc_history: Vec::new(),
            next_id: 2,
        };
        assert!(save_store_to(&tmp, &store).is_ok());
        let reloaded = load_store_from(&tmp);
        assert_eq!(reloaded.cash_history.len(), 1);
        assert_eq!(reloaded.active_target, "1500");
        let _ = std::fs::remove_file(&tmp);
    }
}
