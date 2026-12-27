package com.yichede.yichederrpg.warship;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ChunkPos;
import java.nio.file.*;
import java.util.*;
import static com.yichede.yichederrpg.warship.MaintenanceRegressionTest.require;

/** Production planners and native item/NBT codecs. No live world/client is created. */
final class WarshipRefitRegressionTest {
    static void run() throws Exception {
        BlockPos core = BlockPos.ZERO;
        var hullRandom = new Random(195);
        Set<BlockPos> occupied = new HashSet<>(Set.of(core, core.above(2)));
        var bottom = new WarshipBottomIndex();
        bottom.rebuild(occupied);
        require(bottom.exposed().size() == 2, "both decks over a gap");
        for (int step = 0; step < 750; step++) {
            BlockPos p = new BlockPos(hullRandom.nextInt(7)-3, hullRandom.nextInt(5)-2, hullRandom.nextInt(7)-3);
            if (p.equals(core)) continue;
            boolean add = !occupied.contains(p);
            bottom.changed(occupied, p, add);
            if (add) occupied.add(p); else occupied.remove(p);
            Set<BlockPos> reference = new HashSet<>(occupied);
            reference.removeIf(q -> occupied.contains(q.below()));
            require(reference.equals(bottom.exposed()), "indexed descent candidate mismatch");
            Set<BlockPos> cut = new HashSet<>(occupied.stream().skip(1).limit(step % 5 + 1).toList());
            var reduced = new HashSet<>(occupied);
            reduced.removeAll(cut);
            String slow = WarshipRefitRules.removalError(reduced, core, 1, false, 500, true);
            String fast = WarshipRefitRules.removalError(occupied, cut, core, 1, false, 500, true, false);
            require(Objects.equals(slow, fast), "exclusion proof matches full rebuild");
        }
        require(WarshipRefitRules.removalError(Set.of(core), Set.of(), core, 1, true, 0, false, true)
                .endsWith("capacity_denied"), "proof never bypasses fuel recheck");
        for (Direction direction : Direction.values()) {
            int limit = direction.getAxis().isVertical() ? 80 : 192;
            var bounds = WarshipHullBounds.of(List.of(core, core.relative(direction, limit - 1)));
            require(bounds.fits(), "refit exact span accepted " + direction);
            require(!bounds.include(core.relative(direction, limit)).fits(), "refit span rejected " + direction);
            require(bounds.contains(core.getX(), core.getY(), core.getZ(), 0), "core retained in bounds");
        }
        var bilateral = WarshipHullBounds.of(List.of(new BlockPos(-96, -39, -96), new BlockPos(95, 40, 95)));
        require(bilateral.fits(), "simultaneous negative/positive growth fits exact maximum");
        require(!bilateral.include(new BlockPos(96, 0, 0)).fits(), "combined footprint checked, not each addition independently");
        Set<BlockPos> hull = new HashSet<>();
        for (int x = -16; x < 16; x++) for (int y = -16; y < 16; y++) for (int z = -16; z < 16; z++) hull.add(new BlockPos(x,y,z));
        require(hull.size() == 32768 && WarshipRefitRules.connected(hull, core), "32768-block six-face hull");
        Set<BlockPos> line = new HashSet<>(List.of(core, core.east(), core.east(2)));
        require(WarshipRefitRules.removalError(line, core, 1, false, 4, true) == null, "flying exact sufficient thrust");
        require(WarshipRefitRules.removalError(line, core, 1, false, 3, true).endsWith("thrust_denied"), "fractional thrust rounded upward");
        require(WarshipRefitRules.removalError(line, core, 0, false, 100, true).endsWith("helm_denied"), "last helm protected underway");
        require(WarshipRefitRules.removalError(line, core, 0, true, 0, true) == null, "parked helm/engine replacement allowed");
        require(WarshipRefitRules.removalError(line, core, 1, true, 0, false).endsWith("capacity_denied"), "capacity protected even parked");
        line.remove(core.east());
        require(WarshipRefitRules.removalError(line, core, 1, true, 100, true).endsWith("split_denied"), "bridge removal rejected parked");
        line.remove(core);
        require(WarshipRefitRules.removalError(line, core, 1, true, 100, true).endsWith("core_denied"), "core never removable");
        require(!WarshipRefitRules.connected(Set.of(core, new BlockPos(1,1,0)), core), "diagonal contact not connected");
        for (WarshipWeaponType type : WarshipWeaponType.values()) for (Direction facing : List.of(Direction.NORTH, Direction.EAST, Direction.SOUTH, Direction.WEST)) {
            Set<BlockPos> withEquipment = new HashSet<>(WarshipWeaponStructure.offsets(type, facing));
            BlockPos hullCore = new BlockPos(0,-1,0); withEquipment.add(hullCore);
            require(WarshipRefitRules.connected(withEquipment, hullCore), "equipment whole footprint connected " + type + facing);
            withEquipment.removeAll(WarshipWeaponStructure.offsets(type, facing));
            require(WarshipRefitRules.connected(withEquipment, hullCore), "whole device removal retains hull " + type + facing);
        }
        var source = new ArrayList<ItemStack>();
        for (int i = 0; i < 45; i++) source.add(new ItemStack(Items.STICK, 2));
        var compact = WarshipRefitRules.compact(source, 9, 64);
        require(compact != null && compact.size() == 2 && compact.stream().mapToInt(ItemStack::getCount).sum() == 90,
                "removed rack contents repacked into base slots");
        require(source.stream().allMatch(stack -> stack.getCount() == 2), "planning never mutates source inventory");
        require(WarshipRefitRules.compact(source, 1, 64) == null, "overflow cancels without dropping fuel");
        var mixed = List.of(new ItemStack(Items.STICK, 64), new ItemStack(Items.DIAMOND, 1));
        require(WarshipRefitRules.compact(mixed, 1, 64) == null, "different fuels cannot merge");
        require(WarshipRefitRules.compact(List.of(), 0, 64).isEmpty(), "empty fuel safely fits");
        Random random = new Random(185);
        for (int iteration = 0; iteration < 1000; iteration++) {
            List<ItemStack> stacks = new ArrayList<>();
            int total = 0;
            for (int i = 0; i < 45; i++) { int count = random.nextInt(65); total += count; stacks.add(new ItemStack(Items.STICK, count)); }
            int slots = random.nextInt(46);
            var plan = WarshipRefitRules.compact(stacks, slots, 64);
            require((plan != null) == (total <= slots * 64), "random fuel capacity boundary");
            if (plan != null) require(plan.stream().mapToInt(ItemStack::getCount).sum() == total, "fuel conservation");
        }
        WarshipShadowTickets tickets = new WarshipShadowTickets();
        UUID ship = UUID.randomUUID(), other = UUID.randomUUID();
        BlockPos anchor = new BlockPos(256,64,256);
        long negative = ChunkPos.pack(15,15), positive = ChunkPos.pack(16,16);
        tickets.claim(ship, anchor, Set.of(positive));
        tickets.claim(ship, anchor, Set.of(negative, positive));
        require(ship.equals(tickets.ownerAt(new BlockPos(255,0,255))), "negative expansion resolves outside original shadow cell");
        boolean denied = false;
        try { tickets.claim(other, BlockPos.ZERO, Set.of(negative)); } catch (IllegalStateException expected) { denied = true; }
        require(denied && ship.equals(tickets.ownerAt(new BlockPos(255,0,255))), "foreign lease never overwritten");
        var loaded = WarshipShadowTickets.load(tickets.save(new CompoundTag(), null), null);
        require(ship.equals(loaded.ownerAt(new BlockPos(255,0,255))), "expanded ownership persists across save/reload codec");
        String entity = Files.readString(Path.of("src/main/java/com/yichede/yichederrpg/warship/SpiritWarshipEntity.java"));
        require(!entity.contains("原船塢長寬內") && !entity.contains("warship.break_weapon_denied") && !entity.contains("warship.break_shield_denied"), "obsolete hard prohibitions removed");
        require(entity.contains("validateRemoval(removal)") && entity.contains("journal.rollback") && entity.contains("BlockEntity.loadStatic"), "whole equipment plan and rollback integration");
        require(entity.contains("drops.add(inventory.getItem(slot).copy())") && entity.contains("relinkWeaponMounts(); // Eject"), "ammo conservation and operator invalidation integration");
        require(entity.contains("hullBounds().minY()") && entity.contains("protected AABB makeBoundingBox(Vec3 origin)"), "negative growth collision/deck integration");
        System.out.println("PASS: warship refit bounds, all equipment/facings, 32768-block connectivity, navigation guards, native fuel conservation and expanded lease NBT (offline only).");
    }
}
