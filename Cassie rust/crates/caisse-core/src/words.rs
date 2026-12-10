use num_bigint::BigInt;
use num_traits::{Signed, ToPrimitive, Zero};

use crate::models::WordsLanguage;

const EN_UNITS: [&str; 20] = [
    "Zero",
    "One",
    "Two",
    "Three",
    "Four",
    "Five",
    "Six",
    "Seven",
    "Eight",
    "Nine",
    "Ten",
    "Eleven",
    "Twelve",
    "Thirteen",
    "Fourteen",
    "Fifteen",
    "Sixteen",
    "Seventeen",
    "Eighteen",
    "Nineteen",
];

const EN_TENS: [&str; 10] = [
    "", "", "Twenty", "Thirty", "Forty", "Fifty", "Sixty", "Seventy", "Eighty", "Ninety",
];

const HI_NUMS: [&str; 100] = [
    "शून्य",
    "एक",
    "दो",
    "तीन",
    "चार",
    "पाँच",
    "छह",
    "सात",
    "आठ",
    "नौ",
    "दस",
    "ग्यारह",
    "बारह",
    "तेरह",
    "चौदह",
    "पंद्रह",
    "सोलह",
    "सत्रह",
    "अठारह",
    "उन्नीस",
    "बीस",
    "इक्कीस",
    "बाईस",
    "तेईस",
    "चौबीस",
    "पच्चीस",
    "छब्बीस",
    "सत्ताईस",
    "अट्ठाईस",
    "उनतीस",
    "तीस",
    "इकतीस",
    "बत्तीस",
    "तैंतीस",
    "चौंतीस",
    "पैंतीस",
    "छत्तीस",
    "सैंतीस",
    "अड़तीस",
    "उनतालीस",
    "चालीस",
    "इकतालीस",
    "बयालीस",
    "तैंतालीस",
    "चवालीस",
    "पैंतालीस",
    "छियालीस",
    "सैंतालीस",
    "अड़तालीस",
    "उनचास",
    "पचास",
    "इक्यावन",
    "बावन",
    "तिरपन",
    "चौवन",
    "पचपन",
    "छप्पन",
    "सत्तावन",
    "अट्ठावन",
    "उनसठ",
    "साठ",
    "इकसठ",
    "बासठ",
    "तिरसठ",
    "चौंसठ",
    "पैंसठ",
    "छियासठ",
    "सड़सठ",
    "अड़सठ",
    "उनहत्तर",
    "सत्तर",
    "इकहत्तर",
    "बहत्तर",
    "तिहत्तर",
    "चौहत्तर",
    "पचहत्तर",
    "छिहत्तर",
    "सतहत्तर",
    "अठहत्तर",
    "उनासी",
    "अस्सी",
    "इक्यासी",
    "बयासी",
    "तिरासी",
    "चौरासी",
    "पचासी",
    "छियासी",
    "सत्तासी",
    "अट्ठासी",
    "नवासी",
    "नब्बे",
    "इक्यानवे",
    "बानवे",
    "तिरानवे",
    "चौरानवे",
    "पचानवे",
    "छियानवे",
    "सत्तानवे",
    "अट्ठानवे",
    "निन्यानवे",
];

const ML_UNITS: [&str; 20] = [
    "പൂജ്യം",
    "ഒന്ന്",
    "രണ്ട്",
    "മൂന്ന്",
    "നാല്",
    "അഞ്ച്",
    "ആറ്",
    "ഏഴ്",
    "എട്ട്",
    "ഒൻപത്",
    "പത്ത്",
    "പതിനൊന്ന്",
    "പന്ത്രണ്ട്",
    "പതിമൂന്ന്",
    "പതിനാല്",
    "പതിനഞ്ച്",
    "പതിനാറ്",
    "പതിനേഴ്",
    "പതിനെട്ട്",
    "പത്തൊൻപത്",
];

const ML_TENS: [&str; 10] = [
    "",
    "",
    "ഇരുപത്",
    "മുപ്പത്",
    "നാൽപ്പത്",
    "അൻപത്",
    "അറുപത്",
    "എഴുപത്",
    "എൺപത്",
    "തൊണ്ണൂറ്",
];

const ML_TENS_PREFIX: [&str; 10] = [
    "",
    "",
    "ഇരുപത്തി",
    "മുപ്പത്തി",
    "നാൽപ്പത്തി",
    "അൻപത്തി",
    "അറുപത്തി",
    "എഴുപത്തി",
    "എൺപത്തി",
    "തൊണ്ണൂറ്റി",
];

