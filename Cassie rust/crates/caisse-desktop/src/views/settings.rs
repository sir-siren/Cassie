use caisse_core::changelog::{APP_VERSION, bundled_release};
use caisse_core::counter::format_datetime;
use caisse_core::models::{SUPPORTED_GST_RATES, ThemeMode, WordsLanguage};
use gpui::{
    AnimationExt, AnyElement, Context, FontWeight, MouseButton, MouseMoveEvent, SharedString, div,
    prelude::*, px,
};

use crate::components::{
    caisse_button, caisse_card, caisse_text_box, full_green_toggle_tile, sliding_segmented_control,
};
use crate::motion::sheet_height_spring;
use crate::state::{ActiveField, ActiveModal, CaisseApp};
use crate::theme::CaisseTheme;

const THEME_OPTIONS: [(ThemeMode, &str); 3] = [
    (ThemeMode::Light, "Light"),
    (ThemeMode::Dark, "Dark"),
    (ThemeMode::System, "System"),
];

const DENSITY_OPTIONS: [(bool, &str); 2] = [(false, "Comfortable"), (true, "Compact")];

pub fn render_settings_view(
    app: &CaisseApp,
    theme: CaisseTheme,
    is_wide: bool,
    cx: &mut Context<CaisseApp>,
) -> AnyElement {
    let compact = app.settings.compact_rows;

    let brand_hero = caisse_card(theme, theme.lime_hero, theme.lime_border)
        .w_full()
        .p(px(18.0))
        .child(
            div()
                .flex()
                .flex_row()
                .items_center()
                .justify_between()
                .flex_wrap()
                .gap_3()
                .child(
                    div()
                        .flex()
                        .flex_col()
                        .gap(px(2.0))
                        .child(
                            div()
                                .text_2xl()
                                .font_weight(FontWeight::EXTRA_BOLD)
                                .text_color(theme.lime_content)
                                .child(format!("Caisse v{APP_VERSION}")),
                        )
                        .child(
                            div()
                                .text_xs()
                                .font_weight(FontWeight::MEDIUM)
                                .text_color(theme.lime_content)
                                .opacity(0.85)
                                .child(
                                    "Pure Rust + GPUI Desktop  •  Ivy Bridge & Intel HD 4000 Tuned",
                                ),
                        ),
                )
                .child(
                    caisse_button(
                        "settings-whats-new",
                        "✨ What's New",
                        theme.hero_pill_bg,
                        theme.hero_pill_fg,
                        theme.strong_border,
                    )
                    .on_mouse_down(
                        MouseButton::Left,
                        cx.listener(|app, _, _, cx| {
                            app.active_modal = ActiveModal::WhatsNew { expanded: false };
                            cx.notify();
                        }),
                    ),
                ),
        );

    // Appearance section (NO Shop/Business Header per v3.0.4!)
    let appearance_card =
        caisse_card(theme, theme.surface, theme.strong_border)
            .w_full()
            .p(px(16.0))
            .gap(px(14.0))
            .child(
                div()
                    .text_sm()
                    .font_weight(FontWeight::EXTRA_BOLD)
                    .text_color(theme.ink)
                    .child("Appearance"),
            )
            .child(
                div()
                    .flex()
                    .flex_row()
                    .items_center()
                    .justify_between()
                    .flex_wrap()
                    .gap_2()
                    .child(
                        div()
                            .flex()
                            .flex_col()
                            .child(div().text_sm().font_weight(FontWeight::BOLD).child("Theme"))
                            .child(
                                div()
                                    .text_xs()
                                    .text_color(theme.ink_muted)
                                    .child("Warm Cream Light or OLED Obsidian Dark"),
                            ),
                    )
                    .child(sliding_segmented_control(
                        "settings-theme",
                        theme,
                        &THEME_OPTIONS,
                        app.settings.theme_mode,
                        82.0,
                        38.0,
                        cx,
                        |app, mode| app.set_theme_mode(mode),
                    )),
            )
            .child(
                div()
                    .flex()
                    .flex_row()
                    .items_center()
                    .justify_between()
                    .flex_wrap()
                    .gap_2()
                    .child(
                        div()
                            .flex()
                            .flex_col()
                            .child(
                                div()
                                    .text_sm()
                                    .font_weight(FontWeight::BOLD)
                                    .child("Row Density"),
                            )
                            .child(div().text_xs().text_color(theme.ink_muted).child(
                                "Applies live across Counter cards, Ledger rows, and Settings",
                            )),
                    )
                    .child(sliding_segmented_control(
                        "settings-density",
                        theme,
                        &DENSITY_OPTIONS,
                        app.settings.compact_rows,
                        112.0,
                        38.0,
                        cx,
                        |app, is_compact| app.set_compact_rows(is_compact),
                    )),
            );

    // Counter & Calculator section — ENTIRE tile turns signature green when toggled ON
    let counter_calc_card = caisse_card(theme, theme.surface, theme.strong_border)
        .w_full()
        .p(px(16.0))
        .gap(px(10.0))
        .child(
            div()
                .text_sm()
                .font_weight(FontWeight::EXTRA_BOLD)
                .text_color(theme.ink)
                .child("Counter & Calculator"),
        )
        .child(full_green_toggle_tile(
            "toggle-confirm-clear",
            theme,
            "Confirm Before Clear",
            "Ask confirmation before clearing Counter counts or Calculator tape",
            app.settings.confirm_before_clear,
            compact,
            cx,
            |app| {
                app.settings.confirm_before_clear = !app.settings.confirm_before_clear;
                app.persist();
            },
        ))
        .child(full_green_toggle_tile(
            "toggle-amount-words",
            theme,
            "Show Amount in Words",
            "Display live spelled-out rupees under the Live Register total",
            app.settings.show_amount_in_words,
            compact,
            cx,
            |app| {
                app.settings.show_amount_in_words = !app.settings.show_amount_in_words;
                app.persist();
            },
        ))
        .child(full_green_toggle_tile(
            "toggle-show-coins",
            theme,
            "Show Coins Section",
            "Display ₹20, ₹10, ₹5, ₹2, and ₹1 coin rows below Banknotes",
            app.settings.show_coins_section,
            compact,
            cx,
            |app| {
                app.settings.show_coins_section = !app.settings.show_coins_section;
                app.persist();
            },
        ))
        .child(
            div()
                .flex()
                .flex_col()
                .gap(px(6.0))
                .pt(px(4.0))
                .child(
                    div()
                        .text_xs()
                        .font_weight(FontWeight::BOLD)
                        .text_color(theme.ink_muted)
                        .child("Default GST Rate"),
                )
                .child(div().flex().flex_row().gap(px(8.0)).children(
                    SUPPORTED_GST_RATES.into_iter().map(|rate| {
                        let active = app.settings.default_gst_rate == rate;
                        caisse_button(
                            SharedString::from(format!("gst-rate-{rate}")),
                            format!("{rate}%"),
                            if active {
                                theme.lime
                            } else {
                                theme.surface_dim
                            },
                            if active {
                                theme.lime_content
                            } else {
                                theme.ink_muted
                            },
                            if active {
                                theme.lime_border
                            } else {
                                theme.border
                            },
                        )
                        .flex_1()
                        .on_mouse_down(
                            MouseButton::Left,
                            cx.listener(move |app, _, _, cx| {
                                app.set_default_gst(rate);
                                cx.notify();
                            }),
                        )
                    }),
                )),
        )
        .child(
            div()
                .flex()
                .flex_col()
                .gap(px(6.0))
                .pt(px(4.0))
                .child(
                    div()
                        .text_xs()
                        .font_weight(FontWeight::BOLD)
                        .text_color(theme.ink_muted)
                        .child("Amount in Words Language"),
                )
                .child(div().flex().flex_row().flex_wrap().gap(px(6.0)).children(
                    WordsLanguage::ALL.into_iter().map(|lang| {
                        let active = app.settings.words_language == lang;
                        caisse_button(
                            SharedString::from(format!("lang-{}", lang.wire_code())),
                            lang.label(),
                            if active {
                                theme.lime
                            } else {
                                theme.surface_dim
                            },
                            if active {
                                theme.lime_content
                            } else {
                                theme.ink_muted
                            },
                            if active {
                                theme.lime_border
                            } else {
                                theme.border
                            },
                        )
                        .py(px(7.0))
                        .on_mouse_down(
                            MouseButton::Left,
                            cx.listener(move |app, _, _, cx| {
                                app.set_words_language(lang);
                                cx.notify();
                            }),
                        )
                    }),
                )),
        );

    let data_card = caisse_card(theme, theme.surface, theme.strong_border)
        .w_full()
        .p(px(16.0))
        .gap(px(10.0))
        .child(
            div()
                .text_sm()
                .font_weight(FontWeight::EXTRA_BOLD)
                .text_color(theme.ink)
                .child("Data, Reports & Android-Compatible Backup"),
        )
        .child(
            div()
                .flex()
                .flex_row()
                .flex_wrap()
                .gap(px(8.0))
                .child(
                    caisse_button(
                        "set-audit-pdf",
                        "Audit PDF",
                        theme.lime,
                        theme.lime_content,
                        theme.lime_border,
                    )
                    .flex_1()
                    .on_mouse_down(
                        MouseButton::Left,
                        cx.listener(|app, _, _, cx| {
                            app.export_audit_pdf();
                            cx.notify();
                        }),
                    ),
                )
                .child(
                    caisse_button(
                        "set-history-csv",
                        "History CSV",
                        theme.surface_high,
                        theme.ink,
                        theme.strong_border,
                    )
                    .flex_1()
                    .on_mouse_down(
                        MouseButton::Left,
                        cx.listener(|app, _, _, cx| {
                            app.export_history_csv_file();
                            cx.notify();
                        }),
                    ),
                )
                .child(
                    caisse_button(
                        "set-calc-pdf",
                        "Calc Tape PDF",
                        theme.lavender,
                        theme.lavender_content,
                        theme.lavender_border,
                    )
                    .flex_1()
                    .on_mouse_down(
                        MouseButton::Left,
                        cx.listener(|app, _, _, cx| {
                            app.export_calc_tape_pdf();
                            cx.notify();
                        }),
                    ),
                ),
        )
        .child(
            div()
                .flex()
                .flex_row()
                .gap(px(8.0))
                .child(
                    caisse_button(
                        "set-backup-create",
                        "Create .caisse Backup",
                        theme.hero_pill_bg,
                        theme.hero_pill_fg,
                        theme.strong_border,
                    )
                    .flex_1()
                    .on_mouse_down(
                        MouseButton::Left,
                        cx.listener(|app, _, _, cx| {
                            app.open_backup_create_modal();
                            cx.notify();
                        }),
                    ),
                )
                .child(
                    caisse_button(
                        "set-backup-restore",
                        "Restore .caisse Backup",
                        theme.surface_high,
                        theme.ink,
                        theme.strong_border,
                    )
                    .flex_1()
                    .on_mouse_down(
                        MouseButton::Left,
                        cx.listener(|app, _, _, cx| {
                            app.open_backup_restore_modal();
                            cx.notify();
                        }),
                    ),
                ),
        )
        .child(
            caisse_button(
                "set-clear-all",
                "Clear All Local Data",
                theme.coral,
                theme.coral_content,
                theme.coral_border,
            )
            .w_full()
            .on_mouse_down(
                MouseButton::Left,
                cx.listener(|app, _, _, cx| {
                    app.active_modal = ActiveModal::ConfirmClearAllData;
                    cx.notify();
                }),
            ),
        );

    let grid = if is_wide {
        div()
            .flex()
            .flex_row()
            .items_start()
            .gap(px(16.0))
            .w_full()
            .child(
                div()
                    .flex()
                    .flex_col()
                    .flex_1()
                    .gap(px(16.0))
                    .child(appearance_card)
                    .child(data_card),
            )
            .child(div().flex_1().child(counter_calc_card))
            .into_any_element()
    } else {
        div()
            .flex()
            .flex_col()
            .gap(px(14.0))
            .w_full()
            .child(appearance_card)
            .child(counter_calc_card)
            .child(data_card)
            .into_any_element()
    };

    div()
        .id("settings-scroll")
        .flex()
        .flex_col()
        .size_full()
        .overflow_y_scroll()
        .gap(px(16.0))
        .pb(px(28.0))
        .child(
            div()
                .text_2xl()
                .font_weight(FontWeight::EXTRA_BOLD)
                .text_color(theme.ink)
                .child("Settings"),
        )
        .child(brand_hero)
        .child(grid)
        .into_any_element()
}

