pub const APP_VERSION: &str = "3.0.4";

#[derive(Debug, Clone, Copy)]
pub struct ReleaseChangeItem {
    pub category: &'static str,
    pub detail: &'static str,
}

#[derive(Debug, Clone, Copy)]
pub struct ReleaseInfo {
    pub version: &'static str,
    pub date: &'static str,
    pub headline: &'static str,
    pub items: &'static [ReleaseChangeItem],
}

const V3_0_4_ITEMS: [ReleaseChangeItem; 9] = [
    ReleaseChangeItem {
        category: "Desktop Speed",
        detail: "Pure-Rust GPUI Windows engine tuned for Intel Core i3-3310 (Ivy Bridge), Intel HD 4000 (D3D11), and 8 GB DDR3 with zero idle GPU frames.",
    },
    ReleaseChangeItem {
        category: "Counter",
        detail: "Streamlined two-button register bar (green Copy + violet Share drawer for White-Theme PNG, PDF, and CSV) with Petty Cash & Bank Deposit removed.",
    },
    ReleaseChangeItem {
        category: "Analytics",
        detail: "Real calendar bar charts across ALL 5 timeframes (Today, 7 Days, 30 Days, Month, All Time) with zero placeholder data.",
    },
    ReleaseChangeItem {
        category: "Calculator",
        detail: "Non-jumping fixed-height display, 3 quick chips (Clear, +GST, Round) dimmed to 50% in standby, and confirmed Calculation Tape clear.",
    },
    ReleaseChangeItem {
        category: "Settings",
        detail: "Full-green active toggle containers, working Compact/Comfortable Row Density, draggable 3/4-to-4/4 What's New sheet, and Shop Header removed.",
    },
    ReleaseChangeItem {
        category: "Safety",
        detail: "Zero unsafe code, zero runtime unwrap/panic calls, and non-crashing Failsafe Info Chip Cards with dismiss buttons.",
    },
    ReleaseChangeItem {
        category: "Backups",
        detail: "Full Android Caisse .caisse v2 (SHA-256) & v3 (AES-256-GCM + PBKDF2-HMAC-SHA512) cross-platform backup & restore.",
    },
    ReleaseChangeItem {
        category: "Languages",
        detail: "Amount in Words in Indian English, International English, Hindi, Malayalam, and Tamil.",
    },
    ReleaseChangeItem {
        category: "Animations",
        detail: "Critically-damped GPUI spring sliding switches and frosted modal backdrops.",
    },
];

pub fn bundled_release() -> ReleaseInfo {
    ReleaseInfo {
        version: APP_VERSION,
        date: "2026",
        headline: "Pure Rust + GPUI Desktop Edition & Caisse v3.0.4 Parity",
        items: &V3_0_4_ITEMS,
    }
}
