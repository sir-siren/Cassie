use std::io::Write;

use flate2::Compression;
use flate2::write::ZlibEncoder;
use num_bigint::BigInt;
use num_traits::{Signed, Zero};

use crate::counter::format_datetime;
use crate::currency::format_whole;
use crate::models::{
    CalculationRecord, CashCountRecord, CashFlowType, INR_COINS, INR_NOTES, WordsLanguage,
};
use crate::words::amount_in_words;

// =============================================================================
// RFC-4180 CSV Exports with UTF-8 BOM + Spreadsheet Formula-Injection Sanitizer
// =============================================================================

pub fn sanitize_spreadsheet_cell(value: &str) -> String {
    let trimmed = value.trim_start();
    if trimmed.starts_with(['=', '+', '-', '@', '\t', '\r']) {
        format!("'{value}")
    } else {
        value.to_string()
    }
}

fn csv_escape(cell: &str) -> String {
    let safe = sanitize_spreadsheet_cell(cell);
    if safe.contains([',', '"', '\n', '\r']) {
        format!("\"{}\"", safe.replace('"', "\"\""))
    } else {
        safe
    }
}

pub fn export_single_slip_csv(record: &CashCountRecord) -> String {
    let mut out = String::from("\u{FEFF}Denomination,Kind,Quantity,Subtotal\r\n");
    for spec in INR_NOTES.iter().chain(INR_COINS.iter()) {
        if let Some(qty) = record.counts.get(spec.id)
            && qty.is_positive()
        {
            let sub = qty * BigInt::from(spec.value);
            out.push_str(&format!(
                "Rs. {},{},{},{}\r\n",
                spec.label,
                spec.display_kind(),
                qty,
                sub
            ));
        }
    }
    out.push_str(&format!(
        "\r\nTotal Cash,,{},{}\r\n",
        record.total_pieces, record.cash_total
    ));
    if !record.party_name.is_empty() {
        out.push_str(&format!("Party,{},,\r\n", csv_escape(&record.party_name)));
    }
    if !record.shift_tag.is_empty() {
        out.push_str(&format!("Shift,{},,\r\n", csv_escape(&record.shift_tag)));
    }
    if !record.remark.is_empty() {
        out.push_str(&format!("Remark,{},,\r\n", csv_escape(&record.remark)));
    }
    out
}

pub fn export_history_csv(records: &[CashCountRecord]) -> String {
    let mut out = String::from(
        "\u{FEFF}ID,Date,FlowType,Shift,Party,Remark,CashTotal,Pieces,Target,UPI,Card,Bank,GrandTotal\r\n",
    );
    for r in records {
        let target_str = r
            .target_amount
            .as_ref()
            .map(|v| v.to_str_radix(10))
            .unwrap_or_default();
        out.push_str(&format!(
            "{},{},{},{},{},{},{},{},{},{},{},{},{}\r\n",
            r.id,
            csv_escape(&format_datetime(r.timestamp_millis)),
            r.flow_type.label(),
            csv_escape(&r.shift_tag),
            csv_escape(&r.party_name),
            csv_escape(&r.remark),
            r.cash_total,
            r.total_pieces,
            target_str,
            r.upi_amount,
            r.card_amount,
            r.bank_amount,
            r.shift_grand_total(),
        ));
    }
    out
}

// =============================================================================
// Pure-Rust White-Theme A4 PDF Renderer (Zero External PDF Binaries Required)
// =============================================================================