const ML_HUNDREDS: [&str; 10] = [
    "",
    "നൂറ്",
    "ഇരുന്നൂറ്",
    "മുന്നൂറ്",
    "നാനൂറ്",
    "അഞ്ഞൂറ്",
    "അറുനൂറ്",
    "എഴുന്നൂറ്",
    "എണ്ണൂറ്",
    "തൊള്ളായിരം",
];

const ML_HUNDREDS_PREFIX: [&str; 10] = [
    "",
    "നൂറ്റി",
    "ഇരുന്നൂറ്റി",
    "മുന്നൂറ്റി",
    "നാനൂറ്റി",
    "അഞ്ഞൂറ്റി",
    "അറുനൂറ്റി",
    "എഴുന്നൂറ്റി",
    "എണ്ണൂറ്റി",
    "തൊള്ളായിരത്തി",
];

const TA_UNITS: [&str; 20] = [
    "பூஜ்ஜியம்",
    "ஒன்று",
    "இரண்டு",
    "மூன்று",
    "நான்கு",
    "ஐந்து",
    "ஆறு",
    "ஏழு",
    "எட்டு",
    "ஒன்பது",
    "பத்து",
    "பதினொன்று",
    "பன்னிரண்டு",
    "பதின்மூன்று",
    "பதினான்கு",
    "பதினைந்து",
    "பதினாறு",
    "பதினேழு",
    "பதினெட்டு",
    "பத்தொன்பது",
];

const TA_TENS: [&str; 10] = [
    "",
    "",
    "இருபது",
    "முப்பது",
    "நாற்பது",
    "ஐம்பது",
    "அறுபது",
    "எழுபது",
    "எண்பது",
    "தொண்ணூறு",
];

const TA_TENS_PREFIX: [&str; 10] = [
    "",
    "",
    "இருபத்தி",
    "முப்பத்தி",
    "நாற்பத்தி",
    "ஐம்பத்தி",
    "அறுபத்தி",
    "எழுபத்தி",
    "எண்பத்தி",
    "தொண்ணூற்றி",
];

const TA_HUNDREDS: [&str; 10] = [
    "",
    "நூறு",
    "இருநூறு",
    "முன்னூறு",
    "நானூறு",
    "ஐந்நூறு",
    "அறுநூறு",
    "எழுநூறு",
    "எண்ணூறு",
    "தொள்ளாயிரம்",
];

const TA_HUNDREDS_PREFIX: [&str; 10] = [
    "",
    "நூற்று",
    "இருநூற்று",
    "முன்னூற்று",
    "நானூற்று",
    "ஐந்நூற்று",
    "அறுநூற்று",
    "எழுநூற்று",
    "எண்ணூற்று",
    "தொள்ளாயிரத்து",
];

pub fn amount_in_words(amount: &BigInt, language: WordsLanguage) -> String {
    if amount.is_zero() {
        return match language {
            WordsLanguage::EnIn | WordsLanguage::EnIntl => "Zero Rupees".to_string(),
            WordsLanguage::Hindi => "शून्य रुपये".to_string(),
            WordsLanguage::Malayalam => "പൂജ്യം രൂപ".to_string(),
            WordsLanguage::Tamil => "பூஜ்ஜியம் ரூபாய்".to_string(),
        };
    }

    let neg = amount.is_negative();
    let abs_val = amount.abs();
    let is_one = abs_val == BigInt::from(1u8);

    let body = match language {
        WordsLanguage::EnIn => {
            let core = to_english_indian(&abs_val);
            let unit = if is_one { "Rupee" } else { "Rupees" };
            format!("{core} {unit} Only")
        }
        WordsLanguage::EnIntl => {
            let core = to_english_international(&abs_val);
            let unit = if is_one { "Rupee" } else { "Rupees" };
            format!("{core} {unit} Only")
        }
        WordsLanguage::Hindi => {
            let core = abs_val
                .to_u64()
                .map(to_hindi)
                .unwrap_or_else(|| to_english_indian(&abs_val));
            let unit = if is_one {
                "रुपया"
            } else {
                "रुपये"
            };
            format!("{core} {unit} मात्र")
        }
        WordsLanguage::Malayalam => {
            let core = abs_val
                .to_u64()
                .map(to_malayalam)
                .unwrap_or_else(|| to_english_indian(&abs_val));
            format!("{core} രൂപ മാത്രം")
        }
        WordsLanguage::Tamil => {
            let core = abs_val
                .to_u64()
                .map(to_tamil)
                .unwrap_or_else(|| to_english_indian(&abs_val));
            format!("{core} ரூபாய் மட்டும்")
        }
    };

    if neg {
        let prefix = match language {
            WordsLanguage::EnIn | WordsLanguage::EnIntl => "Minus ",
            WordsLanguage::Hindi => "माइनस ",
            WordsLanguage::Malayalam => "മൈനസ് ",
            WordsLanguage::Tamil => "மைனஸ் ",
        };
        format!("{prefix}{body}")
    } else {
        body
    }
}

