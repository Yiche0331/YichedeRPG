//! Convert an X section row to signed lengths: positive solid, negative empty.
//! No world calls or block shape decisions cross this boundary.

/// # Safety
/// out must point to count writable bytes for the duration of this synchronous call.
#[unsafe(no_mangle)]
pub unsafe extern "C" fn yiche_trial_section_runs(mask: u32, count: i32, out: *mut i8) -> i32 {
    if out.is_null() || !(1..=30).contains(&count) { return -1; }
    let mut n: i8 = 0;
    for i in (0..count).rev() {
        n = if mask & (1 << i) == 0 { n.min(0) - 1 } else { n.max(0) + 1 };
        // SAFETY: i < count, operand is a single byte; caller guarantees capacity.
        unsafe { out.add(i as usize).write(n); }
    }
    0
}