pub fn render_cash_slip_pdf(record: &CashCountRecord, language: WordsLanguage) -> Vec<u8> {
    let indian = language.uses_indian_grouping();
    let mut stream = String::with_capacity(4096);

    // Pure white page background
    pdf_rect(&mut stream, 0.0, 0.0, 595.0, 842.0, (1.0, 1.0, 1.0), None);
    // Signature lime hero header (#CAED6F) with crisp ink border (#141414)
    pdf_rect(
        &mut stream,
        36.0,
        734.0,
        523.0,
        72.0,
        (0.792, 0.929, 0.435),
        Some((0.078, 0.078, 0.078, 1.4)),
    );
    pdf_text(
        &mut stream,
        52.0,
        778.0,
        20.0,
        true,
        (0.078, 0.078, 0.078),
        "CAISSE  |  CASH SLIP",
    );
    pdf_text(
        &mut stream,
        52.0,
        754.0,
        10.5,
        false,
        (0.18, 0.18, 0.18),
        &format!(
            "{}   |   {}   |   {}",
            format_datetime(record.timestamp_millis),
            record.flow_type.label(),
            if record.shift_tag.is_empty() {
                "Standard Shift"
            } else {
                &record.shift_tag
            }
        ),
    );

    // Warm cream summary box (#FFFBEE)
    let grand = record.shift_grand_total();
    pdf_rect(
        &mut stream,
        36.0,
        640.0,
        523.0,
        80.0,
        (1.0, 0.984, 0.933),
        Some((0.078, 0.078, 0.078, 1.2)),
    );
    pdf_text(
        &mut stream,
        52.0,
        698.0,
        9.5,
        true,
        (0.35, 0.35, 0.35),
        "GRAND TOTAL",
    );
    pdf_text(
        &mut stream,
        52.0,
        668.0,
        24.0,
        true,
        (0.078, 0.078, 0.078),
        &ascii_currency(&format_whole(&grand, indian)),
    );
    pdf_text(
        &mut stream,
        405.0,
        674.0,
        11.0,
        true,
        (0.078, 0.078, 0.078),
        &format!("PIECES: {}", record.total_pieces),
    );
    let words = amount_in_words(&record.cash_total, WordsLanguage::EnIn);
    let words_clipped: String = words.chars().take(84).collect();
    pdf_text(
        &mut stream,
        52.0,
        650.0,
        9.0,
        false,
        (0.32, 0.32, 0.32),
        &words_clipped,
    );

    // Optional party / target / remark metadata line
    let mut y = 614.0;
    if !record.party_name.is_empty() || !record.remark.is_empty() {
        let meta = format!(
            "Party: {}    |    Remark: {}",
            if record.party_name.is_empty() {
                "-"
            } else {
                &record.party_name
            },
            if record.remark.is_empty() {
                "-"
            } else {
                &record.remark
            }
        );
        pdf_text(&mut stream, 36.0, y, 10.0, false, (0.2, 0.2, 0.2), &meta);
        y -= 24.0;
    }

    // Denomination table header
    pdf_rect(
        &mut stream,
        36.0,
        y,
        523.0,
        24.0,
        (0.078, 0.078, 0.078),
        None,
    );
    pdf_text(
        &mut stream,
        48.0,
        y + 7.5,
        10.0,
        true,
        (1.0, 0.984, 0.933),
        "DENOMINATION",
    );
    pdf_text(
        &mut stream,
        195.0,
        y + 7.5,
        10.0,
        true,
        (1.0, 0.984, 0.933),
        "KIND",
    );
    pdf_text(
        &mut stream,
        300.0,
        y + 7.5,
        10.0,
        true,
        (1.0, 0.984, 0.933),
        "QUANTITY",
    );
    pdf_text(
        &mut stream,
        430.0,
        y + 7.5,
        10.0,
        true,
        (1.0, 0.984, 0.933),
        "SUBTOTAL",
    );
    y -= 24.0;

    let mut row_idx = 0usize;
    for spec in INR_NOTES.iter().chain(INR_COINS.iter()) {
        let Some(qty) = record.counts.get(spec.id) else {
            continue;
        };
        if !qty.is_positive() {
            continue;
        }
        if y < 90.0 {
            break;
        }
        let bg = if row_idx.is_multiple_of(2) {
            (1.0, 1.0, 1.0)
        } else {
            (0.968, 0.965, 0.945)
        };
        pdf_rect(
            &mut stream,
            36.0,
            y,
            523.0,
            24.0,
            bg,
            Some((0.82, 0.82, 0.80, 0.6)),
        );
        let sub = qty * BigInt::from(spec.value);
        pdf_text(
            &mut stream,
            48.0,
            y + 7.5,
            10.5,
            true,
            (0.078, 0.078, 0.078),
            &format!("Rs. {}", spec.label),
        );
        pdf_text(
            &mut stream,
            195.0,
            y + 7.5,
            10.0,
            false,
            (0.32, 0.32, 0.32),
            spec.display_kind(),
        );
        pdf_text(
            &mut stream,
            300.0,
            y + 7.5,
            10.5,
            false,
            (0.078, 0.078, 0.078),
            &qty.to_str_radix(10),
        );
        pdf_text(
            &mut stream,
            430.0,
            y + 7.5,
            10.5,
            true,
            (0.078, 0.078, 0.078),
            &ascii_currency(&format_whole(&sub, indian)),
        );
        y -= 24.0;
        row_idx += 1;
    }

    pdf_text(
        &mut stream,
        36.0,
        40.0,
        8.5,
        false,
        (0.45, 0.45, 0.45),
        "Generated by Caisse v3.0.4 Desktop (White Theme Print Export)",
    );

    wrap_single_page_pdf(&stream)
}

