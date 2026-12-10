#![cfg_attr(
    all(target_os = "windows", not(debug_assertions)),
    windows_subsystem = "windows"
)]

mod app;
mod components;
mod motion;
mod state;
mod theme;
mod views;

use std::time::Duration;

use caisse_core::changelog::APP_VERSION;
use gpui::{App, Bounds, TitlebarOptions, WindowBounds, WindowOptions, prelude::*, px, size};
use gpui_platform::application;

use crate::state::CaisseApp;

fn main() {
    application().run(|cx: &mut App| {
        cx.on_window_closed(|cx, _| {
            if cx.windows().is_empty() {
                cx.quit();
            }
        })
        .detach();

        let initial_bounds = Bounds::centered(None, size(px(1120.0), px(760.0)), cx);

        let window_options = WindowOptions {
            window_bounds: Some(WindowBounds::Windowed(initial_bounds)),
            window_min_size: Some(size(px(460.0), px(600.0))),
            titlebar: Some(TitlebarOptions {
                title: Some(format!("Caisse v{APP_VERSION} — Cash Counter & Ledger").into()),
                appears_transparent: false,
                traffic_light_position: None,
            }),
            // Intel HD 4000 / 8 GB DDR3 tuning: crisp 60fps active, low idle GPU burn.
            inactive_frame_interval: Some(Duration::from_millis(66)),
            low_power_frame_interval: Some(Duration::from_millis(33)),
            thermal_frame_interval: Some(Duration::from_millis(33)),
            focus: true,
            show: true,
            is_resizable: true,
            is_minimizable: true,
            is_movable: true,
            app_id: Some("com.cashcounter.caisse".to_string()),
            ..Default::default()
        };

        cx.open_window(window_options, |window, cx| {
            cx.new(|cx| {
                let app = CaisseApp::new(cx);
                app.focus_handle.focus(window, cx);
                app
            })
        })
        .detach_and_log_err(cx);

        cx.activate(true);
    });
}
