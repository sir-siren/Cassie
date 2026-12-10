use caisse_core::analytics::{bigint_ratio, compare_slips};
use caisse_core::counter::format_datetime;
use caisse_core::currency::{format_compact_rupee, format_signed_delta, format_whole};
use caisse_core::models::{AnalyticsRange, CashFlowType, INR_DENOMINATIONS};
use gpui::{AnyElement, Context, FontWeight, MouseButton, SharedString, div, prelude::*, px};
use num_traits::Signed;

use crate::components::{caisse_button, caisse_card, caisse_text_box, sliding_segmented_control};
use crate::state::{ActiveField, ActiveModal, CaisseApp, HistorySubTab};
use crate::theme::CaisseTheme;

const HISTORY_TABS: [(HistorySubTab, &str); 2] = [
    (HistorySubTab::Ledger, "Ledger"),
    (HistorySubTab::Analytics, "Analytics"),
];

pub fn render_history_view(
    app: &mut CaisseApp,
    theme: CaisseTheme,
    is_wide: bool,
    cx: &mut Context<CaisseApp>,
) -> AnyElement {
    let header = div()
        .flex()
        .flex_row()
        .items_center()
        .justify_between()
        .w_full()
        .pb(px(12.0))
        .child(
            div()
                .flex()
                .flex_col()
                .child(
                    div()
                        .text_2xl()
                        .font_weight(FontWeight::EXTRA_BOLD)
                        .text_color(theme.ink)
                        .child("History"),
                )
                .child(
                    div()
                        .text_xs()
                        .text_color(theme.ink_muted)
                        .child(format!("{} saved slips", app.cash_history.len())),
                ),
        )
        .child(sliding_segmented_control(
            "history-subtab",
            theme,
            &HISTORY_TABS,
            app.history_sub_tab,
            106.0,
            40.0,
            cx,
            |app, sub| {
                app.history_sub_tab = sub;
            },
        ));

    let body = match app.history_sub_tab {
        HistorySubTab::Ledger => render_ledger_tab(app, theme, cx),
        HistorySubTab::Analytics => render_analytics_tab(app, theme, is_wide, cx),
    };

    div()
        .flex()
        .flex_col()
        .size_full()
        .child(header)
        .child(body)
        .into_any_element()
}