pub fn render_ledger_audit_pdf(
    records: &[CashCountRecord],
    title: &str,
    use_indian: bool,
) -> Vec<u8> {
    let mut stream = String::with_capacity(4096);
    pdf_rect(&mut stream, 0.0, 0.0, 595.0, 842.0, (1.0, 1.0, 1.0), None);
    pdf_rect(
        &mut stream,
        36.0,
        742.0,
        523.0,
        64.0,
        (0.792, 0.929, 0.435),
        Some((0.078, 0.078, 0.078, 1.2)),
    );
    pdf_text(
        &mut stream,
        52.0,
        778.0,
        18.0,
        true,
        (0.078, 0.078, 0.078),
        &format!("CAISSE  |  {title}"),
    );

    let mut cash_in = BigInt::zero();
    let mut cash_out = BigInt::zero();
    for r in records {
        match r.flow_type {
            CashFlowType::CashIn => cash_in += &r.cash_total,
            CashFlowType::CashOut => cash_out += &r.cash_total,
            CashFlowType::CountOnly => {}
        }
    }
    let net = &cash_in - &cash_out;
    pdf_text(
        &mut stream,
        52.0,
        754.0,
        10.0,
        false,
        (0.15, 0.15, 0.15),
        &format!(
            "Slips: {}   |   Cash In: {}   |   Cash Out: {}   |   Net: {}",
            records.len(),
            ascii_currency(&format_whole(&cash_in, use_indian)),
            ascii_currency(&format_whole(&cash_out, use_indian)),
            ascii_currency(&format_whole(&net, use_indian)),
        ),
    );

    let mut y = 706.0;
    pdf_rect(
        &mut stream,
        36.0,
        y,
        523.0,
        22.0,
        (0.078, 0.078, 0.078),
        None,
    );
    pdf_text(
        &mut stream,
        44.0,
        y + 6.5,
        9.5,
        true,
        (1.0, 0.984, 0.933),
        "DATE / TIME",
    );
    pdf_text(
        &mut stream,
        175.0,
        y + 6.5,
        9.5,
        true,
        (1.0, 0.984, 0.933),
        "TYPE",
    );
    pdf_text(
        &mut stream,
        250.0,
        y + 6.5,
        9.5,
        true,
        (1.0, 0.984, 0.933),
        "PARTY / SHIFT",
    );
    pdf_text(
        &mut stream,
        435.0,
        y + 6.5,
        9.5,
        true,
        (1.0, 0.984, 0.933),
        "TOTAL",
    );
    y -= 22.0;

    for (idx, rec) in records.iter().take(28).enumerate() {
        let bg = if idx.is_multiple_of(2) {
            (1.0, 1.0, 1.0)
        } else {
            (0.968, 0.965, 0.945)
        };
        pdf_rect(
            &mut stream,
            36.0,
            y,
            523.0,
            22.0,
            bg,
            Some((0.84, 0.84, 0.82, 0.5)),
        );
        pdf_text(
            &mut stream,
            44.0,
            y + 6.5,
            8.5,
            false,
            (0.12, 0.12, 0.12),
            &format_datetime(rec.timestamp_millis),
        );
        pdf_text(
            &mut stream,
            175.0,
            y + 6.5,
            8.5,
            true,
            (0.12, 0.12, 0.12),
            rec.flow_type.label(),
        );
        let meta = if !rec.party_name.is_empty() {
            rec.party_name.as_str()
        } else if !rec.shift_tag.is_empty() {
            rec.shift_tag.as_str()
        } else {
            "-"
        };
        let clipped_meta: String = meta.chars().take(28).collect();
        pdf_text(
            &mut stream,
            250.0,
            y + 6.5,
            8.5,
            false,
            (0.25, 0.25, 0.25),
            &clipped_meta,
        );
        pdf_text(
            &mut stream,
            435.0,
            y + 6.5,
            9.0,
            true,
            (0.078, 0.078, 0.078),
            &ascii_currency(&format_whole(&rec.shift_grand_total(), use_indian)),
        );
        y -= 22.0;
        if y < 64.0 {
            break;
        }
    }

    pdf_text(
        &mut stream,
        36.0,
        36.0,
        8.5,
        false,
        (0.45, 0.45, 0.45),
        "Generated by Caisse v3.0.4 Desktop Audit Export",
    );
    wrap_single_page_pdf(&stream)
}

