//! Experimental YichedeRPG tick and hit-box math only. No world or entity access.

#[inline]
fn game_drop(time: f64, ticks: f64, gravity: f64) -> f64 {
    gravity * (ticks * (ticks - 1.0) * 0.5 + ticks * (time - ticks))
}

/// Match FirearmBallistics.flightTime, including the eight substeps and 40 refinements.
#[unsafe(no_mangle)]
pub extern "C" fn yiche_trial_flight_v1(horizontal_sq: f64, vertical: f64, speed: f64, gravity: f64, life: i32) -> f64 {
    if speed <= 0.0 || !(1..=1024).contains(&life) { return -1.0; }
    let reachable = |time: f64, ticks: f64| {
        let y = vertical + game_drop(time, ticks, gravity);
        horizontal_sq + y * y <= speed * speed * time * time
    };
    let mut low = 0.0;
    for step in 1..=life * 8 {
        let mut high = f64::from(step) / 8.0;
        // high is exactly step/8. Avoid a floating-point floor call on baseline targets.
        if reachable(high, f64::from(step / 8)) {
            // Every midpoint lies strictly inside this eighth-tick interval: at life <= 1024
            // the finest grid (2^-43 after 40 refinements) still fits 53 significant bits.
            // When high is an integer the midpoints therefore use the PREVIOUS tick.
            let ticks = f64::from((step - 1) / 8);
            for _ in 0..40 {
                let mid = (low + high) * 0.5;
                if reachable(mid, ticks) { high = mid; } else { low = mid; }
            }
            return high;
        }
        low = high;
    }
    -1.0
}

// Match the mod's expanded, half-open game hit boxes and 26.4.1 segment boundaries.
#[inline]
fn contact(bounds: &[f64; 6], start: [f64; 3], delta: [f64; 3]) -> Option<[f64; 3]> {
    const EPS: f64 = 1e-7;
    let low = [bounds[0] - 0.28, bounds[1] - 0.28, bounds[2] - 0.28];
    let high = [bounds[3] + 0.28, bounds[4] + 0.28, bounds[5] + 0.28];
    if (0..3).all(|k| start[k] >= low[k] && start[k] < high[k]) { return Some(start); }
    let mut first = 1.0;
    for axis in 0..3 {
        if delta[axis].abs() <= EPS { continue; }
        let face = if delta[axis] > 0.0 { low[axis] } else { high[axis] };
        let t = (face - start[axis]) / delta[axis];
        if t <= 0.0 || t >= first { continue; }
        let inside = |k: usize| {
            let p = start[k] + t * delta[k];
            low[k] - EPS < p && p < high[k] + EPS
        };
        if inside((axis + 1) % 3) && inside((axis + 2) % 3) { first = t; }
    }
    (first < 1.0).then(|| std::array::from_fn(|k| start[k] + first * delta[k]))
}

/// # Safety
/// Caller holds aligned, nonoverlapping buffers for count uninflated boxes and a three-double
/// result until return. Returns the first closest candidate, -1 for a miss or -2 on invalid ABI.
#[unsafe(no_mangle)]
pub unsafe extern "C" fn yiche_trial_sweep_v1(
    boxes: *const [f64; 6], count: i32, x: f64, y: f64, z: f64,
    end_x: f64, end_y: f64, end_z: f64, mut limit: f64, out: *mut [f64; 3],
) -> i32 {
    if !(0..=1024).contains(&count) || boxes.is_null() || !boxes.is_aligned()
        || out.is_null() || !out.is_aligned() { return -2; }
    let start = [x, y, z];
    let delta = [end_x - x, end_y - y, end_z - z];
    let mut best = -1;
    // SAFETY: the Java trial owns fixed-size native buffers and validates count before packing.
    let candidates = unsafe { std::slice::from_raw_parts(boxes, count as usize) };
    for (index, candidate) in candidates.iter().enumerate() {
        let Some(point) = contact(candidate, start, delta) else { continue; };
        let [dx, dy, dz] = [point[0] - x, point[1] - y, point[2] - z];
        let distance = dx * dx + dy * dy + dz * dz;
        if distance < limit {
            limit = distance;
            best = index as i32;
            // SAFETY: out is writable for a three-double point and distinct from boxes.
            unsafe { out.write(point); }
        }
    }
    best
}
