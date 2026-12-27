package com.yichede.yichederrpg.warship;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Queue;
import java.util.Set;

public final class WarshipScanner {
    private WarshipScanner() {
    }

    public static WarshipScanResult scan(ServerLevel level, BlockPos corePos) {
        DockBounds bounds = WarshipDockSavedData.get(level).findEnclosingDock(level, corePos).orElse(null);
        if (bounds == null) {
            return WarshipScanResult.failure(WarshipScanResult.Status.NO_DOCK,
                    "message.yichederrpg.warship.no_dock", null);
        }

        Queue<BlockPos> open = new ArrayDeque<>();
        Set<BlockPos> visited = new HashSet<>();
        List<CapturedShipBlock> captured = new ArrayList<>();
        List<WarshipScanResult.Issue> issues = new ArrayList<>();
        open.add(corePos.immutable());

        int coreCount = 0;
        int helmCount = 0;
        int engineCount = 0;
        int fuelTicks = 0;
        int thrust = 0;
        WarshipCoreBlockEntity coreEntity = null;
        List<BlockPos> fuelTanks = new ArrayList<>();
        int fuelRackCount = 0;
        int railgunCount = 0;
        Set<BlockPos> expectedWeaponParts = new HashSet<>();
        Set<BlockPos> actualWeaponParts = new HashSet<>();
        Set<BlockPos> expectedShieldParts = new HashSet<>();
        Set<BlockPos> actualShieldParts = new HashSet<>();
        long fingerprint = 0xcbf29ce484222325L;

        while (!open.isEmpty()) {
            BlockPos pos = open.remove();
            if (!visited.add(pos)) {
                continue;
            }
            if (!bounds.containsHull(pos)) {
                return boundaryFailure(bounds, pos);
            }

            BlockState state = level.getBlockState(pos);
            if (!isShipCandidate(state)) {
                continue;
            }
            if (isForbidden(state)) {
                return WarshipScanResult.failure(WarshipScanResult.Status.FORBIDDEN_BLOCK,
                        "message.yichederrpg.warship.forbidden_block", bounds);
            }
            if (captured.size() >= WarshipConstants.MAX_BLOCKS) {
                return WarshipScanResult.failure(WarshipScanResult.Status.TOO_LARGE,
                        "message.yichederrpg.warship.too_large", bounds);
            }

            CompoundTag blockEntityTag = null;
            BlockEntity blockEntity = level.getBlockEntity(pos);
            if (blockEntity != null) {
                blockEntityTag = blockEntity.saveWithFullMetadata(level.registryAccess());
            }
            BlockPos local = pos.subtract(corePos);
            captured.add(new CapturedShipBlock(pos.immutable(), local, state, blockEntityTag));

            if (state.is(WarshipContent.CORE.get())) {
                coreCount++;
                if (blockEntity instanceof WarshipCoreBlockEntity core) {
                    coreEntity = core;
                }
            }
            if (state.is(WarshipContent.HELM.get())) {
                helmCount++;
            }
            if (state.is(WarshipContent.FUEL_TANK.get())) {
                fuelTanks.add(pos.immutable());
            }
            if (state.is(WarshipContent.FUEL_RACK.get())) {
                fuelRackCount++;
            }
            if (state.is(WarshipContent.WEAPON_PART.get())) {
                actualWeaponParts.add(pos.immutable());
            }
            if (state.is(WarshipContent.SHIELD_GENERATOR_PART.get())) {
                actualShieldParts.add(pos.immutable());
            }
            if (state.getBlock() instanceof WarshipWeaponBlock weapon) {
                Direction facing = state.getValue(WarshipWeaponBlock.FACING);
                if (!WarshipWeaponStructure.complete(level, pos, weapon.type(), facing)) {
                    issues.add(new WarshipScanResult.Issue(WarshipScanResult.Status.INVALID_WEAPON_STRUCTURE,
                            WarshipScanResult.Layer.EQUIPMENT, pos.immutable()));
                }
                for (BlockPos offset : WarshipWeaponStructure.offsets(weapon.type(), facing)) {
                    if (!offset.equals(BlockPos.ZERO)) {
                        expectedWeaponParts.add(pos.offset(offset).immutable());
                    }
                }
                if (weapon.type() == WarshipWeaponType.RAILGUN) {
                    railgunCount++;
                }
            }
            if (state.is(WarshipContent.SHIELD_GENERATOR.get())) {
                if (!WarshipShieldStructure.complete(level, pos)) {
                    issues.add(new WarshipScanResult.Issue(WarshipScanResult.Status.INVALID_SHIELD_STRUCTURE,
                            WarshipScanResult.Layer.EQUIPMENT, pos.immutable()));
                }
                for (BlockPos offset : WarshipShieldStructure.offsets()) {
                    if (!offset.equals(BlockPos.ZERO)) {
                        expectedShieldParts.add(pos.offset(offset).immutable());
                    }
                }
            }
            if (state.getBlock() instanceof WarshipEngineBlock engine
                    && outletIsClear(level, pos, state, engine)) {
                engineCount++;
                thrust += engine.tier().thrust();
                if (blockEntity instanceof WarshipEngineBlockEntity engineBlockEntity) {
                    fuelTicks += engineBlockEntity.storedFuelTicks();
                }
            }

            for (Direction direction : Direction.values()) {
                BlockPos neighbor = pos.relative(direction);
                if (bounds.containsHull(neighbor)) {
                    if (isShipCandidate(level.getBlockState(neighbor))) {
                        open.add(neighbor.immutable());
                    }
                } else if (isForbiddenAttachment(level, neighbor)) {
                    return boundaryFailure(bounds, neighbor);
                }
            }
        }

        if (fuelTanks.size() > WarshipCoreBlockEntity.MAX_TANKS
                || fuelRackCount > WarshipCoreBlockEntity.MAX_RACKS) {
            issues.add(new WarshipScanResult.Issue(WarshipScanResult.Status.TOO_MANY_FUEL_MODULES,
                    WarshipScanResult.Layer.EQUIPMENT, corePos));
        }
        if (!actualWeaponParts.equals(expectedWeaponParts)) {
            issues.add(new WarshipScanResult.Issue(WarshipScanResult.Status.INVALID_WEAPON_STRUCTURE,
                    WarshipScanResult.Layer.EQUIPMENT, corePos));
        }
        if (!actualShieldParts.equals(expectedShieldParts)) {
            issues.add(new WarshipScanResult.Issue(WarshipScanResult.Status.INVALID_SHIELD_STRUCTURE,
                    WarshipScanResult.Layer.EQUIPMENT, corePos));
        }
        if (railgunCount > 1) {
            issues.add(new WarshipScanResult.Issue(WarshipScanResult.Status.MULTIPLE_RAILGUNS,
                    WarshipScanResult.Layer.EQUIPMENT, corePos));
        }
        if (coreEntity != null) {
            coreEntity.configureModules(fuelTanks, fuelRackCount);
            fuelTicks = (int) Math.min(Integer.MAX_VALUE,
                    (long) fuelTicks + coreEntity.usableEnergyUnits());
        }
        if (coreCount == 0) {
            return WarshipScanResult.failure(WarshipScanResult.Status.MISSING_CORE,
                    "message.yichederrpg.warship.missing_core", bounds);
        }
        if (coreCount > 1) {
            return WarshipScanResult.failure(WarshipScanResult.Status.MULTIPLE_CORES,
                    "message.yichederrpg.warship.multiple_cores", bounds);
        }
        if (helmCount == 0) {
            issues.add(new WarshipScanResult.Issue(WarshipScanResult.Status.MISSING_HELM,
                    WarshipScanResult.Layer.NAVIGATION, corePos));
        }
        if (engineCount == 0) {
            issues.add(new WarshipScanResult.Issue(WarshipScanResult.Status.MISSING_ENGINE,
                    WarshipScanResult.Layer.NAVIGATION, corePos));
        }
        if (fuelTicks <= 0) {
            issues.add(new WarshipScanResult.Issue(WarshipScanResult.Status.MISSING_FUEL,
                    WarshipScanResult.Layer.NAVIGATION, corePos));
        }

        int mass = captured.size();
        Direction bow = captured.stream().filter(b -> b.state().is(WarshipContent.HELM.get()))
                .map(b -> b.state().getValue(WarshipHelmBlock.FACING).getOpposite()).findFirst().orElse(Direction.SOUTH);
        for (CapturedShipBlock block : captured) if (block.state().is(WarshipContent.RAILGUN.get())
                && block.state().getValue(WarshipWeaponBlock.FACING) != bow)
            issues.add(new WarshipScanResult.Issue(WarshipScanResult.Status.RAILGUN_WRONG_DIRECTION,
                    WarshipScanResult.Layer.EQUIPMENT, block.worldPos()));
        if (thrust < Math.ceil(mass * WarshipConstants.MIN_THRUST_RATIO)) {
            issues.add(new WarshipScanResult.Issue(WarshipScanResult.Status.INSUFFICIENT_THRUST,
                    WarshipScanResult.Layer.NAVIGATION, corePos));
        }
        // Module linking can change core/tank NBT. Capture AFTER linking so preview, confirm,
        // and transactional source comparison all describe the exact same state.
        fingerprint = 0xcbf29ce484222325L;
        for (int i = 0; i < captured.size(); i++) {
            CapturedShipBlock block = captured.get(i);
            CompoundTag tag = block.blockEntityTag();
            if (block.state().is(WarshipContent.CORE.get()) || block.state().is(WarshipContent.FUEL_TANK.get())) {
                BlockEntity entity = level.getBlockEntity(block.worldPos());
                tag = entity == null ? null : entity.saveWithFullMetadata(level.registryAccess());
            }
            captured.set(i, new CapturedShipBlock(block.worldPos(), block.localPos(), block.state(), tag));
            fingerprint = (fingerprint ^ block.worldPos().asLong()) * 0x100000001b3L;
            fingerprint = (fingerprint ^ Block.getId(block.state())) * 0x100000001b3L;
            if (tag != null) {
                CompoundTag stable = tag.copy();
                stable.remove("PreviewOwner"); stable.remove("PreviewFingerprint"); stable.remove("PreviewExpiresAt");
                fingerprint = (fingerprint ^ stable.hashCode()) * 0x100000001b3L;
            }
        }
        WarshipScanResult result = new WarshipScanResult(WarshipScanResult.Status.VALID,
                "message.yichederrpg.warship.preview_ready", bounds, corePos,
                List.copyOf(captured), mass, thrust, coreCount, helmCount, engineCount, fuelTicks, fingerprint, null,
                issues.stream().distinct().limit(128).toList());
        if (coreEntity != null) coreEntity.updateScanStatus(result);
        return result;
    }