pub fn render_calc_history_pdf(records: &[CalculationRecord]) -> Vec<u8> {
    let mut stream = String::with_capacity(2048);
    pdf_rect(&mut stream, 0.0, 0.0, 595.0, 842.0, (1.0, 1.0, 1.0), None);
    pdf_rect(
        &mut stream,
        36.0,
        742.0,
        523.0,
        64.0,
        (0.792, 0.929, 0.435),
        Some((0.078, 0.078, 0.078, 1.2)),
    );
    pdf_text(
        &mut stream,
        52.0,
        778.0,
        18.0,
        true,
        (0.078, 0.078, 0.078),
        "CAISSE  |  CALCULATION TAPE",
    );
    pdf_text(
        &mut stream,
        52.0,
        754.0,
        10.0,
        false,
        (0.15, 0.15, 0.15),
        &format!("Entries: {}", records.len()),
    );

    let mut y = 706.0;
    for (idx, calc) in records.iter().take(28).enumerate() {
        let bg = if idx.is_multiple_of(2) {
            (1.0, 1.0, 1.0)
        } else {
            (0.968, 0.965, 0.945)
        };
        pdf_rect(
            &mut stream,
            36.0,
            y,
            523.0,
            22.0,
            bg,
            Some((0.84, 0.84, 0.82, 0.5)),
        );
        pdf_text(
            &mut stream,
            44.0,
            y + 6.5,
            8.5,
            false,
            (0.35, 0.35, 0.35),
            &format_datetime(calc.timestamp_millis),
        );
        let expr_ascii = ascii_math(&calc.expression);
        pdf_text(
            &mut stream,
            185.0,
            y + 6.5,
            9.5,
            false,
            (0.12, 0.12, 0.12),
            &expr_ascii,
        );
        pdf_text(
            &mut stream,
            420.0,
            y + 6.5,
            10.0,
            true,
            (0.078, 0.078, 0.078),
            &format!("= {}", ascii_math(&calc.result)),
        );
        y -= 22.0;
        if y < 64.0 {
            break;
        }
    }
    pdf_text(
        &mut stream,
        36.0,
        36.0,
        8.5,
        false,
        (0.45, 0.45, 0.45),
        "Generated by Caisse v3.0.4 Desktop Calculator Tape",
    );
    wrap_single_page_pdf(&stream)
}

fn ascii_currency(s: &str) -> String {
    s.replace('₹', "Rs. ")
}

fn ascii_math(s: &str) -> String {
    s.replace('×', "*")
        .replace('÷', "/")
        .replace('−', "-")
        .replace('₹', "Rs.")
}

