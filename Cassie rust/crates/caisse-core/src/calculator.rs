use std::str::FromStr;

use num_bigint::BigInt;
use num_traits::Zero;
use rust_decimal::Decimal;

use crate::currency::format_decimal;

#[derive(Debug, Clone, PartialEq, Eq)]
pub enum EvalResult {
    Empty,
    Value(Decimal),
    Error(&'static str),
}

#[derive(Debug, Clone, Copy, PartialEq, Eq)]
enum Token {
    Number(Decimal),
    Op(char),
    Percent,
    LParen,
    RParen,
}

pub fn evaluate_expression(raw: &str) -> EvalResult {
    let trimmed = raw.trim();
    if trimmed.is_empty() {
        return EvalResult::Empty;
    }

    let tokens = match tokenize(trimmed) {
        Ok(t) => t,
        Err(msg) => return EvalResult::Error(msg),
    };
    if tokens.is_empty() {
        return EvalResult::Empty;
    }

    let mut parser = Parser {
        tokens: &tokens,
        pos: 0,
    };
    match parser.parse_add_sub() {
        Ok(val) if parser.pos == tokens.len() => EvalResult::Value(val.normalize()),
        Ok(_) => EvalResult::Error("Invalid Expression"),
        Err(msg) => EvalResult::Error(msg),
    }
}

fn tokenize(input: &str) -> Result<Vec<Token>, &'static str> {
    let chars: Vec<char> = input.chars().collect();
    let mut out = Vec::with_capacity(chars.len());
    let mut i = 0;

    while i < chars.len() {
        let ch = chars[i];
        if ch.is_whitespace() || ch == ',' || ch == '₹' {
            i += 1;
            continue;
        }
        if ch.is_ascii_digit() || ch == '.' {
            let start = i;
            let mut seen_dot = ch == '.';
            i += 1;
            while i < chars.len() {
                let c = chars[i];
                if c.is_ascii_digit() {
                    i += 1;
                } else if c == '.' && !seen_dot {
                    seen_dot = true;
                    i += 1;
                } else {
                    break;
                }
            }
            let num_str: String = chars[start..i].iter().collect();
            if num_str == "." {
                return Err("Invalid Number");
            }
            let normalized = if num_str.starts_with('.') {
                format!("0{num_str}")
            } else {
                num_str
            };
            let val = Decimal::from_str(&normalized).map_err(|_| "Number Overflow")?;
            out.push(Token::Number(val));
            continue;
        }

        match ch {
            '+' => out.push(Token::Op('+')),
            '-' | '−' => out.push(Token::Op('-')),
            '*' | '×' => out.push(Token::Op('*')),
            '/' | '÷' => out.push(Token::Op('/')),
            '%' => out.push(Token::Percent),
            '(' => out.push(Token::LParen),
            ')' => out.push(Token::RParen),
            _ => return Err("Invalid Character"),
        }
        i += 1;
    }

    Ok(out)
}

struct Parser<'a> {
    tokens: &'a [Token],
    pos: usize,
}

impl Parser<'_> {
    fn peek(&self) -> Option<&Token> {
        self.tokens.get(self.pos)
    }

    fn consume(&mut self) -> Option<&Token> {
        let tok = self.tokens.get(self.pos);
        if tok.is_some() {
            self.pos += 1;
        }
        tok
    }

    fn parse_add_sub(&mut self) -> Result<Decimal, &'static str> {
        let mut lhs = self.parse_mul_div()?;
        while let Some(Token::Op(op @ ('+' | '-'))) = self.peek().copied() {
            self.consume();
            let (rhs, is_pct) = self.parse_mul_div_with_percent_flag()?;
            let effective_rhs = if is_pct {
                lhs.checked_mul(rhs)
                    .and_then(|v| v.checked_div(Decimal::from(100)))
                    .ok_or("Overflow")?
            } else {
                rhs
            };
            lhs = match op {
                '+' => lhs.checked_add(effective_rhs).ok_or("Overflow")?,
                '-' => lhs.checked_sub(effective_rhs).ok_or("Overflow")?,
                _ => lhs,
            };
        }
        Ok(lhs)
    }

    fn parse_mul_div(&mut self) -> Result<Decimal, &'static str> {
        let (val, is_pct) = self.parse_mul_div_with_percent_flag()?;
        if is_pct {
            val.checked_div(Decimal::from(100)).ok_or("Overflow")
        } else {
            Ok(val)
        }
    }

    fn parse_mul_div_with_percent_flag(&mut self) -> Result<(Decimal, bool), &'static str> {
        let (mut lhs, mut lhs_pct) = self.parse_unary()?;
        while let Some(Token::Op(op @ ('*' | '/'))) = self.peek().copied() {
            self.consume();
            if lhs_pct {
                lhs = lhs.checked_div(Decimal::from(100)).ok_or("Overflow")?;
                lhs_pct = false;
            }
            let (mut rhs, rhs_pct) = self.parse_unary()?;
            if rhs_pct {
                rhs = rhs.checked_div(Decimal::from(100)).ok_or("Overflow")?;
            }
            lhs = match op {
                '*' => lhs.checked_mul(rhs).ok_or("Overflow")?,
                '/' => {
                    if rhs.is_zero() {
                        return Err("Cannot divide by 0");
                    }
                    lhs.checked_div(rhs).ok_or("Overflow")?
                }
                _ => lhs,
            };
        }
        Ok((lhs, lhs_pct))
    }

    fn parse_unary(&mut self) -> Result<(Decimal, bool), &'static str> {
        match self.peek().copied() {
            Some(Token::Op('+')) => {
                self.consume();
                self.parse_unary()
            }
            Some(Token::Op('-')) => {
                self.consume();
                let (val, pct) = self.parse_unary()?;
                Ok((-val, pct))
            }
            _ => self.parse_primary(),
        }
    }

    fn parse_primary(&mut self) -> Result<(Decimal, bool), &'static str> {
        let val = match self.consume().cloned() {
            Some(Token::Number(n)) => n,
            Some(Token::LParen) => {
                let inner = self.parse_add_sub()?;
                match self.consume() {
                    Some(Token::RParen) => inner,
                    _ => return Err("Missing ')'"),
                }
            }
            _ => return Err("Invalid Expression"),
        };

        let mut is_pct = false;
        while matches!(self.peek(), Some(Token::Percent)) {
            self.consume();
            if is_pct {
                // Chained %%
                return Ok((val.checked_div(Decimal::from(100)).ok_or("Overflow")?, true));
            }
            is_pct = true;
        }
        Ok((val, is_pct))
    }
}

