package com.yichede.yichederrpg.warship;

import net.minecraft.core.BlockPos;

import java.util.List;

public record WarshipScanResult(
        Status status,
        String messageKey,
        DockBounds bounds,
        BlockPos origin,
        List<CapturedShipBlock> blocks,
        int mass,
        int thrust,
        int coreCount,
        int helmCount,
        int engineCount,
        int fuelTicks,
        long fingerprint,
        BlockPos issuePos,
        List<Issue> issues
) {
    public enum Layer { STRUCTURE, NAVIGATION, EQUIPMENT }
    public record Issue(Status status, Layer layer, BlockPos pos, int blockStateId) {
        public Issue(Status status, Layer layer, BlockPos pos) { this(status, layer, pos, 0); }
    }
    public WarshipScanResult {
        blocks = List.copyOf(blocks);
        issues = List.copyOf(issues);
    }
    public WarshipScanResult(Status status, String messageKey, DockBounds bounds, BlockPos origin,
            List<CapturedShipBlock> blocks, int mass, int thrust, int coreCount, int helmCount,
            int engineCount, int fuelTicks, long fingerprint, BlockPos issuePos) {
        this(status, messageKey, bounds, origin, blocks, mass, thrust, coreCount, helmCount,
                engineCount, fuelTicks, fingerprint, issuePos, status == Status.VALID ? List.of()
                        : List.of(new Issue(status, Layer.STRUCTURE, issuePos)));
    }
    public enum Status {
        VALID,
        NO_DOCK,
        OUT_OF_BOUNDS,
        TOO_LARGE,
        FORBIDDEN_BLOCK,
        TERRAIN_ATTACHED,
        MISSING_CORE,
        MULTIPLE_CORES,
        MISSING_HELM,
        MISSING_ENGINE,
        MISSING_FUEL,
        TOO_MANY_FUEL_MODULES,
        INVALID_WEAPON_STRUCTURE,
        INVALID_SHIELD_STRUCTURE,
        MULTIPLE_RAILGUNS,
        RAILGUN_WRONG_DIRECTION,
        INSUFFICIENT_THRUST
    }

    public boolean valid() {
        return status == Status.VALID;
    }

    public static WarshipScanResult failure(Status status, String messageKey, DockBounds bounds) {
        return new WarshipScanResult(status, messageKey, bounds, BlockPos.ZERO, List.of(),
                0, 0, 0, 0, 0, 0, 0L, null);
    }

    public static WarshipScanResult failureAt(Status status, String messageKey, DockBounds bounds, BlockPos pos) {
        return new WarshipScanResult(status, messageKey, bounds, BlockPos.ZERO, List.of(),
                0, 0, 0, 0, 0, 0, 0L, pos.immutable());
    }
}