fn pdf_escape(s: &str) -> String {
    let mut out = String::with_capacity(s.len());
    for ch in s.chars() {
        let b = if ch.is_ascii() { ch } else { ' ' };
        match b {
            '(' => out.push_str("\\("),
            ')' => out.push_str("\\)"),
            '\\' => out.push_str("\\\\"),
            c if c.is_ascii_control() => out.push(' '),
            c => out.push(c),
        }
    }
    out
}

fn pdf_rect(
    out: &mut String,
    x: f32,
    y: f32,
    w: f32,
    h: f32,
    fill: (f32, f32, f32),
    stroke: Option<(f32, f32, f32, f32)>,
) {
    out.push_str(&format!("{:.3} {:.3} {:.3} rg\n", fill.0, fill.1, fill.2));
    if let Some((sr, sg, sb, lw)) = stroke {
        out.push_str(&format!("{:.3} {:.3} {:.3} RG {:.2} w\n", sr, sg, sb, lw));
        out.push_str(&format!("{:.2} {:.2} {:.2} {:.2} re B\n", x, y, w, h));
    } else {
        out.push_str(&format!("{:.2} {:.2} {:.2} {:.2} re f\n", x, y, w, h));
    }
}

fn pdf_text(
    out: &mut String,
    x: f32,
    y: f32,
    size: f32,
    bold: bool,
    color: (f32, f32, f32),
    text: &str,
) {
    let font = if bold { "F2" } else { "F1" };
    out.push_str(&format!(
        "BT /{font} {size:.1} Tf {:.3} {:.3} {:.3} rg {:.2} {:.2} Td ({}) Tj ET\n",
        color.0,
        color.1,
        color.2,
        x,
        y,
        pdf_escape(text)
    ));
}

fn wrap_single_page_pdf(content_stream: &str) -> Vec<u8> {
    let mut pdf = Vec::with_capacity(content_stream.len() + 1024);
    pdf.extend_from_slice(b"%PDF-1.4\n");
    let mut offsets = Vec::with_capacity(6);

    let objects = [
        "1 0 obj\n<< /Type /Catalog /Pages 2 0 R >>\nendobj\n".to_string(),
        "2 0 obj\n<< /Type /Pages /Kids [3 0 R] /Count 1 >>\nendobj\n".to_string(),
        "3 0 obj\n<< /Type /Page /Parent 2 0 R /MediaBox [0 0 595 842] /Resources << /Font << /F1 4 0 R /F2 5 0 R >> >> /Contents 6 0 R >>\nendobj\n".to_string(),
        "4 0 obj\n<< /Type /Font /Subtype /Type1 /BaseFont /Helvetica >>\nendobj\n".to_string(),
        "5 0 obj\n<< /Type /Font /Subtype /Type1 /BaseFont /Helvetica-Bold >>\nendobj\n".to_string(),
        format!(
            "6 0 obj\n<< /Length {} >>\nstream\n{}endstream\nendobj\n",
            content_stream.len(),
            content_stream
        ),
    ];

    for obj in &objects {
        offsets.push(pdf.len());
        pdf.extend_from_slice(obj.as_bytes());
    }

    let xref_offset = pdf.len();
    pdf.extend_from_slice(
        format!("xref\n0 {}\n0000000000 65535 f \n", objects.len() + 1).as_bytes(),
    );
    for off in offsets {
        pdf.extend_from_slice(format!("{off:010} 00000 n \n").as_bytes());
    }
    pdf.extend_from_slice(
        format!(
            "trailer\n<< /Size {} /Root 1 0 R >>\nstartxref\n{xref_offset}\n%%EOF\n",
            objects.len() + 1
        )
        .as_bytes(),
    );
    pdf
}

// =============================================================================
// Pure-Rust White-Theme Cash Slip PNG Image Renderer
// =============================================================================

