use gpui::{
    AnimationExt, AnyElement, Context, Div, ElementId, FontWeight, MouseButton, Rgba, SharedString,
    div, prelude::*, px,
};

use crate::motion::{segment_offset, sliding_pill_spring};
use crate::state::{ActiveField, CaisseApp, FailsafeNotice, NoticeTone};
use crate::theme::CaisseTheme;

pub fn caisse_card(theme: CaisseTheme, bg: Rgba, border: Rgba) -> Div {
    div()
        .flex()
        .flex_col()
        .rounded(px(16.0))
        .bg(bg)
        .border_1()
        .border_color(border)
        .text_color(theme.ink)
}

pub fn caisse_button(
    id: impl Into<ElementId>,
    label: impl Into<SharedString>,
    bg: Rgba,
    fg: Rgba,
    border: Rgba,
) -> gpui::Stateful<Div> {
    div()
        .id(id)
        .flex()
        .flex_row()
        .items_center()
        .justify_center()
        .gap_2()
        .px(px(14.0))
        .py(px(10.0))
        .rounded(px(12.0))
        .bg(bg)
        .border_1()
        .border_color(border)
        .text_color(fg)
        .text_sm()
        .font_weight(FontWeight::SEMIBOLD)
        .cursor_pointer()
        .hover(|s| s.opacity(0.90))
        .active(|s| s.opacity(0.78))
        .child(label.into())
}

#[allow(clippy::too_many_arguments)]
pub fn sliding_segmented_control<T: Copy + PartialEq + 'static>(
    id_prefix: &'static str,
    theme: CaisseTheme,
    options: &'static [(T, &'static str)],
    selected: T,
    segment_width: f32,
    height: f32,
    cx: &mut Context<CaisseApp>,
    on_select: impl Fn(&mut CaisseApp, T) + Copy + 'static,
) -> AnyElement {
    let selected_idx = options
        .iter()
        .position(|(v, _)| *v == selected)
        .unwrap_or(0);
    let total_width = (options.len() as f32) * segment_width + 6.0;
    let thumb_target = px(3.0) + segment_offset(selected_idx, segment_width);
    let thumb_h = (height - 6.0).max(24.0);

    let mut row = div()
        .relative()
        .flex()
        .flex_row()
        .items_center()
        .w(px(total_width))
        .h(px(height))
        .p(px(3.0))
        .rounded(px(12.0))
        .bg(theme.surface_dim)
        .border_1()
        .border_color(theme.strong_border);

    row = row.child(
        div()
            .absolute()
            .top(px(3.0))
            .h(px(thumb_h))
            .w(px(segment_width))
            .rounded(px(9.0))
            .bg(theme.lime)
            .border_1()
            .border_color(theme.lime_border)
            .with_spring(
                SharedString::from(format!("{id_prefix}-thumb")),
                sliding_pill_spring(thumb_target),
                |this, left| this.left(left),
            ),
    );

    for (idx, (val, label)) in options.iter().enumerate() {
        let is_active = *val == selected;
        let val_copy = *val;
        row = row.child(
            div()
                .id(SharedString::from(format!("{id_prefix}-seg-{idx}")))
                .relative()
                .flex()
                .items_center()
                .justify_center()
                .w(px(segment_width))
                .h(px(thumb_h))
                .cursor_pointer()
                .text_sm()
                .font_weight(if is_active {
                    FontWeight::BOLD
                } else {
                    FontWeight::MEDIUM
                })
                .text_color(if is_active {
                    theme.lime_content
                } else {
                    theme.ink_muted
                })
                .on_mouse_down(
                    MouseButton::Left,
                    cx.listener(move |app, _, _, cx| {
                        on_select(app, val_copy);
                        cx.notify();
                    }),
                )
                .child(*label),
        );
    }

    row.into_any_element()
}

#[allow(clippy::too_many_arguments)]
pub fn full_green_toggle_tile(
    id: &'static str,
    theme: CaisseTheme,
    title: &'static str,
    subtitle: &'static str,
    checked: bool,
    compact: bool,
    cx: &mut Context<CaisseApp>,
    on_toggle: impl Fn(&mut CaisseApp) + 'static,
) -> AnyElement {
    let bg = if checked { theme.lime } else { theme.surface };
    let border = if checked {
        theme.lime_border
    } else {
        theme.strong_border
    };
    let title_color = if checked {
        theme.lime_content
    } else {
        theme.ink
    };
    let sub_color = if checked {
        if theme.is_dark {
            theme.lime_content
        } else {
            theme.lime_border
        }
    } else {
        theme.ink_muted
    };
    let pad_y = if compact { 9.0 } else { 13.0 };
    let thumb_x = px(if checked { 22.0 } else { 2.0 });

    div()
        .id(id)
        .flex()
        .flex_row()
        .items_center()
        .justify_between()
        .gap_3()
        .w_full()
        .px(px(14.0))
        .py(px(pad_y))
        .rounded(px(12.0))
        .bg(bg)
        .border_1()
        .border_color(border)
        .cursor_pointer()
        .hover(|s| s.opacity(0.94))
        .on_mouse_down(
            MouseButton::Left,
            cx.listener(move |app, _, _, cx| {
                on_toggle(app);
                cx.notify();
            }),
        )
        .child(
            div()
                .flex()
                .flex_col()
                .flex_1()
                .gap(px(2.0))
                .child(
                    div()
                        .text_sm()
                        .font_weight(FontWeight::BOLD)
                        .text_color(title_color)
                        .child(title),
                )
                .child(div().text_xs().text_color(sub_color).child(subtitle)),
        )
        .child(
            div()
                .relative()
                .w(px(44.0))
                .h(px(24.0))
                .rounded_full()
                .bg(if checked {
                    theme.hero_pill_bg
                } else {
                    theme.surface_high
                })
                .border_1()
                .border_color(border)
                .child(
                    div()
                        .absolute()
                        .top(px(2.0))
                        .size(px(18.0))
                        .rounded_full()
                        .bg(if checked { theme.lime } else { theme.ink_muted })
                        .with_spring(
                            SharedString::from(format!("{id}-knob")),
                            sliding_pill_spring(thumb_x),
                            |this, left| this.left(left),
                        ),
                ),
        )
        .into_any_element()
}