fn render_ledger_tab(
    app: &CaisseApp,
    theme: CaisseTheme,
    cx: &mut Context<CaisseApp>,
) -> AnyElement {
    let indian = app.use_indian_grouping();
    let compact = app.settings.compact_rows;
    let (today_count, cash_in, cash_out, net) = app.today_ledger_summary();
    let filtered = app.filtered_ledger();

    let today_hero = caisse_card(theme, theme.lime_hero, theme.lime_border)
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
                        .flex()
                        .flex_col()
                        .child(
                            div()
                                .text_xs()
                                .font_weight(FontWeight::BOLD)
                                .text_color(theme.lime_content)
                                .child("TODAY'S NET FLOW"),
                        )
                        .child(
                            div()
                                .text_2xl()
                                .font_weight(FontWeight::EXTRA_BOLD)
                                .text_color(theme.lime_content)
                                .child(format_whole(&net, indian)),
                        ),
                )
                .child(
                    div()
                        .flex()
                        .flex_row()
                        .items_center()
                        .gap(px(8.0))
                        .child(
                            div()
                                .px(px(10.0))
                                .py(px(5.0))
                                .rounded_full()
                                .bg(theme.hero_pill_bg)
                                .text_color(theme.hero_pill_fg)
                                .text_xs()
                                .font_weight(FontWeight::BOLD)
                                .child(format!("{today_count} SLIPS")),
                        )
                        .child(
                            caisse_button(
                                "ledger-audit-pdf",
                                "Audit PDF",
                                theme.hero_pill_bg,
                                theme.hero_pill_fg,
                                theme.strong_border,
                            )
                            .py(px(6.0))
                            .on_mouse_down(
                                MouseButton::Left,
                                cx.listener(|app, _, _, cx| {
                                    app.export_audit_pdf();
                                    cx.notify();
                                }),
                            ),
                        ),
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
                        .p(px(10.0))
                        .rounded(px(12.0))
                        .bg(theme.surface)
                        .border_1()
                        .border_color(theme.strong_border)
                        .child(
                            div()
                                .text_xs()
                                .font_weight(FontWeight::BOLD)
                                .text_color(theme.credit)
                                .child("↙ CASH IN"),
                        )
                        .child(
                            div()
                                .text_base()
                                .font_weight(FontWeight::EXTRA_BOLD)
                                .text_color(theme.ink)
                                .child(format_whole(&cash_in, indian)),
                        ),
                )
                .child(
                    div()
                        .flex_1()
                        .p(px(10.0))
                        .rounded(px(12.0))
                        .bg(theme.coral)
                        .border_1()
                        .border_color(theme.coral_border)
                        .child(
                            div()
                                .text_xs()
                                .font_weight(FontWeight::BOLD)
                                .text_color(theme.coral_content)
                                .child("↗ CASH OUT"),
                        )
                        .child(
                            div()
                                .text_base()
                                .font_weight(FontWeight::EXTRA_BOLD)
                                .text_color(theme.coral_content)
                                .child(format_whole(&cash_out, indian)),
                        ),
                ),
        );

    let filter_row = div()
        .flex()
        .flex_row()
        .items_center()
        .gap(px(10.0))
        .w_full()
        .child(div().flex_1().child(caisse_text_box(
            "ledger-search-input",
            theme,
            &app.history_search,
            "Search slips by party, shift, amount...",
            false,
            ActiveField::HistorySearch,
            &app.active_field,
            cx,
        )))
        .child(
            div().flex().flex_row().gap(px(6.0)).children(
                [
                    (None, "All"),
                    (Some(CashFlowType::CashIn), "In"),
                    (Some(CashFlowType::CashOut), "Out"),
                    (Some(CashFlowType::CountOnly), "Count"),
                ]
                .into_iter()
                .map(|(f, label)| {
                    let active = app.history_flow_filter == f;
                    div()
                        .id(SharedString::from(format!("ledger-filter-{label}")))
                        .px(px(12.0))
                        .py(px(8.0))
                        .rounded(px(10.0))
                        .bg(if active { theme.lime } else { theme.surface })
                        .border_1()
                        .border_color(if active {
                            theme.lime_border
                        } else {
                            theme.strong_border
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
                                app.history_flow_filter = f;
                                cx.notify();
                            }),
                        )
                        .child(label)
                }),
            ),
        );

    let mut list = div()
        .id("ledger-scroll")
        .flex()
        .flex_col()
        .flex_1()
        .overflow_y_scroll()
        .gap(px(if compact { 8.0 } else { 12.0 }))
        .pb(px(24.0))
        .child(today_hero)
        .child(filter_row);

    if filtered.is_empty() {
        list = list.child(
            caisse_card(theme, theme.surface, theme.border)
                .w_full()
                .items_center()
                .justify_center()
                .py(px(48.0))
                .gap(px(8.0))
                .child(
                    div()
                        .flex()
                        .items_center()
                        .justify_center()
                        .size(px(54.0))
                        .rounded(px(14.0))
                        .bg(theme.lime)
                        .border_1()
                        .border_color(theme.lime_border)
                        .text_2xl()
                        .text_color(theme.lime_content)
                        .child("◷"),
                )
                .child(
                    div()
                        .text_base()
                        .font_weight(FontWeight::EXTRA_BOLD)
                        .text_color(theme.ink)
                        .child("No Saved Slips Yet"),
                )
                .child(div().text_xs().text_color(theme.ink_muted).child(
                    "Count notes in Counter and click Save to History to build your daily ledger.",
                )),
        );
    } else {
        for rec in filtered {
            let id = rec.id;
            let (badge_bg, badge_fg, badge_border) = match rec.flow_type {
                CashFlowType::CashIn => (theme.lime, theme.lime_content, theme.lime_border),
                CashFlowType::CashOut => (theme.coral, theme.coral_content, theme.coral_border),
                CashFlowType::CountOnly => (
                    theme.lavender,
                    theme.lavender_content,
                    theme.lavender_border,
                ),
            };
            let subtitle = if !rec.party_name.is_empty() {
                format!(
                    "{}  •  {}",
                    rec.party_name,
                    format_datetime(rec.timestamp_millis)
                )
            } else if !rec.shift_tag.is_empty() {
                format!(
                    "{}  •  {}",
                    rec.shift_tag,
                    format_datetime(rec.timestamp_millis)
                )
            } else {
                format_datetime(rec.timestamp_millis)
            };

            list = list.child(
                div()
                    .id(SharedString::from(format!("slip-row-{id}")))
                    .flex()
                    .flex_row()
                    .items_center()
                    .justify_between()
                    .w_full()
                    .px(px(14.0))
                    .py(px(if compact { 10.0 } else { 14.0 }))
                    .rounded(px(14.0))
                    .bg(theme.surface)
                    .border_1()
                    .border_color(theme.strong_border)
                    .cursor_pointer()
                    .hover(|s| s.opacity(0.92))
                    .on_mouse_down(
                        MouseButton::Left,
                        cx.listener(move |app, _, _, cx| {
                            app.active_modal = ActiveModal::SlipDetail(id);
                            cx.notify();
                        }),
                    )
                    .child(
                        div()
                            .flex()
                            .flex_col()
                            .gap(px(4.0))
                            .child(
                                div()
                                    .flex()
                                    .flex_row()
                                    .items_center()
                                    .gap(px(8.0))
                                    .child(
                                        div()
                                            .px(px(8.0))
                                            .py(px(2.0))
                                            .rounded(px(6.0))
                                            .bg(badge_bg)
                                            .border_1()
                                            .border_color(badge_border)
                                            .text_xs()
                                            .font_weight(FontWeight::BOLD)
                                            .text_color(badge_fg)
                                            .child(rec.flow_type.label()),
                                    )
                                    .child(
                                        div()
                                            .text_xs()
                                            .text_color(theme.ink_muted)
                                            .child(format!("{} pcs", rec.total_pieces)),
                                    ),
                            )
                            .child(div().text_xs().text_color(theme.ink_muted).child(subtitle)),
                    )
                    .child(
                        div()
                            .text_lg()
                            .font_weight(FontWeight::EXTRA_BOLD)
                            .text_color(theme.ink)
                            .child(format_whole(&rec.shift_grand_total(), indian)),
                    ),
            );
        }
    }

    list.into_any_element()
}

