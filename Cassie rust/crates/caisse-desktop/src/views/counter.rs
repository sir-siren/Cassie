use caisse_core::analytics::frequent_parties;
use caisse_core::counter::VarianceStatus;
use caisse_core::currency::format_whole;
use caisse_core::models::{CashFlowType, DenomSpec, INR_COINS, INR_NOTES, STEP_PRESETS};
use caisse_core::words::amount_in_words;
use gpui::{AnyElement, Context, FontWeight, MouseButton, SharedString, div, prelude::*, px};

use crate::components::{caisse_button, caisse_card, caisse_text_box};
use crate::state::{ActiveField, ActiveModal, CaisseApp};
use crate::theme::CaisseTheme;

pub fn render_counter_view(
    app: &CaisseApp,
    theme: CaisseTheme,
    is_wide: bool,
    cx: &mut Context<CaisseApp>,
) -> AnyElement {
    let indian = app.use_indian_grouping();
    let compact = app.settings.compact_rows;
    let grand = app.counter.grand_total();
    let pieces = app.counter.total_pieces();
    let has_any = app.counter.has_any_count();
    let notes_total = app.counter.notes_total();
    let coins_total = app.counter.coins_total();
    let variance = app.counter.variance_status();
    let parties = frequent_parties(&app.cash_history, 6);

    let header = div()
        .flex()
        .flex_row()
        .items_center()
        .justify_between()
        .w_full()
        .pb(px(10.0))
        .child(
            div()
                .flex()
                .flex_col()
                .child(
                    div()
                        .text_2xl()
                        .font_weight(FontWeight::EXTRA_BOLD)
                        .text_color(theme.ink)
                        .child("Cash Counter"),
                )
                .child(div().text_xs().text_color(theme.ink_muted).child(format!(
                    "{} active denominations  •  {}",
                    app.active_denom_count(),
                    app.counter.shift_tag
                ))),
        )
        .child(
            div()
                .flex()
                .flex_row()
                .items_center()
                .gap(px(8.0))
                .child(
                    caisse_button(
                        "counter-undo-btn",
                        "↶ Undo",
                        if app.counter.can_undo() {
                            theme.undo_bg
                        } else {
                            theme.disabled_bg
                        },
                        if app.counter.can_undo() {
                            theme.undo_fg
                        } else {
                            theme.disabled_fg
                        },
                        theme.strong_border,
                    )
                    .on_mouse_down(
                        MouseButton::Left,
                        cx.listener(|app, _, _, cx| {
                            app.counter_undo();
                            cx.notify();
                        }),
                    ),
                )
                .child(
                    caisse_button(
                        "counter-redo-btn",
                        "↷ Redo",
                        if app.counter.can_redo() {
                            theme.redo_bg
                        } else {
                            theme.disabled_bg
                        },
                        if app.counter.can_redo() {
                            theme.redo_fg
                        } else {
                            theme.disabled_fg
                        },
                        theme.strong_border,
                    )
                    .on_mouse_down(
                        MouseButton::Left,
                        cx.listener(|app, _, _, cx| {
                            app.counter_redo();
                            cx.notify();
                        }),
                    ),
                )
                .child(
                    caisse_button(
                        "counter-clear-btn",
                        "✕ Clear",
                        theme.coral,
                        theme.coral_content,
                        theme.coral_border,
                    )
                    .on_mouse_down(
                        MouseButton::Left,
                        cx.listener(|app, _, _, cx| {
                            app.request_clear_counter();
                            cx.notify();
                        }),
                    ),
                ),
        );

    let variance_pill: Option<AnyElement> = match &variance {
        VarianceStatus::NoTarget => None,
        VarianceStatus::ExactMatch => Some(
            div()
                .px(px(10.0))
                .py(px(4.0))
                .rounded_full()
                .bg(theme.credit_bg)
                .border_1()
                .border_color(theme.credit)
                .text_xs()
                .font_weight(FontWeight::BOLD)
                .text_color(theme.credit_fg)
                .child("✓ Exact Match")
                .into_any_element(),
        ),
        VarianceStatus::Excess(diff) => Some(
            div()
                .px(px(10.0))
                .py(px(4.0))
                .rounded_full()
                .bg(theme.lavender)
                .border_1()
                .border_color(theme.lavender_border)
                .text_xs()
                .font_weight(FontWeight::BOLD)
                .text_color(theme.lavender_content)
                .child(format!("Excess +{}", format_whole(diff, indian)))
                .into_any_element(),
        ),
        VarianceStatus::Shortage(diff) => Some(
            div()
                .px(px(10.0))
                .py(px(4.0))
                .rounded_full()
                .bg(theme.coral)
                .border_1()
                .border_color(theme.coral_border)
                .text_xs()
                .font_weight(FontWeight::BOLD)
                .text_color(theme.coral_content)
                .child(format!("Shortage -{}", format_whole(diff, indian)))
                .into_any_element(),
        ),
    };

    let mut hero = caisse_card(theme, theme.lime_hero, theme.lime_border)
        .w_full()
        .min_h(px(if compact { 148.0 } else { 174.0 }))
        .p(px(18.0))
        .gap(px(12.0))
        .child(
            div()
                .flex()
                .flex_row()
                .items_center()
                .justify_between()
                .child(
                    div()
                        .text_xs()
                        .font_weight(FontWeight::BOLD)
                        .text_color(theme.lime_content)
                        .child("LIVE REGISTER"),
                )
                .child(
                    div()
                        .px(px(10.0))
                        .py(px(4.0))
                        .rounded_full()
                        .bg(theme.hero_pill_bg)
                        .text_color(theme.hero_pill_fg)
                        .text_xs()
                        .font_weight(FontWeight::BOLD)
                        .child(format!("{pieces} PCS")),
                ),
        )
        .child(
            div()
                .text_3xl()
                .font_weight(FontWeight::EXTRA_BOLD)
                .text_color(theme.lime_content)
                .child(format_whole(&grand, indian)),
        );

    if app.settings.show_amount_in_words {
        hero = hero.child(
            div()
                .text_sm()
                .font_weight(FontWeight::MEDIUM)
                .text_color(theme.lime_content)
                .opacity(0.86)
                .child(amount_in_words(&grand, app.settings.words_language)),
        );
    }

    let mut target_row = div()
        .flex()
        .flex_row()
        .items_center()
        .gap(px(10.0))
        .pt(px(4.0))
        .child(
            div()
                .text_xs()
                .font_weight(FontWeight::BOLD)
                .text_color(theme.lime_content)
                .child("Expected Cash:"),
        )
        .child(div().w(px(170.0)).child(caisse_text_box(
            "counter-target-input",
            theme,
            &app.counter.target_input,
            "₹ Target amount...",
            false,
            ActiveField::CounterTarget,
            &app.active_field,
            cx,
        )));
    if let Some(pill) = variance_pill {
        target_row = target_row.child(pill);
    }
    hero = hero.child(target_row);

    let notes_section = render_denom_section(
        "BANKNOTES",
        INR_NOTES,
        &notes_total,
        app.counter.note_step,
        false,
        app,
        theme,
        cx,
    );

    let coins_section = if app.settings.show_coins_section {
        Some(render_denom_section(
            "COINS",
            INR_COINS,
            &coins_total,
            app.counter.coin_step,
            true,
            app,
            theme,
            cx,
        ))
    } else {
        None
    };

    let mut register_card = caisse_card(theme, theme.surface, theme.strong_border)
        .w_full()
        .p(px(16.0))
        .gap(px(12.0))
        .child(
            div()
                .flex()
                .flex_row()
                .items_center()
                .justify_between()
                .child(
                    div()
                        .text_sm()
                        .font_weight(FontWeight::EXTRA_BOLD)
                        .text_color(theme.ink)
                        .child("Register & Slip Details"),
                )
                .child(div().flex().flex_row().gap(px(6.0)).children(
                    ["Morning Shift", "Evening Shift"].into_iter().map(|shift| {
                        let active = app.counter.shift_tag == shift;
                        div()
                            .id(SharedString::from(format!("shift-{shift}")))
                            .px(px(10.0))
                            .py(px(5.0))
                            .rounded_full()
                            .bg(if active {
                                theme.lime
                            } else {
                                theme.surface_dim
                            })
                            .border_1()
                            .border_color(if active {
                                theme.lime_border
                            } else {
                                theme.border
                            })
                            .text_xs()
                            .font_weight(FontWeight::BOLD)
                            .text_color(if active {
                                theme.lime_content
                            } else {
                                theme.ink_muted
                            })
                            .cursor_pointer()
                            .on_mouse_down(
                                MouseButton::Left,
                                cx.listener(move |app, _, _, cx| {
                                    app.counter.shift_tag = shift.to_string();
                                    app.persist();
                                    cx.notify();
                                }),
                            )
                            .child(shift)
                    }),
                )),
        )
        .child(
            div().flex().flex_row().gap(px(8.0)).children(
                [
                    CashFlowType::CountOnly,
                    CashFlowType::CashIn,
                    CashFlowType::CashOut,
                ]
                .into_iter()
                .map(|flow| {
                    let active = app.counter.flow_type == flow;
                    let (bg, fg, border) = if active {
                        match flow {
                            CashFlowType::CashIn => {
                                (theme.lime, theme.lime_content, theme.lime_border)
                            }
                            CashFlowType::CashOut => {
                                (theme.coral, theme.coral_content, theme.coral_border)
                            }
                            CashFlowType::CountOnly => (
                                theme.lavender,
                                theme.lavender_content,
                                theme.lavender_border,
                            ),
                        }
                    } else {
                        (theme.surface_dim, theme.ink_muted, theme.border)
                    };
                    caisse_button(
                        SharedString::from(format!("flow-{}", flow.wire_code())),
                        flow.label(),
                        bg,
                        fg,
                        border,
                    )
                    .flex_1()
                    .on_mouse_down(
                        MouseButton::Left,
                        cx.listener(move |app, _, _, cx| {
                            app.counter.flow_type = flow;
                            app.persist();
                            cx.notify();
                        }),
                    )
                }),
            ),
        )
        .child(
            div()
                .flex()
                .flex_row()
                .gap(px(10.0))
                .child(
                    div()
                        .flex_1()
                        .flex()
                        .flex_col()
                        .gap(px(4.0))
                        .child(
                            div()
                                .text_xs()
                                .font_weight(FontWeight::SEMIBOLD)
                                .text_color(theme.ink_muted)
                                .child("Party / Customer"),
                        )
                        .child(caisse_text_box(
                            "counter-party-input",
                            theme,
                            &app.counter.party_name,
                            "Optional party name...",
                            false,
                            ActiveField::CounterParty,
                            &app.active_field,
                            cx,
                        )),
                )
                .child(
                    div()
                        .flex_1()
                        .flex()
                        .flex_col()
                        .gap(px(4.0))
                        .child(
                            div()
                                .text_xs()
                                .font_weight(FontWeight::SEMIBOLD)
                                .text_color(theme.ink_muted)
                                .child("Remark / Note"),
                        )
                        .child(caisse_text_box(
                            "counter-remark-input",
                            theme,
                            &app.counter.remark,
                            "Optional remark...",
                            false,
                            ActiveField::CounterRemark,
                            &app.active_field,
                            cx,
                        )),
                ),
        );

    if !parties.is_empty() {
        register_card =
            register_card.child(div().flex().flex_row().flex_wrap().gap(px(6.0)).children(
                parties.into_iter().enumerate().map(|(i, name)| {
                    let name_clone = name.clone();
                    div()
                        .id(SharedString::from(format!("party-chip-{i}")))
                        .px(px(10.0))
                        .py(px(4.0))
                        .rounded_full()
                        .bg(theme.surface_high)
                        .border_1()
                        .border_color(theme.border)
                        .text_xs()
                        .font_weight(FontWeight::MEDIUM)
                        .text_color(theme.ink)
                        .cursor_pointer()
                        .hover(|s| s.opacity(0.84))
                        .on_mouse_down(
                            MouseButton::Left,
                            cx.listener(move |app, _, _, cx| {
                                app.counter.party_name = name_clone.clone();
                                app.persist();
                                cx.notify();
                            }),
                        )
                        .child(name)
                }),
            ));
    }

    // Save to History button + Signature 2-button bottom row (Green Copy + Violet Share Drawer)
    register_card = register_card
        .child(
            caisse_button(
                "counter-save-btn",
                "✓ Save Cash Slip to History",
                if has_any {
                    theme.hero_pill_bg
                } else {
                    theme.disabled_bg
                },
                if has_any {
                    theme.hero_pill_fg
                } else {
                    theme.disabled_fg
                },
                theme.strong_border,
            )
            .w_full()
            .h(px(44.0))
            .on_mouse_down(
                MouseButton::Left,
                cx.listener(|app, _, _, cx| {
                    app.save_counter_to_history();
                    cx.notify();
                }),
            ),
        )
        .child(
            div()
                .flex()
                .flex_row()
                .gap(px(10.0))
                .w_full()
                .child(
                    caisse_button(
                        "counter-copy-btn",
                        "📋 Copy Slip",
                        theme.lime,
                        theme.lime_content,
                        theme.lime_border,
                    )
                    .flex_1()
                    .h(px(44.0))
                    .on_mouse_down(
                        MouseButton::Left,
                        cx.listener(|app, _, _, cx| {
                            app.copy_current_slip(cx);
                            cx.notify();
                        }),
                    ),
                )
                .child(
                    caisse_button(
                        "counter-share-btn",
                        "↗ Share / Export",
                        theme.lavender,
                        theme.lavender_content,
                        theme.lavender_border,
                    )
                    .flex_1()
                    .h(px(44.0))
                    .on_mouse_down(
                        MouseButton::Left,
                        cx.listener(|app, _, _, cx| {
                            app.active_modal = ActiveModal::ShareDrawer;
                            cx.notify();
                        }),
                    ),
                ),
        );

    let mut scroll = div()
        .id("counter-scroll")
        .flex()
        .flex_col()
        .flex_1()
        .w_full()
        .overflow_y_scroll()
        .gap(px(16.0))
        .pb(px(28.0))
        .child(hero);

    if is_wide {
        let mut left_col = div()
            .flex()
            .flex_col()
            .flex_1()
            .gap(px(16.0))
            .child(notes_section);
        if let Some(coins) = coins_section {
            left_col = left_col.child(coins);
        }
        scroll = scroll.child(
            div()
                .flex()
                .flex_row()
                .items_start()
                .gap(px(16.0))
                .w_full()
                .child(left_col)
                .child(div().w(px(360.0)).child(register_card)),
        );
    } else {
        scroll = scroll.child(notes_section);
        if let Some(coins) = coins_section {
            scroll = scroll.child(coins);
        }
        scroll = scroll.child(register_card);
    }

    div()
        .flex()
        .flex_col()
        .size_full()
        .child(header)
        .child(scroll)
        .into_any_element()
}