#[allow(clippy::too_many_arguments)]
pub fn caisse_text_box(
    id: impl Into<ElementId>,
    theme: CaisseTheme,
    value: &str,
    placeholder: &'static str,
    masked: bool,
    target_field: ActiveField,
    active_field: &ActiveField,
    cx: &mut Context<CaisseApp>,
) -> AnyElement {
    let is_focused = *active_field == target_field;
    let display = if value.is_empty() {
        if is_focused {
            "|".to_string()
        } else {
            placeholder.to_string()
        }
    } else if masked {
        let stars: String = "•".repeat(value.chars().count());
        if is_focused {
            format!("{stars}|")
        } else {
            stars
        }
    } else if is_focused {
        format!("{value}|")
    } else {
        value.to_string()
    };

    let text_color = if value.is_empty() && !is_focused {
        theme.ink_muted
    } else {
        theme.ink
    };

    let border = if is_focused {
        theme.lime_border
    } else {
        theme.strong_border
    };

    div()
        .id(id)
        .flex()
        .flex_row()
        .items_center()
        .w_full()
        .min_h(px(38.0))
        .px(px(12.0))
        .py(px(8.0))
        .rounded(px(10.0))
        .bg(if is_focused {
            theme.surface
        } else {
            theme.surface_dim
        })
        .border_1()
        .border_color(border)
        .cursor_text()
        .text_sm()
        .text_color(text_color)
        .on_mouse_down(
            MouseButton::Left,
            cx.listener(move |app, _, window, cx| {
                app.active_field = target_field.clone();
                app.focus_handle.focus(window, cx);
                cx.notify();
            }),
        )
        .child(display)
        .into_any_element()
}

pub fn render_failsafe_chip(
    notice: &FailsafeNotice,
    theme: CaisseTheme,
    cx: &mut Context<CaisseApp>,
) -> AnyElement {
    let (bg, border, fg, badge) = match notice.tone {
        NoticeTone::Success => (theme.lime, theme.lime_border, theme.lime_content, "OK"),
        NoticeTone::Info => (
            theme.lavender,
            theme.lavender_border,
            theme.lavender_content,
            "INFO",
        ),
        NoticeTone::Warning => (theme.surface_high, theme.strong_border, theme.ink, "NOTE"),
        NoticeTone::Error => (theme.coral, theme.coral_border, theme.coral_content, "SAFE"),
    };

    div()
        .absolute()
        .bottom(px(20.0))
        .right(px(20.0))
        .max_w(px(420.0))
        .flex()
        .flex_row()
        .items_center()
        .gap_3()
        .px(px(14.0))
        .py(px(11.0))
        .rounded(px(14.0))
        .bg(bg)
        .border_2()
        .border_color(border)
        .text_color(fg)
        .child(
            div()
                .px(px(7.0))
                .py(px(3.0))
                .rounded(px(6.0))
                .bg(theme.hero_pill_bg)
                .text_color(theme.hero_pill_fg)
                .text_xs()
                .font_weight(FontWeight::BOLD)
                .child(badge),
        )
        .child(
            div()
                .flex()
                .flex_col()
                .flex_1()
                .gap(px(2.0))
                .child(
                    div()
                        .text_sm()
                        .font_weight(FontWeight::BOLD)
                        .child(notice.title.clone()),
                )
                .child(div().text_xs().opacity(0.90).child(notice.detail.clone())),
        )
        .child(
            div()
                .id("failsafe-notice-close")
                .flex()
                .items_center()
                .justify_center()
                .size(px(28.0))
                .rounded_full()
                .bg(theme.hero_pill_bg)
                .text_color(theme.hero_pill_fg)
                .text_sm()
                .font_weight(FontWeight::BOLD)
                .cursor_pointer()
                .hover(|s| s.opacity(0.82))
                .on_mouse_down(
                    MouseButton::Left,
                    cx.listener(|app, _, _, cx| {
                        app.dismiss_notice();
                        cx.notify();
                    }),
                )
                .child("×"),
        )
        .into_any_element()
}

pub fn render_modal_scrim(
    theme: CaisseTheme,
    cx: &mut Context<CaisseApp>,
    align_bottom: bool,
    content: AnyElement,
) -> AnyElement {
    let mut overlay = div()
        .id("modal-backdrop-scrim")
        .absolute()
        .inset_0()
        .flex()
        .flex_col()
        .items_center()
        .bg(theme.modal_scrim)
        .p(px(20.0))
        .on_mouse_down(
            MouseButton::Left,
            cx.listener(|app, _, _, cx| {
                app.active_modal = crate::state::ActiveModal::None;
                app.active_field = ActiveField::None;
                cx.notify();
            }),
        );

    overlay = if align_bottom {
        overlay.justify_end()
    } else {
        overlay.justify_center()
    };

    overlay
        .child(
            div()
                .id("modal-card-stop-prop")
                .on_mouse_down(MouseButton::Left, |_, _, cx| {
                    cx.stop_propagation();
                })
                .child(content),
        )
        .into_any_element()
}