#[derive(Debug, Clone, Default)]
pub struct CalculatorState {
    pub expression: String,
    pub last_equation: String,
    pub preview_text: String,
    pub result_text: String,
    pub just_evaluated: bool,
    pub has_error: bool,
}

impl CalculatorState {
    pub fn has_input(&self) -> bool {
        !self.expression.trim().is_empty()
    }

    pub fn display_primary(&self, use_indian: bool) -> String {
        if self.has_error {
            return if self.result_text.is_empty() {
                "Error".to_string()
            } else {
                self.result_text.clone()
            };
        }
        if self.just_evaluated && !self.result_text.is_empty() {
            return self.result_text.clone();
        }
        if self.expression.is_empty() {
            "0".to_string()
        } else {
            format_expression_for_display(&self.expression, use_indian)
        }
    }

    pub fn display_secondary(&self) -> String {
        if self.has_error {
            return String::new();
        }
        if self.just_evaluated && !self.last_equation.is_empty() {
            format!("{} =", self.last_equation)
        } else if !self.preview_text.is_empty() {
            format!("= {}", self.preview_text)
        } else {
            String::new()
        }
    }

    pub fn current_numeric_value(&self) -> Option<Decimal> {
        let src = if self.just_evaluated && !self.last_equation.is_empty() {
            &self.last_equation
        } else {
            &self.expression
        };
        match evaluate_expression(src) {
            EvalResult::Value(v) => Some(v),
            _ => None,
        }
    }

    pub fn target_whole_bigint(&self) -> Option<BigInt> {
        let val = self.current_numeric_value()?;
        let rounded = val.round_dp(0);
        let s = rounded.trunc().to_string();
        let parsed = s.parse::<BigInt>().unwrap_or_else(|_| BigInt::zero());
        if parsed > BigInt::zero() {
            Some(parsed)
        } else {
            None
        }
    }

    pub fn input_digit(&mut self, digit: char, use_indian: bool) {
        if !digit.is_ascii_digit() {
            return;
        }
        if self.just_evaluated || self.has_error {
            self.expression.clear();
            self.last_equation.clear();
            self.result_text.clear();
            self.just_evaluated = false;
            self.has_error = false;
        }
        if self.expression == "0" {
            self.expression.clear();
        }
        self.expression.push(digit);
        self.refresh_preview(use_indian);
    }

    pub fn input_dot(&mut self, use_indian: bool) {
        if self.just_evaluated || self.has_error {
            self.expression = "0.".to_string();
            self.last_equation.clear();
            self.result_text.clear();
            self.just_evaluated = false;
            self.has_error = false;
            self.refresh_preview(use_indian);
            return;
        }
        let current_segment = self
            .expression
            .rsplit(['+', '−', '-', '×', '÷', '%'])
            .next()
            .unwrap_or("");
        if current_segment.contains('.') {
            return;
        }
        if current_segment.is_empty() {
            self.expression.push('0');
        }
        self.expression.push('.');
        self.refresh_preview(use_indian);
    }

    pub fn input_operator(&mut self, op: char, use_indian: bool) {
        if self.has_error {
            self.clear();
            return;
        }
        if self.just_evaluated {
            if let EvalResult::Value(v) = evaluate_expression(&self.last_equation) {
                self.expression = format_plain_for_reuse(v);
            }
            self.just_evaluated = false;
            self.last_equation.clear();
            self.result_text.clear();
        }
        if self.expression.is_empty() {
            if op == '−' || op == '-' {
                self.expression.push('−');
            }
            return;
        }
        let display_op = normalize_display_op(op);
        if let Some(last) = self.expression.chars().last()
            && is_operator_char(last)
        {
            self.expression.pop();
        }
        self.expression.push(display_op);
        self.refresh_preview(use_indian);
    }

