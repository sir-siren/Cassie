use caisse_core::models::{DenomSpec, ThemeMode};
use gpui::{Rgba, WindowAppearance, rgb, rgba};

#[derive(Debug, Clone, Copy)]
pub struct CaisseTheme {
    pub is_dark: bool,
    pub bg: Rgba,
    pub surface: Rgba,
    pub surface_dim: Rgba,
    pub surface_high: Rgba,
    pub ink: Rgba,
    pub ink_muted: Rgba,
    pub border: Rgba,
    pub strong_border: Rgba,

    pub lime: Rgba,
    pub lime_hero: Rgba,
    pub lime_border: Rgba,
    pub lime_content: Rgba,
    pub lavender: Rgba,
    pub lavender_border: Rgba,
    pub lavender_content: Rgba,
    pub coral: Rgba,
    pub coral_border: Rgba,
    pub coral_content: Rgba,

    pub credit: Rgba,
    pub credit_bg: Rgba,
    pub credit_fg: Rgba,
    pub debit: Rgba,

    pub undo_bg: Rgba,
    pub undo_fg: Rgba,
    pub redo_bg: Rgba,
    pub redo_fg: Rgba,
    pub step_pill_bg: Rgba,
    pub step_pill_border: Rgba,
    pub step_unselected_border: Rgba,
    pub coins_step_label: Rgba,
    pub disabled_bg: Rgba,
    pub disabled_fg: Rgba,

    pub hero_pill_bg: Rgba,
    pub hero_pill_fg: Rgba,
    pub nav_bg: Rgba,
    pub nav_divider: Rgba,
    pub nav_active_bg: Rgba,
    pub nav_active_fg: Rgba,
    pub nav_inactive_fg: Rgba,

    pub zero_key_bg: Rgba,
    pub zero_key_fg: Rgba,
    pub digit_bg: Rgba,
    pub digit_border: Rgba,
    pub digit_fg: Rgba,

    pub modal_scrim: Rgba,
}

impl CaisseTheme {
    pub fn light() -> Self {
        Self {
            is_dark: false,
            bg: rgb(0xFFFBEE),
            surface: rgb(0xFFFFFA),
            surface_dim: rgb(0xF2EDDE),
            surface_high: rgb(0xEBE5D6),
            ink: rgb(0x141414),
            ink_muted: rgb(0x595959),
            border: rgb(0x1F1F1F),
            strong_border: rgb(0x141414),

            lime: rgb(0xC6E86B),
            lime_hero: rgb(0xCAED6F),
            lime_border: rgb(0x3E5004),
            lime_content: rgb(0x141414),
            lavender: rgb(0xBA9AFF),
            lavender_border: rgb(0x290166),
            lavender_content: rgb(0x290166),
            coral: rgb(0xFF9A98),
            coral_border: rgb(0x57090F),
            coral_content: rgb(0x57090F),

            credit: rgb(0x067A5B),
            credit_bg: rgb(0xD3F2E4),
            credit_fg: rgb(0x052E1E),
            debit: rgb(0xB42318),

            undo_bg: rgb(0xC9D0FF),
            undo_fg: rgb(0x2B3AC0),
            redo_bg: rgb(0xEAC8FF),
            redo_fg: rgb(0x6E21A8),
            step_pill_bg: rgb(0xAE8CFF),
            step_pill_border: rgb(0x290166),
            step_unselected_border: rgb(0xB8B2A4),
            coins_step_label: rgb(0x855000),
            disabled_bg: rgb(0xE6E0CE),
            disabled_fg: rgb(0x5A564D),

            hero_pill_bg: rgb(0x141414),
            hero_pill_fg: rgb(0xFFFBEE),
            nav_bg: rgb(0xFFFBEE),
            nav_divider: rgba(0x14141422),
            nav_active_bg: rgb(0xC6E86B),
            nav_active_fg: rgb(0x141414),
            nav_inactive_fg: rgb(0x595959),

            zero_key_bg: rgb(0x141414),
            zero_key_fg: rgb(0xFFFBEE),
            digit_bg: rgb(0xFFFBEE),
            digit_border: rgb(0x141414),
            digit_fg: rgb(0x141414),

            modal_scrim: rgba(0x14141499),
        }
    }

    pub fn dark() -> Self {
        Self {
            is_dark: true,
            bg: rgb(0x000000),
            surface: rgb(0x121214),
            surface_dim: rgb(0x0A0A0C),
            surface_high: rgb(0x1C1C20),
            ink: rgb(0xF7F5EE),
            ink_muted: rgb(0xA09E97),
            border: rgb(0x26262C),
            strong_border: rgb(0x34343B),

            lime: rgb(0xC6E86B),
            lime_hero: rgb(0xCAED6F),
            lime_border: rgb(0x3E5004),
            lime_content: rgb(0x141414),
            lavender: rgb(0xBA9AFF),
            lavender_border: rgb(0x290166),
            lavender_content: rgb(0x290166),
            coral: rgb(0xFF9A98),
            coral_border: rgb(0x57090F),
            coral_content: rgb(0x57090F),

            credit: rgb(0x34D399),
            credit_bg: rgb(0x102A20),
            credit_fg: rgb(0xA7F3D0),
            debit: rgb(0xFF6B6B),

            undo_bg: rgb(0x232B54),
            undo_fg: rgb(0xC9D0FF),
            redo_bg: rgb(0x381E4D),
            redo_fg: rgb(0xEAC8FF),
            step_pill_bg: rgb(0xAE8CFF),
            step_pill_border: rgb(0x290166),
            step_unselected_border: rgb(0x34343B),
            coins_step_label: rgb(0xF3C669),
            disabled_bg: rgb(0x1E1E22),
            disabled_fg: rgb(0x6B6A64),

            hero_pill_bg: rgb(0x141414),
            hero_pill_fg: rgb(0xF7F5EE),
            nav_bg: rgb(0x000000),
            nav_divider: rgb(0x26262C),
            nav_active_bg: rgb(0xC6E86B),
            nav_active_fg: rgb(0x141414),
            nav_inactive_fg: rgb(0x9C9A93),

            zero_key_bg: rgb(0xF7F5EE),
            zero_key_fg: rgb(0x141414),
            digit_bg: rgb(0x121214),
            digit_border: rgb(0x34343B),
            digit_fg: rgb(0xF7F5EE),

            modal_scrim: rgba(0x000000BB),
        }
    }

    pub fn resolve(mode: ThemeMode, appearance: WindowAppearance) -> Self {
        match mode {
            ThemeMode::Light => Self::light(),
            ThemeMode::Dark => Self::dark(),
            ThemeMode::System => match appearance {
                WindowAppearance::Dark | WindowAppearance::VibrantDark => Self::dark(),
                WindowAppearance::Light | WindowAppearance::VibrantLight => Self::light(),
            },
        }
    }

    pub fn denom_badge_bg(&self, spec: DenomSpec) -> Rgba {
        if self.is_dark {
            rgb(spec.badge_dark_hex)
        } else {
            rgb(spec.badge_light_hex)
        }
    }

    pub fn denom_badge_fg(&self) -> Rgba {
        if self.is_dark {
            rgb(0xF7F5EE)
        } else {
            rgb(0x141414)
        }
    }
}