    static boolean isShipCandidate(BlockState state) {
        return !state.isAir()
                && !state.is(WarshipContent.DOCK_MARKER.get())
                && !state.is(WarshipContent.DOCK_SUPPORT.get())
                && state.getFluidState().isEmpty();
    }

    // Keep the safe scan boundary unchanged; distinguish a side/top overrun from ground contact.
    static WarshipScanResult boundaryFailure(DockBounds bounds, BlockPos pos) {
        if (!bounds.containsHorizontal(pos)) {
            return WarshipScanResult.failureAt(WarshipScanResult.Status.OUT_OF_BOUNDS,
                    "message.yichederrpg.warship.horizontal_boundary", bounds, pos);
        }
        if (pos.getY() > bounds.baseY() + WarshipConstants.MAX_VERTICAL_SPAN) {
            return WarshipScanResult.failureAt(WarshipScanResult.Status.OUT_OF_BOUNDS,
                    "message.yichederrpg.warship.height_boundary", bounds, pos);
        }
        return WarshipScanResult.failureAt(WarshipScanResult.Status.TERRAIN_ATTACHED,
                "message.yichederrpg.warship.terrain_attached", bounds, pos);
    }

    private static boolean isForbidden(BlockState state) {
        return state.is(Blocks.BEDROCK)
                || state.is(Blocks.BARRIER)
                || state.is(Blocks.END_PORTAL)
                || state.is(Blocks.END_PORTAL_FRAME)
                || state.is(Blocks.NETHER_PORTAL)
                || state.is(Blocks.COMMAND_BLOCK)
                || state.is(Blocks.CHAIN_COMMAND_BLOCK)
                || state.is(Blocks.REPEATING_COMMAND_BLOCK)
                || state.is(Blocks.STRUCTURE_BLOCK)
                || state.is(Blocks.STRUCTURE_VOID)
                || state.is(Blocks.JIGSAW)
                || state.is(Blocks.MOVING_PISTON);
    }

    private static boolean isForbiddenAttachment(ServerLevel level, BlockPos pos) {
        return isShipCandidate(level.getBlockState(pos));
    }

    static boolean outletIsClear(ServerLevel level, BlockPos pos, BlockState state,
                                         WarshipEngineBlock engine) {
        Direction outlet = engine.outletDirection(state);
        for (int distance = 1; distance <= 3; distance++) {
            BlockState obstruction = level.getBlockState(pos.relative(outlet, distance));
            if (!obstruction.isAir() && !obstruction.is(WarshipContent.DOCK_MARKER.get())
                    && !obstruction.is(WarshipContent.DOCK_SUPPORT.get())) {
                return false;
            }
        }
        return true;
    }
}