pub fn render_whats_new_modal(
    expanded: bool,
    theme: CaisseTheme,
    viewport_h: f32,
    cx: &mut Context<CaisseApp>,
) -> AnyElement {
    let release = bundled_release();
    // Opens at 3/4 of screen height; pulling the drag handle upward expands to 4/4
    let target_h = if expanded {
        (viewport_h - 44.0).max(460.0)
    } else {
        (viewport_h * 0.75).clamp(360.0, 680.0)
    };

    let mut list = div()
        .id("whats-new-scroll")
        .flex()
        .flex_col()
        .flex_1()
        .overflow_y_scroll()
        .gap(px(10.0));

    for item in release.items {
        list = list.child(
            div()
                .flex()
                .flex_col()
                .gap(px(4.0))
                .p(px(12.0))
                .rounded(px(12.0))
                .bg(theme.surface_dim)
                .border_1()
                .border_color(theme.border)
                .child(
                    div()
                        .text_xs()
                        .font_weight(FontWeight::EXTRA_BOLD)
                        .text_color(theme.ink)
                        .child(item.category),
                )
                .child(
                    div()
                        .text_sm()
                        .text_color(theme.ink_muted)
                        .child(item.detail),
                ),
        );
    }

    caisse_card(theme, theme.surface, theme.strong_border)
        .w(px(620.0))
        .max_w(px(720.0))
        .p(px(18.0))
        .gap(px(12.0))
        .with_spring(
            "whats-new-sheet-h",
            sheet_height_spring(px(target_h)),
            |this, h| this.h(h),
        )
        .child(
            // Drag handle — drag upward for 4/4 fullscreen or click to toggle 3/4 <-> 4/4
            div()
                .id("whats-new-drag-handle")
                .flex()
                .flex_col()
                .items_center()
                .gap(px(6.0))
                .py(px(6.0))
                .cursor_pointer()
                .on_mouse_down(
                    MouseButton::Left,
                    cx.listener(|app, ev: &gpui::MouseDownEvent, _, _| {
                        let y: f32 = ev.position.y.into();
                        app.whats_new_drag_start_y = Some(y);
                    }),
                )
                .on_mouse_move(cx.listener(|app, ev: &MouseMoveEvent, _, cx| {
                    if let Some(start_y) = app.whats_new_drag_start_y {
                        let cur_y: f32 = ev.position.y.into();
                        let delta = start_y - cur_y;
                        if delta > 24.0 {
                            app.active_modal = ActiveModal::WhatsNew { expanded: true };
                            app.whats_new_drag_start_y = None;
                            cx.notify();
                        } else if delta < -24.0 {
                            app.active_modal = ActiveModal::WhatsNew { expanded: false };
                            app.whats_new_drag_start_y = None;
                            cx.notify();
                        }
                    }
                }))
                .on_mouse_up(
                    MouseButton::Left,
                    cx.listener(move |app, _, _, cx| {
                        if app.whats_new_drag_start_y.take().is_some() {
                            app.active_modal = ActiveModal::WhatsNew {
                                expanded: !expanded,
                            };
                            cx.notify();
                        }
                    }),
                )
                .child(
                    div()
                        .w(px(54.0))
                        .h(px(5.0))
                        .rounded_full()
                        .bg(theme.strong_border),
                )
                .child(
                    div()
                        .text_xs()
                        .text_color(theme.ink_muted)
                        .child(if expanded {
                            "Full Screen (4/4)  •  Drag down or click handle to return to 3/4"
                        } else {
                            "3/4 Sheet  •  Pull handle up or click to expand to Full Screen (4/4)"
                        }),
                ),
        )
        .child(
            div()
                .flex()
                .flex_row()
                .items_center()
                .justify_between()
                .child(
                    div()
                        .flex()
                        .flex_col()
                        .child(
                            div()
                                .text_xl()
                                .font_weight(FontWeight::EXTRA_BOLD)
                                .text_color(theme.ink)
                                .child(format!("What's New in v{}", release.version)),
                        )
                        .child(
                            div()
                                .text_xs()
                                .text_color(theme.ink_muted)
                                .child(release.headline),
                        ),
                )
                .child(
                    caisse_button(
                        "whats-new-close",
                        "×",
                        theme.surface_high,
                        theme.ink,
                        theme.strong_border,
                    )
                    .on_mouse_down(
                        MouseButton::Left,
                        cx.listener(|app, _, _, cx| {
                            app.active_modal = ActiveModal::None;
                            cx.notify();
                        }),
                    ),
                ),
        )
        .child(list)
        .into_any_element()
}