pub fn render_cash_slip_png(record: &CashCountRecord, language: WordsLanguage) -> Vec<u8> {
    let indian = language.uses_indian_grouping();
    let active_rows: Vec<(String, String, String)> = INR_NOTES
        .iter()
        .chain(INR_COINS.iter())
        .filter_map(|spec| {
            let qty = record.counts.get(spec.id)?;
            if !qty.is_positive() {
                return None;
            }
            let sub = qty * BigInt::from(spec.value);
            Some((
                format!(
                    "RS {:>3} {}",
                    spec.label,
                    if spec.is_coin { "COIN" } else { "NOTE" }
                ),
                format!("X {}", qty),
                ascii_currency(&format_whole(&sub, indian)),
            ))
        })
        .collect();

    let width: usize = 720;
    let height: usize = (290 + active_rows.len() * 34 + 64).max(380);
    let mut pixels = vec![255u8; width * height * 4];
    let mut canvas = RgbaCanvas {
        buf: &mut pixels,
        w: width,
        h: height,
    };

    canvas.draw_rect_border(20, 20, width - 40, height - 40, [20, 20, 20, 255], 2);
    canvas.fill_rect(32, 32, width - 64, 92, [202, 237, 111, 255]);
    canvas.draw_rect_border(32, 32, width - 64, 92, [20, 20, 20, 255], 2);

    canvas.draw_bitmap_text(52, 50, 3, [20, 20, 20, 255], "CAISSE CASH SLIP");
    canvas.draw_bitmap_text(
        52,
        88,
        2,
        [35, 35, 35, 255],
        &format!(
            "{}  |  {}",
            format_datetime(record.timestamp_millis).to_ascii_uppercase(),
            record.flow_type.label().to_ascii_uppercase()
        ),
    );

    let grand = record.shift_grand_total();
    canvas.fill_rect(32, 138, width - 64, 78, [255, 251, 238, 255]);
    canvas.draw_rect_border(32, 138, width - 64, 78, [20, 20, 20, 255], 2);
    canvas.draw_bitmap_text(52, 152, 2, [89, 89, 89, 255], "GRAND TOTAL");
    canvas.draw_bitmap_text(
        52,
        176,
        3,
        [20, 20, 20, 255],
        &ascii_currency(&format_whole(&grand, indian)).to_ascii_uppercase(),
    );
    canvas.draw_bitmap_text(
        460,
        180,
        2,
        [20, 20, 20, 255],
        &format!("PCS: {}", record.total_pieces),
    );

    let mut y = 236usize;
    canvas.fill_rect(32, y, width - 64, 30, [20, 20, 20, 255]);
    canvas.draw_bitmap_text(48, y + 8, 2, [255, 251, 238, 255], "DENOM");
    canvas.draw_bitmap_text(280, y + 8, 2, [255, 251, 238, 255], "QTY");
    canvas.draw_bitmap_text(450, y + 8, 2, [255, 251, 238, 255], "AMOUNT");
    y += 34;

    for (idx, (denom, qty, amt)) in active_rows.iter().enumerate() {
        let bg = if idx.is_multiple_of(2) {
            [255, 255, 255, 255]
        } else {
            [246, 243, 234, 255]
        };
        canvas.fill_rect(32, y, width - 64, 32, bg);
        canvas.draw_rect_border(32, y, width - 64, 32, [215, 212, 202, 255], 1);
        canvas.draw_bitmap_text(48, y + 9, 2, [20, 20, 20, 255], denom);
        canvas.draw_bitmap_text(280, y + 9, 2, [60, 60, 60, 255], qty);
        canvas.draw_bitmap_text(450, y + 9, 2, [20, 20, 20, 255], &amt.to_ascii_uppercase());
        y += 34;
    }

    canvas.draw_bitmap_text(
        36,
        height - 42,
        2,
        [100, 100, 100, 255],
        "CAISSE V3.0.4 DESKTOP WHITE EXPORT",
    );

    encode_rgba_png(width as u32, height as u32, &pixels)
}

struct RgbaCanvas<'a> {
    buf: &'a mut [u8],
    w: usize,
    h: usize,
}

