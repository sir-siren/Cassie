use caisse_core::counter::format_datetime;
use gpui::{AnyElement, Context, FontWeight, MouseButton, Rgba, SharedString, div, prelude::*, px};

use crate::components::{caisse_button, caisse_card};
use crate::state::{ActiveModal, CaisseApp};
use crate::theme::CaisseTheme;

pub fn render_calculator_view(
    app: &CaisseApp,
    theme: CaisseTheme,
    is_wide: bool,
    cx: &mut Context<CaisseApp>,
) -> AnyElement {
    let indian = app.use_indian_grouping();
    let has_input = app.calculator.has_input();
    let primary_text = app.calculator.display_primary(indian);
    let secondary_text = app.calculator.display_secondary();
    let gst_rate = app.settings.default_gst_rate;

    let header = div()
        .flex()
        .flex_row()
        .items_center()
        .justify_between()
        .w_full()
        .pb(px(10.0))
        .child(
            div()
                .text_2xl()
                .font_weight(FontWeight::EXTRA_BOLD)
                .text_color(theme.ink)
                .child("Calculator"),
        )
        .child(
            caisse_button(
                "calc-open-tape",
                format!("◷ History ({})", app.calc_history.len()),
                theme.surface,
                theme.ink,
                theme.strong_border,
            )
            .on_mouse_down(
                MouseButton::Left,
                cx.listener(|app, _, _, cx| {
                    app.active_modal = ActiveModal::CalcTape;
                    cx.notify();
                }),
            ),
        );

    // Fixed-height non-jumping display card (matches Caisse v3.0.4)
    let display_card = caisse_card(theme, theme.surface, theme.strong_border)
        .w_full()
        .h(px(196.0))
        .p(px(16.0))
        .justify_between()
        .child(
            div()
                .flex()
                .flex_col()
                .items_end()
                .justify_center()
                .h(px(104.0))
                .gap(px(4.0))
                .child(
                    div()
                        .h(px(24.0))
                        .text_sm()
                        .font_weight(FontWeight::MEDIUM)
                        .text_color(theme.ink_muted)
                        .child(if secondary_text.is_empty() {
                            " ".to_string()
                        } else {
                            secondary_text
                        }),
                )
                .child(
                    div()
                        .h(px(62.0))
                        .flex()
                        .items_center()
                        .text_3xl()
                        .font_weight(FontWeight::EXTRA_BOLD)
                        .text_color(if app.calculator.has_error {
                            theme.debit
                        } else {
                            theme.ink
                        })
                        .child(primary_text),
                ),
        )
        .child(
            div()
                .flex()
                .flex_row()
                .gap(px(10.0))
                .w_full()
                .opacity(if has_input { 1.0 } else { 0.50 })
                .child(
                    caisse_button(
                        "calc-set-target",
                        "⚑ Set Target",
                        theme.lime,
                        theme.lime_content,
                        theme.lime_border,
                    )
                    .flex_1()
                    .h(px(42.0))
                    .on_mouse_down(
                        MouseButton::Left,
                        cx.listener(|app, _, _, cx| {
                            if app.calculator.has_input() {
                                app.calc_set_as_target();
                                cx.notify();
                            }
                        }),
                    ),
                )
                .child(
                    caisse_button(
                        "calc-copy-result",
                        "📋 Copy",
                        theme.surface_dim,
                        theme.ink,
                        theme.strong_border,
                    )
                    .flex_1()
                    .h(px(42.0))
                    .on_mouse_down(
                        MouseButton::Left,
                        cx.listener(|app, _, _, cx| {
                            if app.calculator.has_input() {
                                app.calc_copy_result(cx);
                                cx.notify();
                            }
                        }),
                    ),
                ),
        );

    // ONLY 3 quick chips: Clear, +X% GST, Round (50% opacity in standby)
    let chips_row = div()
        .flex()
        .flex_row()
        .gap(px(10.0))
        .w_full()
        .opacity(if has_input { 1.0 } else { 0.50 })
        .child(
            caisse_button(
                "calc-chip-clear",
                "✕ Clear",
                theme.coral,
                theme.coral_content,
                theme.coral_border,
            )
            .flex_1()
            .h(px(40.0))
            .on_mouse_down(
                MouseButton::Left,
                cx.listener(|app, _, _, cx| {
                    if app.calculator.has_input() {
                        app.calculator.clear();
                        cx.notify();
                    }
                }),
            ),
        )
        .child(
            caisse_button(
                "calc-chip-gst",
                format!("+ {gst_rate}% GST"),
                theme.surface,
                theme.ink,
                theme.strong_border,
            )
            .flex_1()
            .h(px(40.0))
            .on_mouse_down(
                MouseButton::Left,
                cx.listener(|app, _, _, cx| {
                    if app.calculator.has_input() {
                        app.calc_add_gst();
                        cx.notify();
                    }
                }),
            ),
        )
        .child(
            caisse_button(
                "calc-chip-round",
                "≈ Round",
                theme.surface,
                theme.ink,
                theme.strong_border,
            )
            .flex_1()
            .h(px(40.0))
            .on_mouse_down(
                MouseButton::Left,
                cx.listener(|app, _, _, cx| {
                    if app.calculator.has_input() {
                        app.calc_round();
                        cx.notify();
                    }
                }),
            ),
        );

    // 4-column tactile keypad
    let keypad = div()
        .flex()
        .flex_col()
        .flex_1()
        .gap(px(10.0))
        .w_full()
        .child(
            div()
                .flex()
                .flex_row()
                .flex_1()
                .gap(px(10.0))
                .child(calc_key(
                    "k-ac",
                    "AC",
                    theme.coral,
                    theme.coral_content,
                    theme.coral_border,
                    1,
                    cx,
                    |app| {
                        app.calculator.clear();
                    },
                ))
                .child(calc_key(
                    "k-bs",
                    "⌫",
                    theme.surface,
                    theme.ink,
                    theme.strong_border,
                    1,
                    cx,
                    |app| {
                        let ind = app.use_indian_grouping();
                        app.calculator.backspace(ind);
                    },
                ))
                .child(calc_key(
                    "k-pct",
                    "%",
                    theme.lime,
                    theme.lime_content,
                    theme.lime_border,
                    1,
                    cx,
                    |app| {
                        let ind = app.use_indian_grouping();
                        app.calculator.input_percent(ind);
                    },
                ))
                .child(calc_key(
                    "k-div",
                    "÷",
                    theme.lime,
                    theme.lime_content,
                    theme.lime_border,
                    1,
                    cx,
                    |app| {
                        let ind = app.use_indian_grouping();
                        app.calculator.input_operator('÷', ind);
                    },
                )),
        )
        .child(
            div()
                .flex()
                .flex_row()
                .flex_1()
                .gap(px(10.0))
                .child(digit_key('7', theme, cx))
                .child(digit_key('8', theme, cx))
                .child(digit_key('9', theme, cx))
                .child(calc_key(
                    "k-mul",
                    "×",
                    theme.lime,
                    theme.lime_content,
                    theme.lime_border,
                    1,
                    cx,
                    |app| {
                        let ind = app.use_indian_grouping();
                        app.calculator.input_operator('×', ind);
                    },
                )),
        )
        .child(
            div()
                .flex()
                .flex_row()
                .flex_1()
                .gap(px(10.0))
                .child(digit_key('4', theme, cx))
                .child(digit_key('5', theme, cx))
                .child(digit_key('6', theme, cx))
                .child(calc_key(
                    "k-sub",
                    "−",
                    theme.lime,
                    theme.lime_content,
                    theme.lime_border,
                    1,
                    cx,
                    |app| {
                        let ind = app.use_indian_grouping();
                        app.calculator.input_operator('−', ind);
                    },
                )),
        )
        .child(
            div()
                .flex()
                .flex_row()
                .flex_1()
                .gap(px(10.0))
                .child(digit_key('1', theme, cx))
                .child(digit_key('2', theme, cx))
                .child(digit_key('3', theme, cx))
                .child(calc_key(
                    "k-add",
                    "+",
                    theme.lime,
                    theme.lime_content,
                    theme.lime_border,
                    1,
                    cx,
                    |app| {
                        let ind = app.use_indian_grouping();
                        app.calculator.input_operator('+', ind);
                    },
                )),
        )
        .child(
            div()
                .flex()
                .flex_row()
                .flex_1()
                .gap(px(10.0))
                .child(calc_key(
                    "k-0",
                    "0",
                    theme.zero_key_bg,
                    theme.zero_key_fg,
                    theme.strong_border,
                    2,
                    cx,
                    |app| {
                        let ind = app.use_indian_grouping();
                        app.calculator.input_digit('0', ind);
                    },
                ))
                .child(calc_key(
                    "k-dot",
                    ".",
                    theme.digit_bg,
                    theme.digit_fg,
                    theme.digit_border,
                    1,
                    cx,
                    |app| {
                        let ind = app.use_indian_grouping();
                        app.calculator.input_dot(ind);
                    },
                ))
                .child(calc_key(
                    "k-eq",
                    "=",
                    theme.lavender,
                    theme.lavender_content,
                    theme.lavender_border,
                    1,
                    cx,
                    |app| {
                        app.calc_evaluate();
                    },
                )),
        );

    let main_pane = div()
        .flex()
        .flex_col()
        .flex_1()
        .h_full()
        .gap(px(12.0))
        .child(display_card)
        .child(chips_row)
        .child(keypad);

    let body = if is_wide {
        div()
            .flex()
            .flex_row()
            .flex_1()
            .gap(px(16.0))
            .w_full()
            .h_full()
            .overflow_hidden()
            .child(main_pane)
            .child(render_inline_tape_pane(app, theme, cx))
            .into_any_element()
    } else {
        main_pane.into_any_element()
    };

    div()
        .flex()
        .flex_col()
        .size_full()
        .child(header)
        .child(body)
        .into_any_element()
}