pub fn render_backup_create_modal(
    app: &CaisseApp,
    theme: CaisseTheme,
    cx: &mut Context<CaisseApp>,
) -> AnyElement {
    let mut card = caisse_card(theme, theme.surface, theme.strong_border)
        .w(px(460.0))
        .p(px(20.0))
        .gap(px(14.0))
        .child(
            div()
                .text_lg()
                .font_weight(FontWeight::EXTRA_BOLD)
                .child("Create .caisse Backup"),
        )
        .child(div().text_xs().text_color(theme.ink_muted).child(
            "Compatible with Android Caisse v3.0.4 (v2 SHA-256 plain or v3 AES-256-GCM encrypted).",
        ))
        .child(full_green_toggle_tile(
            "backup-enc-toggle",
            theme,
            "Encrypt with AES-256-GCM (v3)",
            "Protect backup using PBKDF2-HMAC-SHA512 (120,000 iterations)",
            app.backup_encrypted,
            true,
            cx,
            |app| {
                app.backup_encrypted = !app.backup_encrypted;
            },
        ));

    if app.backup_encrypted {
        card = card.child(caisse_text_box(
            "backup-pass-input",
            theme,
            &app.backup_passphrase,
            "Enter passphrase (min 4 chars)...",
            true,
            ActiveField::BackupPassphrase,
            &app.active_field,
            cx,
        ));
    }

    card.child(
        div()
            .flex()
            .flex_row()
            .gap(px(10.0))
            .child(
                caisse_button(
                    "backup-cancel",
                    "Cancel",
                    theme.surface_high,
                    theme.ink,
                    theme.strong_border,
                )
                .flex_1()
                .on_mouse_down(
                    MouseButton::Left,
                    cx.listener(|app, _, _, cx| {
                        app.active_modal = ActiveModal::None;
                        cx.notify();
                    }),
                ),
            )
            .child(
                caisse_button(
                    "backup-confirm",
                    "Create Backup",
                    theme.lime,
                    theme.lime_content,
                    theme.lime_border,
                )
                .flex_1()
                .on_mouse_down(
                    MouseButton::Left,
                    cx.listener(|app, _, _, cx| {
                        app.execute_create_backup();
                        cx.notify();
                    }),
                ),
            ),
    )
    .into_any_element()
}