impl RgbaCanvas<'_> {
    fn fill_rect(&mut self, x: usize, y: usize, rw: usize, rh: usize, col: [u8; 4]) {
        let x_end = (x + rw).min(self.w);
        let y_end = (y + rh).min(self.h);
        for py in y..y_end {
            for px in x..x_end {
                let idx = (py * self.w + px) * 4;
                self.buf[idx..idx + 4].copy_from_slice(&col);
            }
        }
    }

    fn draw_rect_border(
        &mut self,
        x: usize,
        y: usize,
        rw: usize,
        rh: usize,
        col: [u8; 4],
        t: usize,
    ) {
        self.fill_rect(x, y, rw, t, col);
        self.fill_rect(x, y + rh.saturating_sub(t), rw, t, col);
        self.fill_rect(x, y, t, rh, col);
        self.fill_rect(x + rw.saturating_sub(t), y, t, rh, col);
    }

    fn draw_bitmap_text(
        &mut self,
        start_x: usize,
        start_y: usize,
        scale: usize,
        col: [u8; 4],
        text: &str,
    ) {
        let mut cx = start_x;
        for ch in text.chars() {
            let glyph = glyph_5x7(ch.to_ascii_uppercase());
            for (row, bits) in glyph.iter().enumerate() {
                for col_i in 0..5 {
                    if (bits >> (4 - col_i)) & 1 == 1 {
                        self.fill_rect(
                            cx + col_i * scale,
                            start_y + row * scale,
                            scale,
                            scale,
                            col,
                        );
                    }
                }
            }
            cx += 6 * scale;
            if cx + 6 * scale >= self.w {
                break;
            }
        }
    }
}

const fn glyph_5x7(ch: char) -> [u8; 7] {
    match ch {
        'A' => [0x0E, 0x11, 0x11, 0x1F, 0x11, 0x11, 0x11],
        'B' => [0x1E, 0x11, 0x11, 0x1E, 0x11, 0x11, 0x1E],
        'C' => [0x0E, 0x11, 0x10, 0x10, 0x10, 0x11, 0x0E],
        'D' => [0x1C, 0x12, 0x11, 0x11, 0x11, 0x12, 0x1C],
        'E' => [0x1F, 0x10, 0x10, 0x1E, 0x10, 0x10, 0x1F],
        'F' => [0x1F, 0x10, 0x10, 0x1E, 0x10, 0x10, 0x10],
        'G' => [0x0E, 0x11, 0x10, 0x17, 0x11, 0x11, 0x0F],
        'H' => [0x11, 0x11, 0x11, 0x1F, 0x11, 0x11, 0x11],
        'I' => [0x0E, 0x04, 0x04, 0x04, 0x04, 0x04, 0x0E],
        'J' => [0x07, 0x02, 0x02, 0x02, 0x12, 0x12, 0x0C],
        'K' => [0x11, 0x12, 0x14, 0x18, 0x14, 0x12, 0x11],
        'L' => [0x10, 0x10, 0x10, 0x10, 0x10, 0x10, 0x1F],
        'M' => [0x11, 0x1B, 0x15, 0x15, 0x11, 0x11, 0x11],
        'N' => [0x11, 0x19, 0x15, 0x13, 0x11, 0x11, 0x11],
        'O' => [0x0E, 0x11, 0x11, 0x11, 0x11, 0x11, 0x0E],
        'P' => [0x1E, 0x11, 0x11, 0x1E, 0x10, 0x10, 0x10],
        'Q' => [0x0E, 0x11, 0x11, 0x11, 0x15, 0x12, 0x0D],
        'R' => [0x1E, 0x11, 0x11, 0x1E, 0x14, 0x12, 0x11],
        'S' => [0x0F, 0x10, 0x10, 0x0E, 0x01, 0x01, 0x1E],
        'T' => [0x1F, 0x04, 0x04, 0x04, 0x04, 0x04, 0x04],
        'U' => [0x11, 0x11, 0x11, 0x11, 0x11, 0x11, 0x0E],
        'V' => [0x11, 0x11, 0x11, 0x11, 0x11, 0x0A, 0x04],
        'W' => [0x11, 0x11, 0x11, 0x15, 0x15, 0x1B, 0x11],
        'X' => [0x11, 0x11, 0x0A, 0x04, 0x0A, 0x11, 0x11],
        'Y' => [0x11, 0x11, 0x0A, 0x04, 0x04, 0x04, 0x04],
        'Z' => [0x1F, 0x01, 0x02, 0x04, 0x08, 0x10, 0x1F],
        '0' => [0x0E, 0x11, 0x13, 0x15, 0x19, 0x11, 0x0E],
        '1' => [0x04, 0x0C, 0x04, 0x04, 0x04, 0x04, 0x0E],
        '2' => [0x0E, 0x11, 0x01, 0x06, 0x08, 0x10, 0x1F],
        '3' => [0x1E, 0x01, 0x01, 0x0E, 0x01, 0x01, 0x1E],
        '4' => [0x02, 0x06, 0x0A, 0x12, 0x1F, 0x02, 0x02],
        '5' => [0x1F, 0x10, 0x1E, 0x01, 0x01, 0x11, 0x0E],
        '6' => [0x0E, 0x10, 0x1E, 0x11, 0x11, 0x11, 0x0E],
        '7' => [0x1F, 0x01, 0x02, 0x04, 0x08, 0x08, 0x08],
        '8' => [0x0E, 0x11, 0x11, 0x0E, 0x11, 0x11, 0x0E],
        '9' => [0x0E, 0x11, 0x11, 0x0F, 0x01, 0x01, 0x0E],
        '.' => [0x00, 0x00, 0x00, 0x00, 0x00, 0x0C, 0x0C],
        ',' => [0x00, 0x00, 0x00, 0x00, 0x00, 0x04, 0x08],
        ':' => [0x00, 0x04, 0x04, 0x00, 0x04, 0x04, 0x00],
        '-' => [0x00, 0x00, 0x00, 0x1F, 0x00, 0x00, 0x00],
        '+' => [0x00, 0x04, 0x04, 0x1F, 0x04, 0x04, 0x00],
        '|' => [0x04, 0x04, 0x04, 0x04, 0x04, 0x04, 0x04],
        '/' => [0x01, 0x02, 0x02, 0x04, 0x08, 0x08, 0x10],
        _ => [0x00; 7],
    }
}