fn digit_key(d: char, theme: CaisseTheme, cx: &mut Context<CaisseApp>) -> AnyElement {
    calc_key(
        SharedString::from(format!("k-{d}")),
        d.to_string(),
        theme.digit_bg,
        theme.digit_fg,
        theme.digit_border,
        1,
        cx,
        move |app| {
            let ind = app.use_indian_grouping();
            app.calculator.input_digit(d, ind);
        },
    )
}

#[allow(clippy::too_many_arguments)]
fn calc_key(
    id: impl Into<gpui::ElementId>,
    label: impl Into<SharedString>,
    bg: Rgba,
    fg: Rgba,
    border: Rgba,
    span: usize,
    cx: &mut Context<CaisseApp>,
    on_press: impl Fn(&mut CaisseApp) + 'static,
) -> AnyElement {
    let mut btn = div()
        .id(id)
        .flex()
        .items_center()
        .justify_center()
        .min_h(px(54.0))
        .rounded(px(14.0))
        .bg(bg)
        .border_1()
        .border_color(border)
        .text_xl()
        .font_weight(FontWeight::BOLD)
        .text_color(fg)
        .cursor_pointer()
        .hover(|s| s.opacity(0.90))
        .active(|s| s.opacity(0.75))
        .on_mouse_down(
            MouseButton::Left,
            cx.listener(move |app, _, _, cx| {
                on_press(app);
                cx.notify();
            }),
        )
        .child(label.into());

    if span == 2 {
        btn = btn.flex_grow(2.05).flex_basis(px(0.0)).min_w(px(120.0));
        btn.into_any_element()
    } else {
        btn.flex_1().into_any_element()
    }
}

