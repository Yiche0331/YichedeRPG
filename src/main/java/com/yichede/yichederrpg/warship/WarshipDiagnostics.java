package com.yichede.yichederrpg.warship;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public final class WarshipDiagnostics {
    private WarshipDiagnostics() {}
    public static Component message(WarshipScanResult.Issue issue) {
        Component name = Component.translatable("screen.yichederrpg.warship_core.status." + issue.status().name().toLowerCase(Locale.ROOT));
        BlockPos p = issue.pos();
        return Component.translatable("message.yichederrpg.warship.diagnostic", Component.translatable(
                "screen.yichederrpg.warship_core.layer." + issue.layer().name().toLowerCase(Locale.ROOT)), name,
                p == null ? "—" : p.toShortString());
    }
    public static List<WarshipScanResult.Issue> navigation(boolean helmPresent, int thrust, int mass, long fuel, BlockPos core) {
        List<WarshipScanResult.Issue> result = new ArrayList<>();
        if (!helmPresent) add(result, WarshipScanResult.Status.MISSING_HELM, core);
        if (thrust <= 0) add(result, WarshipScanResult.Status.MISSING_ENGINE, core);
        if (thrust < Math.ceil(mass * WarshipConstants.MIN_THRUST_RATIO)) add(result, WarshipScanResult.Status.INSUFFICIENT_THRUST, core);
        if (fuel <= 0) add(result, WarshipScanResult.Status.MISSING_FUEL, core);
        return List.copyOf(result);
    }
    private static void add(List<WarshipScanResult.Issue> result, WarshipScanResult.Status status, BlockPos core) {
        result.add(new WarshipScanResult.Issue(status, WarshipScanResult.Layer.NAVIGATION, core));
    }
}