fn encode_rgba_png(width: u32, height: u32, rgba: &[u8]) -> Vec<u8> {
    let mut png = Vec::with_capacity(rgba.len() / 8 + 256);
    png.extend_from_slice(&[137, 80, 78, 71, 13, 10, 26, 10]);

    let mut ihdr = Vec::with_capacity(13);
    ihdr.extend_from_slice(&width.to_be_bytes());
    ihdr.extend_from_slice(&height.to_be_bytes());
    ihdr.push(8);
    ihdr.push(6);
    ihdr.push(0);
    ihdr.push(0);
    ihdr.push(0);
    write_png_chunk(&mut png, b"IHDR", &ihdr);

    let row_bytes = (width as usize) * 4;
    let mut raw = Vec::with_capacity((row_bytes + 1) * (height as usize));
    for row in 0..(height as usize) {
        raw.push(0);
        let start = row * row_bytes;
        raw.extend_from_slice(&rgba[start..start + row_bytes]);
    }

    let mut encoder = ZlibEncoder::new(Vec::new(), Compression::fast());
    let _ = encoder.write_all(&raw);
    let compressed = encoder.finish().unwrap_or_default();
    write_png_chunk(&mut png, b"IDAT", &compressed);
    write_png_chunk(&mut png, b"IEND", &[]);
    png
}

fn write_png_chunk(out: &mut Vec<u8>, chunk_type: &[u8; 4], data: &[u8]) {
    out.extend_from_slice(&(data.len() as u32).to_be_bytes());
    out.extend_from_slice(chunk_type);
    out.extend_from_slice(data);
    let crc = crc32_chunk(chunk_type, data);
    out.extend_from_slice(&crc.to_be_bytes());
}

fn crc32_chunk(chunk_type: &[u8; 4], data: &[u8]) -> u32 {
    let mut crc: u32 = 0xFFFF_FFFF;
    for &b in chunk_type.iter().chain(data.iter()) {
        crc ^= u32::from(b);
        for _ in 0..8 {
            if crc & 1 == 1 {
                crc = (crc >> 1) ^ 0xEDB8_8320;
            } else {
                crc >>= 1;
            }
        }
    }
    !crc
}
