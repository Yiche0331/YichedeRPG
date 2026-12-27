//! Test-only kernels. Neither entry point allocates, blocks, calls back or retains Java pointers.
use std::slice;

const MAX_SLICE: i32 = 700;

/// # Safety
/// For the duration of this call x/y/z point to readable arrays of length 'length'.
/// out points to at least 'count' writable XYZ triples and does not overlap the inputs.
#[unsafe(no_mangle)]
pub unsafe extern "C" fn yiche_trial_dungeon_translate(
    x: *const i8,
    y: *const i8,
    z: *const i16,
    length: i32,
    start: i32,
    count: i32,
    ox: i32,
    oy: i32,
    oz: i32,
    out: *mut [i32; 3],
) -> i32 {
    if !(0..=MAX_SLICE).contains(&count) || !(0..=length).contains(&start) || count > length - start {
        return -1;
    }
    if count == 0 {
        return 0;
    }
    if x.is_null() || y.is_null() || z.is_null() || out.is_null() || !z.is_aligned() || !out.is_aligned() {
        return -1;
    }
    let (start, n) = (start as usize, count as usize);
    // SAFETY: the caller guarantees matching buffer sizes and distinct output; bounds checked above.
    let (xs, ys, zs, dest) = unsafe {
        (
            slice::from_raw_parts(x.add(start), n),
            slice::from_raw_parts(y.add(start), n),
            slice::from_raw_parts(z.add(start), n),
            slice::from_raw_parts_mut(out, n),
        )
    };
    for i in 0..n {
        dest[i] = [
            ox.wrapping_add(i32::from(xs[i])),
            oy.wrapping_add(i32::from(ys[i])),
            oz.wrapping_add(i32::from(zs[i])),
        ];
    }
    count
}

/// One DungeonTerrainLayout.at request per call. The error sentinel cannot be a valid X:Z pair.
#[unsafe(no_mangle)]
pub extern "C" fn yiche_trial_dungeon_spiral(index: i64, spacing: i32) -> i64 {
    if !(0..=1_000_000_000).contains(&index) || !(4096..=8192).contains(&spacing) {
        return i64::MIN;
    }
    if index == 0 {
        return 0;
    }
    let ring = ((((index + 1) as f64).sqrt() - 1.0) * 0.5).ceil() as i64;
    let edge = 2 * ring;
    let offset = (edge + 1) * (edge + 1) - 1 - index;
    let (x, z) = if offset < edge {
        (ring - offset, -ring)
    } else if offset < 2 * edge {
        (-ring, -ring + offset - edge)
    } else if offset < 3 * edge {
        (-ring + offset - 2 * edge, ring)
    } else {
        (ring, ring - (offset - 3 * edge))
    };
    let spacing = i64::from(spacing);
    ((x * spacing) << 32) | ((z * spacing) & 0xffff_ffff)
}
