package com.yichede.yichederrpg.warship;

import java.util.LinkedHashSet;
import java.util.Set;
import net.minecraft.core.BlockPos;

/** A column may have multiple undersides, e.g. decks separated by a cabin. */
final class WarshipBottomIndex {
    private final Set<BlockPos> exposed = new LinkedHashSet<>();

    void rebuild(Set<BlockPos> hull) {
        exposed.clear();
        for (BlockPos p : hull) if (!hull.contains(p.below())) exposed.add(p);
    }

    void changed(Set<BlockPos> hull, BlockPos pos, boolean added) {
        BlockPos above = pos.above();
        if (added) {
            if (!hull.contains(pos.below())) exposed.add(pos.immutable());
            exposed.remove(above);
        } else {
            exposed.remove(pos);
            if (hull.contains(above)) exposed.add(above);
        }
    }

    Set<BlockPos> exposed() { return exposed; }
}