fn render_inline_tape_pane(
    app: &CaisseApp,
    theme: CaisseTheme,
    cx: &mut Context<CaisseApp>,
) -> AnyElement {
    let mut card = caisse_card(theme, theme.surface, theme.strong_border)
        .w(px(330.0))
        .h_full()
        .p(px(14.0))
        .gap(px(10.0))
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
                        .child(format!("Calculation Tape ({})", app.calc_history.len())),
                )
                .child(
                    div()
                        .flex()
                        .flex_row()
                        .gap(px(6.0))
                        .child(
                            caisse_button(
                                "tape-inline-pdf",
                                "PDF",
                                theme.lavender,
                                theme.lavender_content,
                                theme.lavender_border,
                            )
                            .px(px(10.0))
                            .py(px(5.0))
                            .on_mouse_down(
                                MouseButton::Left,
                                cx.listener(|app, _, _, cx| {
                                    app.export_calc_tape_pdf();
                                    cx.notify();
                                }),
                            ),
                        )
                        .child(
                            caisse_button(
                                "tape-inline-clear",
                                "Clear",
                                theme.coral,
                                theme.coral_content,
                                theme.coral_border,
                            )
                            .px(px(10.0))
                            .py(px(5.0))
                            .on_mouse_down(
                                MouseButton::Left,
                                cx.listener(|app, _, _, cx| {
                                    app.request_clear_calc_tape();
                                    cx.notify();
                                }),
                            ),
                        ),
                ),
        );

    let mut list = div()
        .id("calc-inline-tape-scroll")
        .flex()
        .flex_col()
        .flex_1()
        .overflow_y_scroll()
        .gap(px(8.0));

    if app.calc_history.is_empty() {
        list = list.child(
            div()
                .p(px(16.0))
                .text_xs()
                .text_color(theme.ink_muted)
                .child("Press = on any calculation to record it here. Click any entry to reuse its result."),
        );
    } else {
        for (i, item) in app.calc_history.iter().take(60).enumerate() {
            let res_clone = item.result.clone();
            list = list.child(
                div()
                    .id(SharedString::from(format!("inline-tape-{i}")))
                    .flex()
                    .flex_col()
                    .gap(px(2.0))
                    .p(px(10.0))
                    .rounded(px(10.0))
                    .bg(theme.surface_dim)
                    .border_1()
                    .border_color(theme.border)
                    .cursor_pointer()
                    .hover(|s| s.opacity(0.86))
                    .on_mouse_down(
                        MouseButton::Left,
                        cx.listener(move |app, _, _, cx| {
                            let ind = app.use_indian_grouping();
                            app.calculator.load_value(&res_clone, ind);
                            cx.notify();
                        }),
                    )
                    .child(
                        div()
                            .text_xs()
                            .text_color(theme.ink_muted)
                            .child(format_datetime(item.timestamp_millis)),
                    )
                    .child(
                        div()
                            .text_xs()
                            .text_color(theme.ink)
                            .child(item.expression.clone()),
                    )
                    .child(
                        div()
                            .text_sm()
                            .font_weight(FontWeight::EXTRA_BOLD)
                            .text_color(theme.ink)
                            .child(format!("= {}", item.result)),
                    ),
            );
        }
    }

    card = card.child(list);
    card.into_any_element()
}

