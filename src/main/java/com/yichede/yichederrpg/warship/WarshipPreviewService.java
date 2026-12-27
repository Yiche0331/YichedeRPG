package com.yichede.yichederrpg.warship;

import com.yichede.yichederrpg.registry.ModParticles;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

public final class WarshipPreviewService {
    private static final int MAX_PARTICLES = 768;

    private WarshipPreviewService() {
    }

    public static void show(ServerPlayer player, WarshipScanResult scan) {
        ServerLevel level = (ServerLevel) player.level();
        int stride = Math.max(1, (int) Math.ceil(scan.blocks().size() / (double) MAX_PARTICLES));
        for (int i = 0; i < scan.blocks().size(); i += stride) {
            CapturedShipBlock block = scan.blocks().get(i);
            level.sendParticles(ModParticles.RPG_RUNE_GLYPH.get(),
                    block.worldPos().getX() + 0.5D,
                    block.worldPos().getY() + 0.5D,
                    block.worldPos().getZ() + 0.5D,
                    1, 0.15D, 0.15D, 0.15D, 0.0D);
        }
        DockBounds bounds = scan.bounds();
        if (bounds != null) {
            // 128 perimeter samples, split between the lowest hull plane and height ceiling.
            for (int layer = 0; layer < 2; layer++) for (int side = 0; side < 4; side++) for (int i = 0; i < 16; i++) {
                double t = i / 15.0;
                double x = side == 0 ? bounds.minX() + 1 : side == 1 ? bounds.maxX() : bounds.minX() + 1 + (bounds.maxX() - bounds.minX() - 1) * t;
                double z = side == 2 ? bounds.minZ() + 1 : side == 3 ? bounds.maxZ() : bounds.minZ() + 1 + (bounds.maxZ() - bounds.minZ() - 1) * t;
                level.sendParticles(ModParticles.RPG_QI_STREAM.get(), x,
                        bounds.baseY() + 1 + layer * WarshipConstants.MAX_VERTICAL_SPAN, z, 1, 0, 0, 0, 0);
            }
        }
        scan.issues().stream().filter(i -> i.pos() != null && i.status() != WarshipScanResult.Status.VALID).limit(16).forEach(issue -> {
            var p = issue.pos();
            level.sendParticles(ModParticles.RPG_METAL_SPARK.get(), p.getX() + .5, p.getY() + .5, p.getZ() + .5, 4, .2, .2, .2, 0);
        });
        scan.blocks().stream().filter(b -> b.state().is(WarshipContent.HELM.get())).findFirst().ifPresent(helm -> {
            var bow = helm.state().getValue(WarshipHelmBlock.FACING).getOpposite();
            for (int i = 0; i < 16; i++) {
                var p = helm.worldPos();
                level.sendParticles(ModParticles.RPG_QI_STREAM.get(), p.getX() + .5 + bow.getStepX() * i / 4.0,
                        p.getY() + 2, p.getZ() + .5 + bow.getStepZ() * i / 4.0, 1, 0, 0, 0, 0);
            }
        });
    }
}
