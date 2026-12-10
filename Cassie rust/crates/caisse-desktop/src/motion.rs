use gpui::{Pixels, SpringAnimation, SpringConfig, px};

/// Critically-damped GPUI spring tuned for smooth 60fps feedback on Intel HD 4000
/// with fast settling (0 idle GPU frames once settled).
pub fn sliding_pill_spring(target_x: Pixels) -> SpringAnimation<Pixels> {
    SpringAnimation::new(SpringConfig::new(280.0, 30.0, 1.0))
        .to(target_x)
        .with_epsilon(0.35)
}

/// Smooth draggable sheet height spring (What's New 3/4 <-> 4/4).
pub fn sheet_height_spring(target_height: Pixels) -> SpringAnimation<Pixels> {
    SpringAnimation::new(SpringConfig::new(240.0, 28.0, 1.0))
        .to(target_height)
        .with_epsilon(0.5)
}

pub fn segment_offset(index: usize, segment_width: f32) -> Pixels {
    px((index as f32) * segment_width)
}
