package com.yichede.yichederrpg.warship;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;

public final class WarshipAssemblyController {
    private WarshipAssemblyController() {
    }

    public static void refreshForMenu(WarshipCoreBlockEntity core) {
        if (core.getLevel() instanceof ServerLevel level && core.attachedShipId() == null) {
            core.updateScanStatus(WarshipScanner.scan(level, core.getBlockPos()));
        }
    }

    public static boolean preview(ServerPlayer player, WarshipCoreBlockEntity core) {
        if (!(core.getLevel() instanceof ServerLevel level) || core.attachedShipId() != null) {
            return false;
        }
        WarshipScanResult scan = WarshipScanner.scan(level, core.getBlockPos());
        core.updateScanStatus(scan);
        WarshipPreviewService.show(player, scan);
        if (!scan.valid()) {
            core.clearPreview();
            sendFailure(player, scan);
            return false;
        }
        core.rememberPreview(player.getUUID(), scan.fingerprint(),
                level.getGameTime() + WarshipConstants.PREVIEW_TICKS);
        player.sendSystemMessage(Component.translatable(scan.messageKey(),
                scan.mass(), scan.thrust(), scan.engineCount()));
        player.sendSystemMessage(Component.translatable("message.yichederrpg.warship.confirm_launch"));
        scan.issues().forEach(issue -> player.sendSystemMessage(WarshipDiagnostics.message(issue)));
        return true;
    }

    public static boolean confirm(ServerPlayer player, WarshipCoreBlockEntity core) {
        if (!(core.getLevel() instanceof ServerLevel level) || core.attachedShipId() != null) {
            return false;
        }
        WarshipScanResult scan = WarshipScanner.scan(level, core.getBlockPos());
        core.updateScanStatus(scan);
        if (!scan.valid()) {
            core.clearPreview();
            sendFailure(player, scan);
            return false;
        }
        if (!core.hasMatchingPreview(player.getUUID(), scan.fingerprint(), level.getGameTime())) {
            core.clearPreview();
            player.sendSystemMessage(Component.translatable("message.yichederrpg.warship.changed_during_confirm"));
            return false;
        }
        core.clearPreview();
        if (!WarshipAssembler.assemble(level, player, scan)) {
            player.sendSystemMessage(Component.translatable("message.yichederrpg.warship.assembly_failed"));
            return false;
        }
        player.closeContainer();
        return true;
    }

    public static boolean rescanModules(ServerPlayer player, WarshipCoreBlockEntity core) {
        SpiritWarshipEntity ship = findAttachedShip(player, core);
        if (ship == null) {
            if (core.attachedShipId() == null) {
                WarshipScanResult scan = WarshipScanner.scan((ServerLevel) core.getLevel(), core.getBlockPos());
                core.updateScanStatus(scan);
                if (!scan.valid()) sendFailure(player, scan);
                return scan.bounds() != null;
            }
            return false;
        }
        ship.relinkFuelNetwork();
        ship.relinkShieldNetwork();
        ship.relinkWeaponMounts();
        ship.updateCoreTelemetry();
        player.sendSystemMessage(Component.translatable(
                "message.yichederrpg.warship.modules_rescanned", core.tankCount(), core.rackCount()));
        return true;
    }

    public static SpiritWarshipEntity findAttachedShip(ServerPlayer player, WarshipCoreBlockEntity core) {
        if (core.attachedShipId() == null) {
            return null;
        }
        for (ServerLevel level : player.level().getServer().getAllLevels()) {
            Entity entity = level.getEntity(core.attachedShipId());
            if (entity instanceof SpiritWarshipEntity ship) {
                return ship;
            }
        }
        return null;
    }

    private static void sendFailure(ServerPlayer player, WarshipScanResult scan) {
        if (scan.status() == WarshipScanResult.Status.INSUFFICIENT_THRUST) {
            player.sendSystemMessage(Component.translatable(scan.messageKey(),
                    scan.mass(), scan.thrust(), Math.ceil(scan.mass() * WarshipConstants.MIN_THRUST_RATIO)));
        } else {
            player.sendSystemMessage(Component.translatable(scan.messageKey()));
        }
        if (scan.issuePos() != null) {
            var pos = scan.issuePos();
            player.sendSystemMessage(Component.translatable("message.yichederrpg.warship.issue_position",
                    pos.getX(), pos.getY(), pos.getZ()));
            var b = scan.bounds();
            if (b != null) player.sendSystemMessage(Component.translatable("message.yichederrpg.warship.dock_limits",
                    b.minX() + 1, b.maxX() - 1, b.baseY() + 1, b.baseY() + WarshipConstants.MAX_VERTICAL_SPAN,
                    b.minZ() + 1, b.maxZ() - 1));
        }
    }
}