fn render_analytics_tab(
    app: &mut CaisseApp,
    theme: CaisseTheme,
    is_wide: bool,
    cx: &mut Context<CaisseApp>,
) -> AnyElement {
    let indian = app.use_indian_grouping();
    let selected_range = app.analytics_range;
    let snap = app.get_analytics_snapshot();

    // All 5 timeframe chips live exclusively in Analytics (Today, 7 Days, 30 Days, Month, All Time)
    let range_chips = div()
        .flex()
        .flex_row()
        .flex_wrap()
        .gap(px(8.0))
        .w_full()
        .children(AnalyticsRange::ALL.into_iter().map(|range| {
            let active = selected_range == range;
            div()
                .id(SharedString::from(format!("an-range-{}", range.label())))
                .flex()
                .items_center()
                .justify_center()
                .h(px(36.0))
                .px(px(14.0))
                .rounded(px(10.0))
                .bg(if active { theme.lime } else { theme.surface })
                .border_1()
                .border_color(if active {
                    theme.lime_border
                } else {
                    theme.strong_border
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
                        app.analytics_range = range;
                        app.invalidate_analytics();
                        cx.notify();
                    }),
                )
                .child(range.label())
        }));

    let kpi_row = div()
        .flex()
        .flex_row()
        .flex_wrap()
        .gap(px(10.0))
        .w_full()
        .child(kpi_card(
            "Net Flow",
            format_whole(&snap.net_flow, indian),
            theme.lime_hero,
            theme.lime_content,
            theme.lime_border,
            theme,
        ))
        .child(kpi_card(
            "Cash In",
            format_whole(&snap.total_cash_in, indian),
            theme.surface,
            theme.credit,
            theme.strong_border,
            theme,
        ))
        .child(kpi_card(
            "Cash Out",
            format_whole(&snap.total_cash_out, indian),
            theme.coral,
            theme.coral_content,
            theme.coral_border,
            theme,
        ))
        .child(kpi_card(
            "Avg Slip",
            format_whole(&snap.average_slip, indian),
            theme.lavender,
            theme.lavender_content,
            theme.lavender_border,
            theme,
        ));

    // Real-data Bar Chart for EVERY timeframe (Today, 7 Days, 30 Days, Month, All Time)
    let bar_chart = caisse_card(theme, theme.surface, theme.strong_border)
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
                        .flex()
                        .flex_col()
                        .child(
                            div()
                                .text_base()
                                .font_weight(FontWeight::EXTRA_BOLD)
                                .text_color(theme.ink)
                                .child(snap.chart_title.clone()),
                        )
                        .child(div().text_xs().text_color(theme.ink_muted).child(format!(
                            "{}  •  {} slips  •  {} pcs",
                            snap.chart_subtitle, snap.slip_count, snap.total_pieces
                        ))),
                ),
        )
        .child(
            div()
                .flex()
                .flex_row()
                .items_end()
                .justify_around()
                .w_full()
                .h(px(184.0))
                .pt(px(16.0))
                .px(px(6.0))
                .rounded(px(12.0))
                .bg(theme.surface_dim)
                .border_1()
                .border_color(theme.border)
                .children(snap.buckets.iter().map(|b| {
                    let bar_h = if b.value.is_positive() {
                        (b.ratio * 116.0).max(12.0)
                    } else {
                        6.0
                    };
                    div()
                        .flex()
                        .flex_col()
                        .items_center()
                        .justify_end()
                        .flex_1()
                        .h_full()
                        .gap(px(5.0))
                        .pb(px(8.0))
                        .child(
                            div()
                                .text_xs()
                                .font_weight(FontWeight::BOLD)
                                .text_color(if b.value.is_positive() {
                                    theme.ink
                                } else {
                                    theme.ink_muted
                                })
                                .child(if b.value.is_positive() {
                                    format_compact_rupee(&b.value, indian)
                                } else {
                                    "0".to_string()
                                }),
                        )
                        .child(
                            div()
                                .w(px(28.0))
                                .h(px(bar_h))
                                .rounded_t(px(8.0))
                                .bg(if b.value.is_positive() {
                                    theme.lime
                                } else {
                                    theme.surface_high
                                })
                                .border_1()
                                .border_color(if b.value.is_positive() {
                                    theme.lime_border
                                } else {
                                    theme.border
                                }),
                        )
                        .child(
                            div()
                                .text_xs()
                                .font_weight(FontWeight::SEMIBOLD)
                                .text_color(theme.ink_muted)
                                .child(b.label.clone()),
                        )
                })),
        );

    let total_channels = snap.total_all_channels();
    let mix_card = caisse_card(theme, theme.surface, theme.strong_border)
        .flex_1()
        .p(px(16.0))
        .gap(px(10.0))
        .child(
            div()
                .text_sm()
                .font_weight(FontWeight::EXTRA_BOLD)
                .text_color(theme.ink)
                .child("Payment Channel Mix"),
        )
        .child(channel_bar(
            "Cash In",
            &snap.total_cash_in,
            &total_channels,
            theme.lime,
            theme,
            indian,
        ))
        .child(channel_bar(
            "UPI",
            &snap.total_upi,
            &total_channels,
            theme.lavender,
            theme,
            indian,
        ))
        .child(channel_bar(
            "Card",
            &snap.total_card,
            &total_channels,
            theme.credit,
            theme,
            indian,
        ))
        .child(channel_bar(
            "Bank",
            &snap.total_bank,
            &total_channels,
            theme.coral,
            theme,
            indian,
        ));

    let mut top_card = caisse_card(theme, theme.surface, theme.strong_border)
        .flex_1()
        .p(px(16.0))
        .gap(px(10.0))
        .child(
            div()
                .text_sm()
                .font_weight(FontWeight::EXTRA_BOLD)
                .text_color(theme.ink)
                .child("Top 5 Denominations"),
        );

    if snap.top_denominations.is_empty() {
        top_card = top_card.child(
            div()
                .text_xs()
                .text_color(theme.ink_muted)
                .child("Save slips in this timeframe to see top denominations."),
        );
    } else {
        for stat in &snap.top_denominations {
            top_card = top_card.child(
                div()
                    .flex()
                    .flex_col()
                    .gap(px(4.0))
                    .child(
                        div()
                            .flex()
                            .flex_row()
                            .justify_between()
                            .text_xs()
                            .child(
                                div()
                                    .font_weight(FontWeight::BOLD)
                                    .text_color(theme.ink)
                                    .child(format!(
                                        "₹{} {} ({} pcs)",
                                        stat.spec.label,
                                        stat.spec.display_kind(),
                                        stat.total_pieces
                                    )),
                            )
                            .child(
                                div()
                                    .font_weight(FontWeight::BOLD)
                                    .text_color(theme.ink)
                                    .child(format_whole(&stat.total_value, indian)),
                            ),
                    )
                    .child(
                        div()
                            .w_full()
                            .h(px(8.0))
                            .rounded_full()
                            .bg(theme.surface_dim)
                            .child(
                                div()
                                    .h_full()
                                    .w(gpui::relative(stat.ratio.max(0.05)))
                                    .rounded_full()
                                    .bg(theme.denom_badge_bg(stat.spec))
                                    .border_1()
                                    .border_color(theme.strong_border),
                            ),
                    ),
            );
        }
    }

    let bottom_grid = if is_wide {
        div()
            .flex()
            .flex_row()
            .gap(px(14.0))
            .w_full()
            .child(mix_card)
            .child(top_card)
            .into_any_element()
    } else {
        div()
            .flex()
            .flex_col()
            .gap(px(14.0))
            .w_full()
            .child(mix_card)
            .child(top_card)
            .into_any_element()
    };

    div()
        .id("analytics-scroll")
        .flex()
        .flex_col()
        .flex_1()
        .overflow_y_scroll()
        .gap(px(14.0))
        .pb(px(28.0))
        .child(range_chips)
        .child(kpi_row)
        .child(bar_chart)
        .child(bottom_grid)
        .into_any_element()
}