    pub fn input_percent(&mut self, use_indian: bool) {
        if !self.has_input() || self.has_error {
            return;
        }
        if self.just_evaluated {
            if let EvalResult::Value(v) = evaluate_expression(&self.last_equation) {
                self.expression = format_plain_for_reuse(v);
            }
            self.just_evaluated = false;
            self.last_equation.clear();
            self.result_text.clear();
        }
        if let Some(last) = self.expression.chars().last()
            && !is_operator_char(last)
            && last != '%'
        {
            self.expression.push('%');
            self.refresh_preview(use_indian);
        }
    }

    pub fn backspace(&mut self, use_indian: bool) {
        if self.has_error {
            self.clear();
            return;
        }
        if self.just_evaluated {
            if let EvalResult::Value(v) = evaluate_expression(&self.last_equation) {
                self.expression = format_plain_for_reuse(v);
            }
            self.just_evaluated = false;
            self.last_equation.clear();
            self.result_text.clear();
        }
        self.expression.pop();
        self.refresh_preview(use_indian);
    }

    pub fn clear(&mut self) {
        self.expression.clear();
        self.last_equation.clear();
        self.preview_text.clear();
        self.result_text.clear();
        self.just_evaluated = false;
        self.has_error = false;
    }

    pub fn evaluate(&mut self, use_indian: bool) -> Option<(String, String)> {
        if self.expression.trim().is_empty() {
            return None;
        }
        let eq = self.expression.trim().to_string();
        match evaluate_expression(&eq) {
            EvalResult::Empty => None,
            EvalResult::Error(msg) => {
                self.has_error = true;
                self.result_text = msg.to_string();
                self.preview_text.clear();
                None
            }
            EvalResult::Value(val) => {
                let formatted = format_decimal(val, use_indian);
                self.last_equation = eq.clone();
                self.expression = format_plain_for_reuse(val);
                self.result_text = formatted.clone();
                self.preview_text.clear();
                self.just_evaluated = true;
                self.has_error = false;
                Some((eq, formatted))
            }
        }
    }

    pub fn apply_add_gst(&mut self, gst_rate: u8, use_indian: bool) -> Option<(String, String)> {
        let base = self.current_numeric_value()?;
        let eq = format!("{}+{gst_rate}%", format_plain_for_reuse(base));
        self.expression = eq;
        self.just_evaluated = false;
        self.has_error = false;
        self.evaluate(use_indian)
    }

    pub fn apply_round(&mut self, use_indian: bool) -> Option<(String, String)> {
        let val = self.current_numeric_value()?;
        let rounded = val.round_dp(0);
        let formatted = format_decimal(rounded, use_indian);
        let eq = format!("Round({})", format_plain_for_reuse(val));
        self.last_equation = eq.clone();
        self.expression = format_plain_for_reuse(rounded);
        self.result_text = formatted.clone();
        self.preview_text.clear();
        self.just_evaluated = true;
        self.has_error = false;
        Some((eq, formatted))
    }

    pub fn load_value(&mut self, plain_val: &str, use_indian: bool) {
        self.expression = plain_val.replace([',', '₹', ' '], "");
        self.last_equation.clear();
        self.result_text.clear();
        self.just_evaluated = false;
        self.has_error = false;
        self.refresh_preview(use_indian);
    }

    pub fn refresh_preview(&mut self, use_indian: bool) {
        if !self.expression.chars().any(is_operator_char) && !self.expression.contains('%') {
            self.preview_text.clear();
            return;
        }
        match evaluate_expression(&self.expression) {
            EvalResult::Value(v) => {
                self.preview_text = format_decimal(v, use_indian);
            }
            _ => {
                self.preview_text.clear();
            }
        }
    }
}

fn format_plain_for_reuse(val: Decimal) -> String {
    val.normalize().to_string()
}

fn normalize_display_op(op: char) -> char {
    match op {
        '*' => '×',
        '/' => '÷',
        '-' => '−',
        other => other,
    }
}

fn is_operator_char(ch: char) -> bool {
    matches!(ch, '+' | '-' | '−' | '*' | '×' | '/' | '÷')
}

fn format_expression_for_display(expr: &str, use_indian: bool) -> String {
    let mut out = String::with_capacity(expr.len() + 8);
    let mut num_buf = String::new();
    for ch in expr.chars() {
        if ch.is_ascii_digit() || ch == '.' {
            num_buf.push(ch);
        } else {
            if !num_buf.is_empty() {
                out.push_str(&crate::currency::format_decimal_string(
                    &num_buf, use_indian,
                ));
                num_buf.clear();
            }
            out.push(ch);
        }
    }
    if !num_buf.is_empty() {
        out.push_str(&crate::currency::format_decimal_string(
            &num_buf, use_indian,
        ));
    }
    out
}
