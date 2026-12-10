use caisse_core::changelog::APP_VERSION;
use gpui::{Context, FontWeight, KeyDownEvent, MouseButton, Window, div, prelude::*, px};

use crate::components::{render_failsafe_chip, render_modal_scrim};
use crate::state::{ActiveField, ActiveModal, AppTab, CaisseApp};
use crate::theme::CaisseTheme;
use crate::views::{
    calculator::{render_calc_tape_modal, render_calculator_view, render_confirm_clear_calc_modal},
    counter::{render_confirm_clear_counter_modal, render_counter_view, render_share_drawer_modal},
    history::{render_history_view, render_slip_compare_modal, render_slip_detail_modal},
    settings::{
        render_backup_create_modal, render_backup_restore_modal, render_confirm_clear_all_modal,
        render_settings_view, render_whats_new_modal,
    },
};

impl Render for CaisseApp {
    fn render(&mut self, window: &mut Window, cx: &mut Context<Self>) -> impl IntoElement {
        let theme = CaisseTheme::resolve(self.settings.theme_mode, window.appearance());
        let viewport = window.viewport_size();
        let width_px: f32 = viewport.width.into();
        let height_px: f32 = viewport.height.into();
        let is_wide = width_px >= 900.0;

        let active_content = match self.active_tab {
            AppTab::Counter => render_counter_view(self, theme, is_wide, cx),
            AppTab::Calculator => render_calculator_view(self, theme, is_wide, cx),
            AppTab::History => render_history_view(self, theme, is_wide, cx),
            AppTab::Settings => render_settings_view(self, theme, is_wide, cx),
        };

        let mut root = div()
            .id("caisse-root")
            .track_focus(&self.focus_handle)
            .relative()
            .flex()
            .size_full()
            .bg(theme.bg)
            .text_color(theme.ink)
            .font_family("Segoe UI")
            .on_key_down(cx.listener(|app, event: &KeyDownEvent, _, cx| {
                if app.handle_key_down(event, cx) {
                    cx.notify();
                }
            }));

        if is_wide {
            root = root
                .flex_row()
                .child(render_navigation_rail(self, theme, cx))
                .child(
                    div()
                        .flex()
                        .flex_col()
                        .flex_1()
                        .h_full()
                        .overflow_hidden()
                        .px(px(22.0))
                        .py(px(16.0))
                        .child(active_content),
                );
        } else {
            root = root
                .flex_col()
                .child(
                    div()
                        .flex()
                        .flex_col()
                        .flex_1()
                        .w_full()
                        .overflow_hidden()
                        .px(px(16.0))
                        .pt(px(12.0))
                        .pb(px(8.0))
                        .child(active_content),
                )
                .child(render_bottom_nav(self, theme, cx));
        }

        let modal_spec = match &self.active_modal {
            ActiveModal::None => None,
            ActiveModal::ShareDrawer => {
                Some((true, render_share_drawer_modal(self, theme, height_px, cx)))
            }
            ActiveModal::ConfirmClearCounter => {
                Some((false, render_confirm_clear_counter_modal(theme, cx)))
            }
            ActiveModal::CalcTape => Some((false, render_calc_tape_modal(self, theme, cx))),
            ActiveModal::ConfirmClearCalcTape => {
                Some((false, render_confirm_clear_calc_modal(theme, cx)))
            }
            ActiveModal::SlipDetail(id) => {
                Some((false, render_slip_detail_modal(self, *id, theme, cx)))
            }
            ActiveModal::SlipCompare {
                slip_a_id,
                slip_b_id,
            } => Some((
                false,
                render_slip_compare_modal(self, *slip_a_id, *slip_b_id, theme, cx),
            )),
            ActiveModal::WhatsNew { expanded } => Some((
                true,
                render_whats_new_modal(*expanded, theme, height_px, cx),
            )),
            ActiveModal::BackupCreate => Some((false, render_backup_create_modal(self, theme, cx))),
            ActiveModal::BackupRestore => {
                Some((false, render_backup_restore_modal(self, theme, cx)))
            }
            ActiveModal::ConfirmClearAllData => {
                Some((false, render_confirm_clear_all_modal(theme, cx)))
            }
        };

        if let Some((align_bottom, content)) = modal_spec {
            root = root.child(render_modal_scrim(theme, cx, align_bottom, content));
        }

        if let Some(notice) = &self.failsafe_notice {
            root = root.child(render_failsafe_chip(notice, theme, cx));
        }

        root
    }
}