fn to_english_indian(n: &BigInt) -> String {
    if n.is_zero() {
        return EN_UNITS[0].to_string();
    }
    let crore_base = BigInt::from(10_000_000u64);
    if n >= &crore_base {
        let high = n / &crore_base;
        let rem = n % &crore_base;
        let mut parts = Vec::with_capacity(2);
        parts.push(format!("{} Crore", to_english_indian(&high)));
        if !rem.is_zero() {
            parts.push(to_english_indian_u64(rem.to_u64().unwrap_or(0)));
        }
        return parts.join(" ");
    }
    to_english_indian_u64(n.to_u64().unwrap_or(0))
}

fn to_english_indian_u64(mut rem: u64) -> String {
    let mut parts = Vec::with_capacity(4);
    let lakh = rem / 100_000;
    if lakh > 0 {
        parts.push(format!("{} Lakh", two_digits_english(lakh as usize)));
        rem %= 100_000;
    }
    let thousand = rem / 1_000;
    if thousand > 0 {
        parts.push(format!(
            "{} Thousand",
            two_digits_english(thousand as usize)
        ));
        rem %= 1_000;
    }
    if rem > 0 {
        parts.push(three_digits_english(rem as usize));
    }
    parts.join(" ")
}

fn to_english_international(n: &BigInt) -> String {
    if n.is_zero() {
        return EN_UNITS[0].to_string();
    }
    const SCALES: [&str; 6] = [
        "",
        "Thousand",
        "Million",
        "Billion",
        "Trillion",
        "Quadrillion",
    ];
    let mut chunks = Vec::new();
    let mut cur = n.clone();
    let thousand = BigInt::from(1_000u64);
    while !cur.is_zero() {
        let rem = (&cur % &thousand).to_u64().unwrap_or(0) as usize;
        cur /= &thousand;
        chunks.push(rem);
    }
    let mut parts = Vec::new();
    for (idx, &chunk) in chunks.iter().enumerate().rev() {
        if chunk == 0 {
            continue;
        }
        let words = three_digits_english(chunk);
        let scale = SCALES.get(idx).copied().unwrap_or("");
        if scale.is_empty() {
            parts.push(words);
        } else {
            parts.push(format!("{words} {scale}"));
        }
    }
    parts.join(" ")
}

fn to_hindi(mut rem: u64) -> String {
    if rem == 0 {
        return HI_NUMS[0].to_string();
    }
    let mut parts = Vec::with_capacity(5);
    let crore = rem / 10_000_000;
    if crore > 0 {
        let word = if crore >= 100 {
            to_hindi(crore)
        } else {
            HI_NUMS[crore as usize].to_string()
        };
        parts.push(format!("{word} करोड़"));
        rem %= 10_000_000;
    }
    let lakh = rem / 100_000;
    if lakh > 0 {
        parts.push(format!("{} लाख", HI_NUMS[lakh as usize]));
        rem %= 100_000;
    }
    let thousand = rem / 1_000;
    if thousand > 0 {
        parts.push(format!("{} हज़ार", HI_NUMS[thousand as usize]));
        rem %= 1_000;
    }
    let hundred = rem / 100;
    if hundred > 0 {
        parts.push(format!("{} सौ", HI_NUMS[hundred as usize]));
        rem %= 100;
    }
    if rem > 0 {
        parts.push(HI_NUMS[rem as usize].to_string());
    }
    parts.join(" ")
}