pub fn render_backup_restore_modal(
    app: &CaisseApp,
    theme: CaisseTheme,
    cx: &mut Context<CaisseApp>,
) -> AnyElement {
    let mut card = caisse_card(theme, theme.surface, theme.strong_border)
        .w(px(540.0))
        .max_h(px(620.0))
        .p(px(20.0))
        .gap(px(12.0))
        .child(
            div()
                .flex()
                .flex_row()
                .justify_between()
                .items_center()
                .child(
                    div()
                        .text_lg()
                        .font_weight(FontWeight::EXTRA_BOLD)
                        .child("Restore .caisse Backup"),
                )
                .child(
                    caisse_button(
                        "restore-close",
                        "×",
                        theme.surface_high,
                        theme.ink,
                        theme.strong_border,
                    )
                    .on_mouse_down(
                        MouseButton::Left,
                        cx.listener(|app, _, _, cx| {
                            app.active_modal = ActiveModal::None;
                            cx.notify();
                        }),
                    ),
                ),
        )
        .child(caisse_text_box(
            "restore-path-input",
            theme,
            &app.restore_path_input,
            "Path to .caisse backup file...",
            false,
            ActiveField::RestorePath,
            &app.active_field,
            cx,
        ))
        .child(caisse_text_box(
            "restore-pass-input",
            theme,
            &app.restore_passphrase,
            "Passphrase (only for encrypted v3 backups)...",
            true,
            ActiveField::RestorePassphrase,
            &app.active_field,
            cx,
        ));

    if !app.available_backups.is_empty() {
        card = card.child(
            div().flex().flex_row().flex_wrap().gap(px(6.0)).children(
                app.available_backups
                    .iter()
                    .take(4)
                    .enumerate()
                    .map(|(i, p)| {
                        let full = p.display().to_string();
                        let short = p
                            .file_name()
                            .and_then(|s| s.to_str())
                            .unwrap_or("backup.caisse")
                            .to_string();
                        div()
                            .id(SharedString::from(format!("avail-bak-{i}")))
                            .px(px(10.0))
                            .py(px(5.0))
                            .rounded(px(8.0))
                            .bg(theme.surface_dim)
                            .border_1()
                            .border_color(theme.border)
                            .text_xs()
                            .cursor_pointer()
                            .on_mouse_down(
                                MouseButton::Left,
                                cx.listener(move |app, _, _, cx| {
                                    app.restore_path_input = full.clone();
                                    app.restore_preview = None;
                                    cx.notify();
                                }),
                            )
                            .child(short)
                    }),
            ),
        );
    }

    card = card.child(
        caisse_button(
            "restore-verify-btn",
            "Verify Backup File",
            theme.lavender,
            theme.lavender_content,
            theme.lavender_border,
        )
        .w_full()
        .on_mouse_down(
            MouseButton::Left,
            cx.listener(|app, _, _, cx| {
                app.inspect_restore_backup();
                cx.notify();
            }),
        ),
    );

    if let Some(bundle) = &app.restore_preview {
        card = card
            .child(
                div()
                    .p(px(12.0))
                    .rounded(px(10.0))
                    .bg(theme.lime)
                    .border_1()
                    .border_color(theme.lime_border)
                    .text_xs()
                    .text_color(theme.lime_content)
                    .child(format!(
                        "Verified v{} {}  •  {} slips, {} calcs  •  {}",
                        bundle.schema_version,
                        if bundle.is_encrypted {
                            "(Encrypted)"
                        } else {
                            "(Plain SHA-256)"
                        },
                        bundle.cash_counts.len(),
                        bundle.calculations.len(),
                        format_datetime(bundle.exported_at_millis)
                    )),
            )
            .child(
                div()
                    .flex()
                    .flex_row()
                    .gap(px(10.0))
                    .child(
                        caisse_button(
                            "restore-merge",
                            "Merge Into Ledger",
                            theme.lime,
                            theme.lime_content,
                            theme.lime_border,
                        )
                        .flex_1()
                        .on_mouse_down(
                            MouseButton::Left,
                            cx.listener(|app, _, _, cx| {
                                app.apply_restore_bundle(false);
                                cx.notify();
                            }),
                        ),
                    )
                    .child(
                        caisse_button(
                            "restore-replace",
                            "Replace Local Data",
                            theme.coral,
                            theme.coral_content,
                            theme.coral_border,
                        )
                        .flex_1()
                        .on_mouse_down(
                            MouseButton::Left,
                            cx.listener(|app, _, _, cx| {
                                app.apply_restore_bundle(true);
                                cx.notify();
                            }),
                        ),
                    ),
            );
    }

    card.into_any_element()
}