#[allow(clippy::too_many_arguments)]
fn render_denom_section(
    title: &'static str,
    specs: &[DenomSpec],
    section_total: &num_bigint::BigInt,
    current_step: u64,
    is_coins: bool,
    app: &CaisseApp,
    theme: CaisseTheme,
    cx: &mut Context<CaisseApp>,
) -> AnyElement {
    let indian = app.use_indian_grouping();
    let compact = app.settings.compact_rows;
    let row_gap = if compact { 8.0 } else { 12.0 };
    let row_height = if compact { 50.0 } else { 62.0 };

    let mut card = caisse_card(theme, theme.surface, theme.strong_border)
        .w_full()
        .p(px(16.0))
        .gap(px(row_gap))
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
                        .flex_row()
                        .items_center()
                        .gap_2()
                        .child(
                            div()
                                .text_xs()
                                .font_weight(FontWeight::EXTRA_BOLD)
                                .text_color(if is_coins {
                                    theme.coins_step_label
                                } else {
                                    theme.ink
                                })
                                .child(title),
                        )
                        .child(
                            div()
                                .text_xs()
                                .font_weight(FontWeight::BOLD)
                                .text_color(theme.ink_muted)
                                .child(format!("•  {}", format_whole(section_total, indian))),
                        ),
                )
                .child(
                    div()
                        .flex()
                        .flex_row()
                        .items_center()
                        .gap(px(5.0))
                        .children(STEP_PRESETS.into_iter().map(|preset| {
                            let active = current_step == preset;
                            let label = if preset == 1 {
                                "±1".to_string()
                            } else {
                                format!("+{preset}")
                            };
                            div()
                                .id(SharedString::from(format!(
                                    "step-{}-{preset}",
                                    if is_coins { "coin" } else { "note" }
                                )))
                                .px(px(9.0))
                                .py(px(4.0))
                                .rounded(px(8.0))
                                .bg(if active {
                                    theme.step_pill_bg
                                } else {
                                    theme.surface_dim
                                })
                                .border_1()
                                .border_color(if active {
                                    theme.step_pill_border
                                } else {
                                    theme.step_unselected_border
                                })
                                .text_xs()
                                .font_weight(FontWeight::BOLD)
                                .text_color(if active {
                                    theme.lavender_content
                                } else {
                                    theme.ink_muted
                                })
                                .cursor_pointer()
                                .on_mouse_down(
                                    MouseButton::Left,
                                    cx.listener(move |app, _, _, cx| {
                                        if is_coins {
                                            app.counter.coin_step = preset;
                                        } else {
                                            app.counter.note_step = preset;
                                        }
                                        cx.notify();
                                    }),
                                )
                                .child(label)
                        })),
                ),
        );

    for &spec in specs {
        let qty = app.counter.count_of(spec.id);
        let sub = app.counter.subtotal_of(spec.id);
        let has_qty = qty > num_bigint::BigInt::from(0u8);
        let qty_str = if has_qty {
            qty.to_str_radix(10)
        } else {
            String::new()
        };
        let is_editing = app.active_field == ActiveField::DenomQty(spec.id);

        card = card.child(
            div()
                .flex()
                .flex_row()
                .items_center()
                .justify_between()
                .w_full()
                .min_h(px(row_height))
                .px(px(12.0))
                .py(px(if compact { 6.0 } else { 9.0 }))
                .rounded(px(12.0))
                .bg(if has_qty {
                    theme.surface_high
                } else {
                    theme.surface_dim
                })
                .border_1()
                .border_color(if is_editing {
                    theme.lime_border
                } else {
                    theme.border
                })
                .gap(px(10.0))
                .child(
                    div()
                        .flex()
                        .items_center()
                        .justify_center()
                        .w(px(74.0))
                        .h(px(34.0))
                        .rounded(px(10.0))
                        .bg(theme.denom_badge_bg(spec))
                        .border_1()
                        .border_color(theme.strong_border)
                        .text_sm()
                        .font_weight(FontWeight::EXTRA_BOLD)
                        .text_color(theme.denom_badge_fg())
                        .child(format!("₹{}", spec.label)),
                )
                .child(
                    div()
                        .flex()
                        .flex_row()
                        .items_center()
                        .gap(px(6.0))
                        .child(
                            div()
                                .id(SharedString::from(format!("dec-{}", spec.id)))
                                .flex()
                                .items_center()
                                .justify_center()
                                .size(px(34.0))
                                .rounded(px(9.0))
                                .bg(theme.surface)
                                .border_1()
                                .border_color(theme.strong_border)
                                .text_base()
                                .font_weight(FontWeight::BOLD)
                                .text_color(theme.ink)
                                .cursor_pointer()
                                .hover(|s| s.opacity(0.85))
                                .on_mouse_down(
                                    MouseButton::Left,
                                    cx.listener(move |app, _, _, cx| {
                                        app.counter_decrement(spec.id, current_step);
                                        cx.notify();
                                    }),
                                )
                                .child("−"),
                        )
                        .child(div().w(px(74.0)).child(caisse_text_box(
                            SharedString::from(format!("qty-{}", spec.id)),
                            theme,
                            &qty_str,
                            "0",
                            false,
                            ActiveField::DenomQty(spec.id),
                            &app.active_field,
                            cx,
                        )))
                        .child(
                            div()
                                .id(SharedString::from(format!("inc-{}", spec.id)))
                                .flex()
                                .items_center()
                                .justify_center()
                                .size(px(34.0))
                                .rounded(px(9.0))
                                .bg(theme.lime)
                                .border_1()
                                .border_color(theme.lime_border)
                                .text_base()
                                .font_weight(FontWeight::BOLD)
                                .text_color(theme.lime_content)
                                .cursor_pointer()
                                .hover(|s| s.opacity(0.85))
                                .on_mouse_down(
                                    MouseButton::Left,
                                    cx.listener(move |app, _, _, cx| {
                                        app.counter_increment(spec.id, current_step);
                                        cx.notify();
                                    }),
                                )
                                .child("+"),
                        ),
                )
                .child(
                    div()
                        .flex_1()
                        .flex()
                        .justify_end()
                        .text_sm()
                        .font_weight(if has_qty {
                            FontWeight::EXTRA_BOLD
                        } else {
                            FontWeight::MEDIUM
                        })
                        .text_color(if has_qty { theme.ink } else { theme.ink_muted })
                        .child(format_whole(&sub, indian)),
                ),
        );
    }

    card.into_any_element()
}

