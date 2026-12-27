//! Bounded six-neighbour flood fill. No Minecraft state, external crates or retained inputs.
use std::{cell::RefCell, panic::catch_unwind, slice};

#[cfg(experiments)]
mod collision;
#[cfg(experiments)]
mod ballistics;
#[cfg(experiments)]
mod dungeon;

const MAX_CELLS: usize = 32_768;
const MAX_VOLUME: usize = 1 << 22;
const FALLBACK: i32 = -1;

#[derive(Default)]
struct Scratch {
    pending: Vec<u8>,
    queue: Vec<(u32, u32)>,
}

thread_local! {
    static SCRATCH: RefCell<Scratch> = RefCell::default();
}

/// # Safety
/// xyz is a valid, aligned, read-only array of exactly count triples during this call.
/// Return 0/1 for disconnected/connected or -1 for a request the Java backend must handle.
#[unsafe(no_mangle)]
pub unsafe extern "C" fn yiche_hull_v1(xyz: *const [i32; 3], count: i32, seeds: i32) -> i32 {
    if !(0..=MAX_CELLS as i32).contains(&count) || !(0..=count).contains(&seeds) {
        return FALLBACK;
    }
    if seeds == count { return 1; }
    if seeds == 0 { return 0; }
    if xyz.is_null() || !xyz.is_aligned() { return FALLBACK; }
    // SAFETY: caller owns the array and keeps it live until this synchronous call returns.
    let cells = unsafe { slice::from_raw_parts(xyz, count as usize) };
    catch_unwind(|| connected(cells, seeds as usize)).unwrap_or(FALLBACK)
}

fn connected(cells: &[[i32; 3]], seeds: usize) -> i32 {
    let mut low = cells[0];
    let mut high = low;
    for pos in cells {
        for axis in 0..3 {
            low[axis] = low[axis].min(pos[axis]);
            high[axis] = high[axis].max(pos[axis]);
        }
    }
    let span = |axis: usize| i64::from(high[axis]) - i64::from(low[axis]) + 3;
    let row = span(0);
    let Some(layer) = row.checked_mul(span(2)) else { return FALLBACK };
    let Some(volume) = layer.checked_mul(span(1)) else { return FALLBACK };
    if volume > MAX_VOLUME as i64 { return FALLBACK; }
    let (row, layer, volume) = (row as usize, layer as usize, volume as usize);
    SCRATCH.with_borrow_mut(|scratch| {
        let mut temporary = Vec::new();
        let grid = if volume > 1 << 20 { &mut temporary } else { &mut scratch.pending };
        grid.clear();
        grid.resize(volume, 0);
        let queue = &mut scratch.queue;
        queue.clear();
        let index = |&[x, y, z]: &[i32; 3]| {
            (x - low[0] + 1) as usize
                + (z - low[2] + 1) as usize * row
                + (y - low[1] + 1) as usize * layer
        };
        for pos in cells { grid[index(pos)] = 1; }
        let mut reached = 0;
        for pos in &cells[..seeds] {
            let p = index(pos);
            if grid[p] != 0 { consume(grid, queue, p, &mut reached); }
        }
        // Each contiguous X span is one work item. Only overlapping rows on
        // the four neighbouring Y/Z faces can extend the connected component.
        while let Some((from, to)) = queue.pop() {
            if reached == cells.len() { return 1; }
            let width = (to - from) as usize;
            let start = from as usize;
            for mut p in [start - row, start + row, start - layer, start + layer] {
                let end = p + width;
                while p < end {
                    if grid[p] == 0 { p += 1; }
                    else { p = consume(grid, queue, p, &mut reached); }
                }
            }
        }
        i32::from(reached == cells.len())
    })
}

// One-cell zero border on every side prevents crossing to the next row.
#[inline]
fn consume(grid: &mut [u8], queue: &mut Vec<(u32, u32)>, p: usize, reached: &mut usize) -> usize {
    let mut left = p;
    let mut end = p + 1;
    while grid[left - 1] != 0 { left -= 1; }
    while grid[end] != 0 { end += 1; }
    grid[left..end].fill(0);
    queue.push((left as u32, end as u32));
    *reached += end - left;
    end
}