fn render_navigation_rail(
    app: &CaisseApp,
    theme: CaisseTheme,
    cx: &mut Context<CaisseApp>,
) -> impl IntoElement {
    let mut rail = div()
        .flex()
        .flex_col()
        .justify_between()
        .w(px(188.0))
        .h_full()
        .bg(theme.nav_bg)
        .border_r_1()
        .border_color(theme.nav_divider)
        .px(px(12.0))
        .py(px(16.0));

    let mut top = div().flex().flex_col().gap(px(8.0));

    top = top.child(
        div()
            .flex()
            .flex_row()
            .items_center()
            .gap_2()
            .px(px(8.0))
            .pb(px(14.0))
            .child(
                div()
                    .flex()
                    .items_center()
                    .justify_center()
                    .size(px(34.0))
                    .rounded(px(10.0))
                    .bg(theme.lime_hero)
                    .border_1()
                    .border_color(theme.lime_border)
                    .text_color(theme.lime_content)
                    .text_lg()
                    .font_weight(FontWeight::EXTRA_BOLD)
                    .child("₹"),
            )
            .child(
                div()
                    .flex()
                    .flex_col()
                    .child(
                        div()
                            .text_base()
                            .font_weight(FontWeight::EXTRA_BOLD)
                            .text_color(theme.ink)
                            .child("Caisse"),
                    )
                    .child(
                        div()
                            .text_xs()
                            .text_color(theme.ink_muted)
                            .child(format!("v{APP_VERSION} Desktop")),
                    ),
            ),
    );

    for (idx, tab) in AppTab::ALL.iter().copied().enumerate() {
        let active = app.active_tab == tab;
        top = top.child(
            div()
                .id(format!("rail-tab-{idx}"))
                .flex()
                .flex_row()
                .items_center()
                .justify_between()
                .w_full()
                .h(px(44.0))
                .px(px(12.0))
                .rounded(px(12.0))
                .bg(if active {
                    theme.nav_active_bg
                } else {
                    theme.nav_bg
                })
                .border_1()
                .border_color(if active {
                    theme.lime_border
                } else {
                    theme.nav_bg
                })
                .text_color(if active {
                    theme.nav_active_fg
                } else {
                    theme.nav_inactive_fg
                })
                .cursor_pointer()
                .hover(|s| s.opacity(0.88))
                .on_mouse_down(
                    MouseButton::Left,
                    cx.listener(move |app, _, _, cx| {
                        app.active_tab = tab;
                        app.active_field = ActiveField::None;
                        cx.notify();
                    }),
                )
                .child(
                    div()
                        .flex()
                        .flex_row()
                        .items_center()
                        .gap_2()
                        .child(
                            div()
                                .text_base()
                                .font_weight(FontWeight::BOLD)
                                .child(tab.icon_glyph()),
                        )
                        .child(
                            div()
                                .text_sm()
                                .font_weight(if active {
                                    FontWeight::BOLD
                                } else {
                                    FontWeight::MEDIUM
                                })
                                .child(tab.label()),
                        ),
                )
                .child(div().text_xs().opacity(0.60).child(format!("^{}", idx + 1))),
        );
    }

    rail = rail.child(top).child(
        div()
            .flex()
            .flex_col()
            .gap(px(4.0))
            .p(px(10.0))
            .rounded(px(12.0))
            .bg(theme.surface_dim)
            .border_1()
            .border_color(theme.border)
            .child(
                div()
                    .text_xs()
                    .font_weight(FontWeight::BOLD)
                    .text_color(theme.ink)
                    .child("Ctrl+1..4 Tabs"),
            )
            .child(
                div()
                    .text_xs()
                    .text_color(theme.ink_muted)
                    .child("Ctrl+S Save  •  Ctrl+Z Undo"),
            ),
    );

    rail
}

fn render_bottom_nav(
    app: &CaisseApp,
    theme: CaisseTheme,
    cx: &mut Context<CaisseApp>,
) -> impl IntoElement {
    let mut bar = div()
        .flex()
        .flex_row()
        .items_center()
        .justify_around()
        .w_full()
        .h(px(58.0))
        .px(px(12.0))
        .bg(theme.nav_bg)
        .border_t_1()
        .border_color(theme.nav_divider);

    for (idx, tab) in AppTab::ALL.iter().copied().enumerate() {
        let active = app.active_tab == tab;
        bar = bar.child(
            div()
                .id(format!("bottom-tab-{idx}"))
                .flex()
                .flex_row()
                .items_center()
                .justify_center()
                .gap(px(6.0))
                .h(px(40.0))
                .px(px(14.0))
                .rounded(px(12.0))
                .bg(if active {
                    theme.nav_active_bg
                } else {
                    theme.nav_bg
                })
                .border_1()
                .border_color(if active {
                    theme.lime_border
                } else {
                    theme.nav_bg
                })
                .text_color(if active {
                    theme.nav_active_fg
                } else {
                    theme.nav_inactive_fg
                })
                .cursor_pointer()
                .on_mouse_down(
                    MouseButton::Left,
                    cx.listener(move |app, _, _, cx| {
                        app.active_tab = tab;
                        app.active_field = ActiveField::None;
                        cx.notify();
                    }),
                )
                .child(
                    div()
                        .text_sm()
                        .font_weight(FontWeight::BOLD)
                        .child(tab.icon_glyph()),
                )
                .child(
                    div()
                        .text_xs()
                        .font_weight(if active {
                            FontWeight::BOLD
                        } else {
                            FontWeight::MEDIUM
                        })
                        .child(tab.label()),
                ),
        );
    }

    bar
}