fn kpi_card(
    label: &'static str,
    val: String,
    bg: gpui::Rgba,
    fg: gpui::Rgba,
    border: gpui::Rgba,
    theme: CaisseTheme,
) -> AnyElement {
    caisse_card(theme, bg, border)
        .flex_1()
        .min_w(px(140.0))
        .p(px(12.0))
        .gap(px(4.0))
        .child(
            div()
                .text_xs()
                .font_weight(FontWeight::BOLD)
                .text_color(fg)
                .opacity(0.85)
                .child(label),
        )
        .child(
            div()
                .text_lg()
                .font_weight(FontWeight::EXTRA_BOLD)
                .text_color(fg)
                .child(val),
        )
        .into_any_element()
}

fn channel_bar(
    label: &'static str,
    part: &num_bigint::BigInt,
    whole: &num_bigint::BigInt,
    fill: gpui::Rgba,
    theme: CaisseTheme,
    indian: bool,
) -> AnyElement {
    let ratio = bigint_ratio(part, whole);
    div()
        .flex()
        .flex_col()
        .gap(px(4.0))
        .child(
            div()
                .flex()
                .flex_row()
                .justify_between()
                .text_xs()
                .child(
                    div()
                        .font_weight(FontWeight::BOLD)
                        .text_color(theme.ink)
                        .child(label),
                )
                .child(
                    div()
                        .text_color(theme.ink_muted)
                        .child(format_whole(part, indian)),
                ),
        )
        .child(
            div()
                .w_full()
                .h(px(8.0))
                .rounded_full()
                .bg(theme.surface_dim)
                .child(
                    div()
                        .h_full()
                        .w(gpui::relative(if part.is_positive() {
                            ratio.max(0.04)
                        } else {
                            0.0
                        }))
                        .rounded_full()
                        .bg(fill),
                ),
        )
        .into_any_element()
}

