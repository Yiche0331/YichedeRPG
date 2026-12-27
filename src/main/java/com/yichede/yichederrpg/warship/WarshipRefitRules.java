package com.yichede.yichederrpg.warship;

import com.yichede.yichederrpg.compute.HullConnectivity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.ItemStack;
import java.util.*;

/** Side-effect-free plans: a failed refit must not consume inventory or mutate topology. */
public final class WarshipRefitRules {
    private WarshipRefitRules() {}
    public static String removalError(Set<BlockPos> remaining, BlockPos core, int helms,
                                      boolean parked, int thrust, boolean capacityFits) {
        return removalError(remaining, Set.of(), core, helms, parked, thrust, capacityFits, false);
    }

    // Reuse only the graph proof for this exact removal. Capacity, thrust and pilot state are live.
    static String removalError(Set<BlockPos> hull, Set<BlockPos> excluded, BlockPos core, int helms,
                               boolean parked, int thrust, boolean capacityFits, boolean connectedProof) {
        if (core == null || !hull.contains(core) || excluded.contains(core))
            return "message.yichederrpg.warship.break_core_denied";
        if (helms == 0 && !parked) return "message.yichederrpg.warship.break_helm_denied";
        if (!hull.containsAll(excluded) || (!connectedProof && !connectedWithout(hull, excluded, core, HullConnectivity.DEFAULT)))
            return "message.yichederrpg.warship.break_split_denied";
        if (!parked && thrust < Math.ceil((hull.size() - excluded.size()) * WarshipConstants.MIN_THRUST_RATIO))
            return "message.yichederrpg.warship.break_thrust_denied";
        return capacityFits ? null : "message.yichederrpg.warship.break_capacity_denied";
    }
    public static boolean connected(Set<BlockPos> occupied, BlockPos core) {
        return connected(occupied, core, HullConnectivity.DEFAULT);
    }

    public static boolean connected(Set<BlockPos> occupied, BlockPos core, HullConnectivity backend) {
        if (core == null || !occupied.contains(core)) return false;
        return connectedWithout(occupied, Set.of(), core, backend);
    }

    // The index already provides unique coordinates. Do not allocate another full hull HashSet.
    private static boolean connectedWithout(Set<BlockPos> occupied, Set<BlockPos> excluded, BlockPos core,
                                            HullConnectivity backend) {
        int size = occupied.size() - excluded.size();
        if (size == 1) return true;
        int[] xyz = new int[size * 3];
        int next = 1;
        for (BlockPos pos : occupied) {
            if (!excluded.isEmpty() && excluded.contains(pos)) continue;
            put(xyz, pos.equals(core) ? 0 : next++, pos);
        }
        return next == size && backend.allReachSeeds(xyz, 1);
    }

    /** Existing hull must already be verified connected. Visit only new blocks, including multi-place islands. */
    public static boolean additionsConnected(Set<BlockPos> existing, Set<BlockPos> additions) {
        if (additions.isEmpty()) return true;
        if (additions.size() == 1) return anchored(existing, additions.iterator().next());
        // Fill from opposite ends so seeds form a prefix without sorting or copying.
        int[] xyz = new int[additions.size() * 3];
        int seeds = 0, end = additions.size();
        for (BlockPos pos : additions) {
            put(xyz, anchored(existing, pos) ? seeds++ : --end, pos);
        }
        return HullConnectivity.DEFAULT.allReachSeeds(xyz, seeds);
    }

    private static boolean anchored(Set<BlockPos> existing, BlockPos pos) {
        if (existing.contains(pos)) return true;
        for (Direction direction : Direction.values()) {
            if (existing.contains(pos.relative(direction))) return true;
        }
        return false;
    }

    private static void put(int[] xyz, int index, BlockPos pos) {
        int offset = index * 3;
        xyz[offset] = pos.getX();
        xyz[offset + 1] = pos.getY();
        xyz[offset + 2] = pos.getZ();
    }

    public static List<ItemStack> compact(List<ItemStack> source, int slots, int stackLimit) {
        List<ItemStack> result = new ArrayList<>();
        for (ItemStack original : source) {
            if (original.isEmpty()) continue;
            ItemStack remaining = original.copy();
            for (ItemStack target : result) {
                if (!ItemStack.isSameItemSameComponents(target, remaining)) continue;
                int move = Math.min(remaining.getCount(), Math.max(0, Math.min(stackLimit, target.getMaxStackSize()) - target.getCount()));
                target.grow(move); remaining.shrink(move);
                if (remaining.isEmpty()) break;
            }
            while (!remaining.isEmpty()) {
                if (result.size() >= slots) return null;
                int count = Math.min(remaining.getCount(), Math.min(stackLimit, remaining.getMaxStackSize()));
                if (count <= 0) return null;
                result.add(remaining.copyWithCount(count)); remaining.shrink(count);
            }
        }
        return result;
    }
}