pub fn render_calc_tape_modal(
    app: &CaisseApp,
    theme: CaisseTheme,
    cx: &mut Context<CaisseApp>,
) -> AnyElement {
    let mut card = caisse_card(theme, theme.surface, theme.strong_border)
        .w(px(520.0))
        .max_h(px(620.0))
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
                        .text_lg()
                        .font_weight(FontWeight::EXTRA_BOLD)
                        .text_color(theme.ink)
                        .child(format!("Calculation History ({})", app.calc_history.len())),
                )
                .child(
                    div()
                        .flex()
                        .flex_row()
                        .gap(px(8.0))
                        .child(
                            caisse_button(
                                "tape-modal-pdf",
                                "Export PDF",
                                theme.lavender,
                                theme.lavender_content,
                                theme.lavender_border,
                            )
                            .on_mouse_down(
                                MouseButton::Left,
                                cx.listener(|app, _, _, cx| {
                                    app.export_calc_tape_pdf();
                                    cx.notify();
                                }),
                            ),
                        )
                        .child(
                            caisse_button(
                                "tape-modal-clear",
                                "Clear All",
                                theme.coral,
                                theme.coral_content,
                                theme.coral_border,
                            )
                            .on_mouse_down(
                                MouseButton::Left,
                                cx.listener(|app, _, _, cx| {
                                    app.request_clear_calc_tape();
                                    cx.notify();
                                }),
                            ),
                        )
                        .child(
                            caisse_button(
                                "tape-modal-close",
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
                ),
        );

    let mut list = div()
        .id("calc-modal-tape-scroll")
        .flex()
        .flex_col()
        .flex_1()
        .overflow_y_scroll()
        .gap(px(8.0));

    if app.calc_history.is_empty() {
        list = list.child(
            div()
                .p(px(24.0))
                .text_sm()
                .text_color(theme.ink_muted)
                .child("No calculations saved yet."),
        );
    } else {
        for (i, item) in app.calc_history.iter().enumerate() {
            let res_clone = item.result.clone();
            list = list.child(
                div()
                    .id(SharedString::from(format!("modal-tape-{i}")))
                    .flex()
                    .flex_row()
                    .items_center()
                    .justify_between()
                    .p(px(12.0))
                    .rounded(px(12.0))
                    .bg(theme.surface_dim)
                    .border_1()
                    .border_color(theme.border)
                    .cursor_pointer()
                    .on_mouse_down(
                        MouseButton::Left,
                        cx.listener(move |app, _, _, cx| {
                            let ind = app.use_indian_grouping();
                            app.calculator.load_value(&res_clone, ind);
                            app.active_modal = ActiveModal::None;
                            cx.notify();
                        }),
                    )
                    .child(
                        div()
                            .flex()
                            .flex_col()
                            .child(
                                div()
                                    .text_xs()
                                    .text_color(theme.ink_muted)
                                    .child(format_datetime(item.timestamp_millis)),
                            )
                            .child(
                                div()
                                    .text_sm()
                                    .text_color(theme.ink)
                                    .child(item.expression.clone()),
                            ),
                    )
                    .child(
                        div()
                            .text_base()
                            .font_weight(FontWeight::EXTRA_BOLD)
                            .text_color(theme.ink)
                            .child(format!("= {}", item.result)),
                    ),
            );
        }
    }

    card = card.child(list);
    card.into_any_element()
}

pub fn render_confirm_clear_calc_modal(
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
                .child("Clear Calculation History?"),
        )
        .child(
            div()
                .text_sm()
                .text_color(theme.ink_muted)
                .child("Confirm before clear is enabled. Permanently remove all saved calculator tape entries?"),
        )
        .child(
            div()
                .flex()
                .flex_row()
                .gap(px(10.0))
                .child(
                    caisse_button("calc-clear-cancel", "Cancel", theme.surface_high, theme.ink, theme.strong_border)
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
                    caisse_button("calc-clear-ok", "Clear Tape", theme.coral, theme.coral_content, theme.coral_border)
                        .flex_1()
                        .on_mouse_down(
                            MouseButton::Left,
                            cx.listener(|app, _, _, cx| {
                                app.confirm_clear_calc_tape();
                                cx.notify();
                            }),
                        ),
                ),
        )
        .into_any_element()
}