fn to_malayalam(mut rem: u64) -> String {
    if rem == 0 {
        return ML_UNITS[0].to_string();
    }
    let mut out = String::with_capacity(96);
    let crore = rem / 10_000_000;
    if crore > 0 {
        if crore == 1 {
            out.push_str("ഒരു");
        } else if crore >= 100 {
            out.push_str(&to_malayalam(crore));
        } else {
            out.push_str(&two_digits_malayalam(crore as usize));
        }
        out.push_str(" കോടി ");
        rem %= 10_000_000;
    }
    let lakh = rem / 100_000;
    if lakh > 0 {
        if lakh == 1 {
            out.push_str("ഒരു");
        } else {
            out.push_str(&two_digits_malayalam(lakh as usize));
        }
        out.push_str(" ലക്ഷം ");
        rem %= 100_000;
    }
    let thousand = rem / 1_000;
    if thousand > 0 {
        if thousand == 1 {
            if !rem.is_multiple_of(1_000) {
                out.push_str("ആയിരത്തി ");
            } else {
                out.push_str("ഒരു ആയിരം ");
            }
        } else {
            out.push_str(&two_digits_malayalam(thousand as usize));
            out.push_str(" ആയിരം ");
        }
        rem %= 1_000;
    }
    if rem > 0 {
        out.push_str(&three_digits_malayalam(rem as usize));
    }
    out.trim().to_string()
}

fn to_tamil(mut rem: u64) -> String {
    if rem == 0 {
        return TA_UNITS[0].to_string();
    }
    let mut out = String::with_capacity(96);
    let crore = rem / 10_000_000;
    if crore > 0 {
        if crore == 1 {
            out.push_str("ஒரு");
        } else if crore >= 100 {
            out.push_str(&to_tamil(crore));
        } else {
            out.push_str(&two_digits_tamil(crore as usize));
        }
        out.push_str(" கோடி ");
        rem %= 10_000_000;
    }
    let lakh = rem / 100_000;
    if lakh > 0 {
        if lakh == 1 {
            out.push_str("ஒரு");
        } else {
            out.push_str(&two_digits_tamil(lakh as usize));
        }
        out.push_str(" லட்சம் ");
        rem %= 100_000;
    }
    let thousand = rem / 1_000;
    if thousand > 0 {
        let has_remainder = !rem.is_multiple_of(1_000);
        if thousand == 1 {
            out.push_str(if has_remainder {
                "ஆயிரத்து "
            } else {
                "ஓர் ஆயிரம் "
            });
        } else {
            out.push_str(&two_digits_tamil(thousand as usize));
            out.push_str(if has_remainder {
                " ஆயிரத்து "
            } else {
                " ஆயிரம் "
            });
        }
        rem %= 1_000;
    }
    if rem > 0 {
        out.push_str(&three_digits_tamil(rem as usize));
    }
    out.trim().to_string()
}

fn two_digits_english(n: usize) -> String {
    if n < 20 {
        EN_UNITS[n].to_string()
    } else {
        let t = n / 10;
        let u = n % 10;
        if u == 0 {
            EN_TENS[t].to_string()
        } else {
            format!("{} {}", EN_TENS[t], EN_UNITS[u])
        }
    }
}

fn three_digits_english(n: usize) -> String {
    let h = n / 100;
    let rem = n % 100;
    if h == 0 {
        two_digits_english(rem)
    } else if rem == 0 {
        format!("{} Hundred", EN_UNITS[h])
    } else {
        format!("{} Hundred {}", EN_UNITS[h], two_digits_english(rem))
    }
}

fn two_digits_malayalam(n: usize) -> String {
    if n < 20 {
        ML_UNITS[n].to_string()
    } else {
        let t = n / 10;
        let u = n % 10;
        if u == 0 {
            ML_TENS[t].to_string()
        } else {
            format!("{} {}", ML_TENS_PREFIX[t], ML_UNITS[u])
        }
    }
}

fn three_digits_malayalam(n: usize) -> String {
    let h = n / 100;
    let rem = n % 100;
    if h == 0 {
        two_digits_malayalam(rem)
    } else if rem == 0 {
        ML_HUNDREDS[h].to_string()
    } else {
        format!("{} {}", ML_HUNDREDS_PREFIX[h], two_digits_malayalam(rem))
    }
}

fn two_digits_tamil(n: usize) -> String {
    if n < 20 {
        TA_UNITS[n].to_string()
    } else {
        let t = n / 10;
        let u = n % 10;
        if u == 0 {
            TA_TENS[t].to_string()
        } else {
            format!("{} {}", TA_TENS_PREFIX[t], TA_UNITS[u])
        }
    }
}

fn three_digits_tamil(n: usize) -> String {
    let h = n / 100;
    let rem = n % 100;
    if h == 0 {
        two_digits_tamil(rem)
    } else if rem == 0 {
        TA_HUNDREDS[h].to_string()
    } else {
        format!("{} {}", TA_HUNDREDS_PREFIX[h], two_digits_tamil(rem))
    }
}