pub fn render_confirm_clear_all_modal(
    theme: CaisseTheme,
    cx: &mut Context<CaisseApp>,
) -> AnyElement {
    caisse_card(theme, theme.surface, theme.strong_border)
        .w(px(420.0))
        .p(px(20.0))
        .gap(px(14.0))
        .child(
            div()
                .text_lg()
                .font_weight(FontWeight::EXTRA_BOLD)
                .child("Clear All Local Data?"),
        )
        .child(
            div()
                .text_sm()
                .text_color(theme.ink_muted)
                .child("This permanently removes all saved slips, calculation history, and active counts on this device."),
        )
        .child(
            div()
                .flex()
                .flex_row()
                .gap(px(10.0))
                .child(
                    caisse_button("clear-all-cancel", "Cancel", theme.surface_high, theme.ink, theme.strong_border)
                        .flex_1()
                        .on_mouse_down(
                            MouseButton::Left,
                            cx.listener(|app, _, _, cx| {
                                app.active_modal = ActiveModal::None;
                                cx.notify();
                            }),
                        ),
                )
                .child(
                    caisse_button("clear-all-confirm", "Clear Everything", theme.coral, theme.coral_content, theme.coral_border)
                        .flex_1()
                        .on_mouse_down(
                            MouseButton::Left,
                            cx.listener(|app, _, _, cx| {
                                app.clear_all_data();
                                cx.notify();
                            }),
                        ),
                ),
        )
        .into_any_element()
}