pub fn render_slip_detail_modal(
    app: &CaisseApp,
    slip_id: i64,
    theme: CaisseTheme,
    cx: &mut Context<CaisseApp>,
) -> AnyElement {
    let Some(rec) = app.find_slip(slip_id) else {
        return caisse_card(theme, theme.surface, theme.strong_border)
            .p(px(20.0))
            .child("Slip not found.")
            .into_any_element();
    };
    let indian = app.use_indian_grouping();
    let other_slip_id = app
        .cash_history
        .iter()
        .find(|r| r.id != slip_id)
        .map(|r| r.id);

    let mut rows = div().flex().flex_col().gap(px(6.0));
    for spec in INR_DENOMINATIONS {
        if let Some(qty) = rec.counts.get(spec.id)
            && qty.is_positive()
        {
            let sub = qty * num_bigint::BigInt::from(spec.value);
            rows = rows.child(
                div()
                    .flex()
                    .flex_row()
                    .justify_between()
                    .px(px(10.0))
                    .py(px(6.0))
                    .rounded(px(8.0))
                    .bg(theme.surface_dim)
                    .text_xs()
                    .child(format!("₹{} {} × {}", spec.label, spec.display_kind(), qty))
                    .child(
                        div()
                            .font_weight(FontWeight::BOLD)
                            .child(format_whole(&sub, indian)),
                    ),
            );
        }
    }

    let mut actions = div()
        .flex()
        .flex_row()
        .flex_wrap()
        .gap(px(8.0))
        .child(
            caisse_button(
                "slip-reload",
                "Reload in Counter",
                theme.lime,
                theme.lime_content,
                theme.lime_border,
            )
            .on_mouse_down(
                MouseButton::Left,
                cx.listener(move |app, _, _, cx| {
                    app.reload_slip_into_counter(slip_id);
                    cx.notify();
                }),
            ),
        )
        .child(
            caisse_button(
                "slip-copy",
                "Copy",
                theme.surface_high,
                theme.ink,
                theme.strong_border,
            )
            .on_mouse_down(
                MouseButton::Left,
                cx.listener(move |app, _, _, cx| {
                    app.copy_slip_by_id(slip_id, cx);
                    cx.notify();
                }),
            ),
        )
        .child(
            caisse_button(
                "slip-pdf",
                "White PDF",
                theme.lavender,
                theme.lavender_content,
                theme.lavender_border,
            )
            .on_mouse_down(
                MouseButton::Left,
                cx.listener(move |app, _, _, cx| {
                    app.export_slip_pdf_by_id(slip_id);
                    cx.notify();
                }),
            ),
        );

    if let Some(other_id) = other_slip_id {
        actions = actions.child(
            caisse_button(
                "slip-compare",
                "Compare",
                theme.surface,
                theme.ink,
                theme.strong_border,
            )
            .on_mouse_down(
                MouseButton::Left,
                cx.listener(move |app, _, _, cx| {
                    app.active_modal = ActiveModal::SlipCompare {
                        slip_a_id: slip_id,
                        slip_b_id: other_id,
                    };
                    cx.notify();
                }),
            ),
        );
    }

    actions = actions.child(
        caisse_button(
            "slip-delete",
            "Delete",
            theme.coral,
            theme.coral_content,
            theme.coral_border,
        )
        .on_mouse_down(
            MouseButton::Left,
            cx.listener(move |app, _, _, cx| {
                app.delete_slip(slip_id);
                cx.notify();
            }),
        ),
    );

    caisse_card(theme, theme.surface, theme.strong_border)
        .w(px(540.0))
        .max_h(px(620.0))
        .p(px(18.0))
        .gap(px(12.0))
        .child(
            div()
                .flex()
                .flex_row()
                .justify_between()
                .items_center()
                .child(
                    div()
                        .flex()
                        .flex_col()
                        .child(
                            div()
                                .text_lg()
                                .font_weight(FontWeight::EXTRA_BOLD)
                                .child(format_whole(&rec.shift_grand_total(), indian)),
                        )
                        .child(div().text_xs().text_color(theme.ink_muted).child(format!(
                            "{}  •  {}  •  {} pcs",
                            rec.flow_type.label(),
                            format_datetime(rec.timestamp_millis),
                            rec.total_pieces
                        ))),
                )
                .child(
                    caisse_button(
                        "slip-detail-close",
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
        .child(
            div()
                .id("slip-detail-rows")
                .flex_1()
                .overflow_y_scroll()
                .child(rows),
        )
        .child(actions)
        .into_any_element()
}

pub fn render_slip_compare_modal(
    app: &CaisseApp,
    slip_a_id: i64,
    slip_b_id: i64,
    theme: CaisseTheme,
    cx: &mut Context<CaisseApp>,
) -> AnyElement {
    let (Some(a), Some(b)) = (app.find_slip(slip_a_id), app.find_slip(slip_b_id)) else {
        return caisse_card(theme, theme.surface, theme.strong_border)
            .p(px(20.0))
            .child("Need two slips to compare.")
            .into_any_element();
    };
    let indian = app.use_indian_grouping();
    let cmp = compare_slips(a, b);

    let mut rows = div().flex().flex_col().gap(px(6.0));
    for r in &cmp.rows {
        rows = rows.child(
            div()
                .flex()
                .flex_row()
                .justify_between()
                .px(px(10.0))
                .py(px(6.0))
                .rounded(px(8.0))
                .bg(theme.surface_dim)
                .text_xs()
                .child(format!("₹{} {}", r.spec.label, r.spec.display_kind()))
                .child(format!("{} -> {}", r.qty_a, r.qty_b))
                .child(
                    div()
                        .font_weight(FontWeight::BOLD)
                        .text_color(if r.value_delta.is_positive() {
                            theme.credit
                        } else if r.value_delta.is_negative() {
                            theme.debit
                        } else {
                            theme.ink_muted
                        })
                        .child(format_signed_delta(&r.value_delta, indian)),
                ),
        );
    }

    caisse_card(theme, theme.surface, theme.strong_border)
        .w(px(560.0))
        .max_h(px(620.0))
        .p(px(18.0))
        .gap(px(12.0))
        .child(
            div()
                .flex()
                .flex_row()
                .justify_between()
                .items_center()
                .child(
                    div()
                        .flex()
                        .flex_col()
                        .child(
                            div()
                                .text_lg()
                                .font_weight(FontWeight::EXTRA_BOLD)
                                .child("Slip Side-by-Side Comparison"),
                        )
                        .child(div().text_xs().text_color(theme.ink_muted).child(format!(
                            "Delta: {} ({} pcs)",
                            format_signed_delta(&cmp.total_delta, indian),
                            cmp.pieces_delta
                        ))),
                )
                .child(
                    caisse_button(
                        "slip-cmp-close",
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
        .child(
            div()
                .id("slip-cmp-scroll")
                .flex_1()
                .overflow_y_scroll()
                .child(rows),
        )
        .into_any_element()
}