pub fn render_share_drawer_modal(
    app: &CaisseApp,
    theme: CaisseTheme,
    viewport_h: f32,
    cx: &mut Context<CaisseApp>,
) -> AnyElement {
    let drawer_h = (viewport_h * 0.66).clamp(320.0, 560.0);
    let grand = app.counter.grand_total();
    let indian = app.use_indian_grouping();

    caisse_card(theme, theme.surface, theme.strong_border)
        .w(px(520.0))
        .max_w(px(620.0))
        .h(px(drawer_h))
        .p(px(20.0))
        .justify_between()
        .child(
            div()
                .flex()
                .flex_col()
                .gap(px(14.0))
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
                                        .text_lg()
                                        .font_weight(FontWeight::EXTRA_BOLD)
                                        .text_color(theme.ink)
                                        .child("Share & Export Slip"),
                                )
                                .child(div().text_xs().text_color(theme.ink_muted).child(format!(
                                    "White-Theme clean print exports  •  Total {}",
                                    format_whole(&grand, indian)
                                ))),
                        )
                        .child(
                            div()
                                .id("share-drawer-close")
                                .flex()
                                .items_center()
                                .justify_center()
                                .size(px(34.0))
                                .rounded_full()
                                .bg(theme.surface_high)
                                .border_1()
                                .border_color(theme.strong_border)
                                .text_base()
                                .font_weight(FontWeight::BOLD)
                                .cursor_pointer()
                                .on_mouse_down(
                                    MouseButton::Left,
                                    cx.listener(|app, _, _, cx| {
                                        app.active_modal = ActiveModal::None;
                                        cx.notify();
                                    }),
                                )
                                .child("×"),
                        ),
                )
                .child(
                    caisse_button(
                        "share-export-png",
                        "🖼  Export as Image (White Theme PNG)",
                        theme.lime,
                        theme.lime_content,
                        theme.lime_border,
                    )
                    .w_full()
                    .h(px(52.0))
                    .on_mouse_down(
                        MouseButton::Left,
                        cx.listener(|app, _, _, cx| {
                            app.export_current_slip_png();
                            cx.notify();
                        }),
                    ),
                )
                .child(
                    caisse_button(
                        "share-export-pdf",
                        "📄  Export as PDF (White Theme A4)",
                        theme.lavender,
                        theme.lavender_content,
                        theme.lavender_border,
                    )
                    .w_full()
                    .h(px(52.0))
                    .on_mouse_down(
                        MouseButton::Left,
                        cx.listener(|app, _, _, cx| {
                            app.export_current_slip_pdf();
                            cx.notify();
                        }),
                    ),
                )
                .child(
                    caisse_button(
                        "share-export-csv",
                        "📊  Export as CSV Spreadsheet",
                        theme.surface_high,
                        theme.ink,
                        theme.strong_border,
                    )
                    .w_full()
                    .h(px(52.0))
                    .on_mouse_down(
                        MouseButton::Left,
                        cx.listener(|app, _, _, cx| {
                            app.export_current_slip_csv();
                            cx.notify();
                        }),
                    ),
                ),
        )
        .child(div().text_xs().text_color(theme.ink_muted).child(
            "Exports always render in high-contrast White Theme for crisp printing & sharing.",
        ))
        .into_any_element()
}

pub fn render_confirm_clear_counter_modal(
    theme: CaisseTheme,
    cx: &mut Context<CaisseApp>,
) -> AnyElement {
    caisse_card(theme, theme.surface, theme.strong_border)
        .w(px(400.0))
        .p(px(20.0))
        .gap(px(14.0))
        .child(
            div()
                .text_lg()
                .font_weight(FontWeight::EXTRA_BOLD)
                .text_color(theme.ink)
                .child("Clear All Counts?"),
        )
        .child(
            div()
                .text_sm()
                .text_color(theme.ink_muted)
                .child("This resets all denomination quantities, target, party, and remark to empty. You can still Undo counts immediately after."),
        )
        .child(
            div()
                .flex()
                .flex_row()
                .gap(px(10.0))
                .child(
                    caisse_button(
                        "confirm-clear-cancel",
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
                        "confirm-clear-ok",
                        "Clear Counter",
                        theme.coral,
                        theme.coral_content,
                        theme.coral_border,
                    )
                    .flex_1()
                    .on_mouse_down(
                        MouseButton::Left,
                        cx.listener(|app, _, _, cx| {
                            app.confirm_clear_counter();
                            cx.notify();
                        }),
                    ),
                ),
        )
        .into_any_element()
}
