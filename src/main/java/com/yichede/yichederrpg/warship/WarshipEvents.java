package com.yichede.yichederrpg.warship;

import com.yichede.yichederrpg.platform.RpgNetworkBridge;
import com.yichede.yichederrpg.warship.network.SyncWarshipStructurePacket;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.entity.player.PlayerContainerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.event.level.BlockEvent;
import net.neoforged.neoforge.event.level.block.BreakBlockEvent;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public final class WarshipEvents {
    private final WarshipRemoteMenuSession menus;

    WarshipEvents(WarshipRemoteMenuSession menus) {
        this.menus = menus;
    }
    @SubscribeEvent public void onShipJoin(net.neoforged.neoforge.event.entity.EntityJoinLevelEvent event) {
        if (event.getEntity() instanceof SpiritWarshipEntity ship) WarshipCrewIndex.update(ship);
    }
    @SubscribeEvent public void onShipLeave(net.neoforged.neoforge.event.entity.EntityLeaveLevelEvent event) {
        if (event.getEntity() instanceof SpiritWarshipEntity ship) WarshipCrewIndex.remove(ship);
    }

    @SubscribeEvent
    public void onServerStarted(net.neoforged.neoforge.event.server.ServerStartedEvent event) {
        com.yichede.yichederrpg.compute.HullConnectivity.prepare();
        WarshipShadowTickets.releaseSession(event.getServer());
    }

    @SubscribeEvent
    public void onServerStopping(net.neoforged.neoforge.event.server.ServerStoppingEvent event) {
        try {
            WarshipShadowTickets.releaseSession(event.getServer());
        } finally {
            menus.clear();
            WarshipCrewRecovery.clearSession();
            WarshipCrewIndex.clear();
            SpiritWarshipEntity.clearShadowOwners();
            com.yichede.yichederrpg.warship.network.RequestWarshipStructurePacket.clearSession();
            WarshipMiningService.clearSession();
        }
    }

    @SubscribeEvent public void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) WarshipCrewRecovery.queue(player, false);
    }
    @SubscribeEvent public void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            WarshipCrewRecovery.disconnected(player);
            menus.close(player);
            WarshipCrewIndex.leave(player);
            WarshipMiningService.clearPlayer(player.getUUID());
        }
    }
    @SubscribeEvent public void onRespawn(PlayerEvent.PlayerRespawnEvent event) {
        if (!event.isEndConquered() && event.getEntity() instanceof ServerPlayer player) WarshipCrewRecovery.queue(player, true);
    }
    @SubscribeEvent public void onClone(PlayerEvent.Clone event) {
        if (event.getOriginal() instanceof ServerPlayer oldPlayer && event.getEntity() instanceof ServerPlayer newPlayer)
            WarshipCrewRecovery.copyBed(oldPlayer, newPlayer);
    }

    @SubscribeEvent
    public void onStartTracking(PlayerEvent.StartTracking event) {
        if (event.getEntity() instanceof ServerPlayer viewer
                && event.getTarget() instanceof SpiritWarshipEntity warship) {
            RpgNetworkBridge.sendToPlayer(viewer, SyncWarshipStructurePacket.from(warship));
        }
    }

    @SubscribeEvent
    public void onPlayerTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        WarshipCrewRecovery.tick(player);
        if (player.getVehicle() instanceof SpiritWarshipEntity ship) {
            WarshipCrewRecovery.recordDeck(player, ship, ship.worldToLocal(player.position())); return;
        }
        if (player.getVehicle() instanceof WarshipWeaponMountEntity mount && mount.parentShip() != null) {
            WarshipCrewRecovery.recordDeck(player, mount.parentShip(), mount.parentShip().worldToLocal(player.position())); return;
        }
        if (player.isPassenger()) { WarshipCrewRecovery.leaveDeck(player); return; }
        AABB search = player.getBoundingBox().inflate(WarshipConstants.MAX_DOCK_SIDE, 3.0D,
                WarshipConstants.MAX_DOCK_SIDE);
        for (SpiritWarshipEntity warship : WarshipCrewIndex.candidates(player, search)) {
            Vec3 localFeet = warship.previousWorldToLocal(player.position());
            if (!warship.hullBounds().contains(localFeet.x, localFeet.y, localFeet.z, 2.5D)) {
                continue;
            }
            double deckHeight = warship.deckHeightBelow(localFeet, 0.45D);
            if (!Double.isFinite(deckHeight) || localFeet.y - deckHeight > 0.55D
                    || player.getDeltaMovement().y > 0.12D) {
                continue;
            }
            Vec3 carriedLocal = new Vec3(localFeet.x, deckHeight, localFeet.z);
            Vec3 target = warship.localToWorld(carriedLocal);
            player.setPos(target.x, target.y, target.z);
            player.setDeltaMovement(player.getDeltaMovement().x + warship.lastShipMovement().x,
                    Math.max(0.0D, warship.lastShipMovement().y),
                    player.getDeltaMovement().z + warship.lastShipMovement().z);
            player.setOnGround(true);
            WarshipCrewRecovery.recordDeck(player, warship, carriedLocal);
            WarshipCrewIndex.aboard(player, warship);
            return;
        }
        WarshipCrewRecovery.leaveDeck(player);
        WarshipCrewIndex.leave(player);
    }

    @SubscribeEvent
    public void onContainerClose(PlayerContainerEvent.Close event) {
        if (event.getEntity() instanceof ServerPlayer player) menus.close(player);
    }

    @SubscribeEvent
    public void onShadowBlockPlaced(BlockEvent.EntityPlaceEvent event) {
        if (!(event.getLevel() instanceof net.minecraft.server.level.ServerLevel shadow)) {
            return;
        }
        SpiritWarshipEntity ship = SpiritWarshipEntity.findByShadowPosition(shadow, event.getPos());
        if (ship == null) {
            return;
        }
        var positions = event instanceof BlockEvent.EntityMultiPlaceEvent multi
                ? multi.getReplacedBlockSnapshots().stream().map(snapshot -> snapshot.getPos().immutable()).distinct().toList()
                : java.util.List.of(event.getPos().immutable());
        if (!(event.getEntity() instanceof net.minecraft.server.level.ServerPlayer player)
                || !ship.canModify(player) || !ship.canAcceptShadowPlacements(shadow, positions)) {
            event.setCanceled(true);
            if (event.getEntity() instanceof net.minecraft.server.level.ServerPlayer player)
                player.sendSystemMessage(net.minecraft.network.chat.Component.translatable("message.yichederrpg.warship.refit_rejected"));
            return;
        }
        // Read final world state next tick, after every listener has had a chance to cancel/restore.
        ship.queueShadowRefresh(positions);
    }

    @SubscribeEvent
    public void onShadowBlockBroken(BreakBlockEvent event) {
        if (!(event.getLevel() instanceof net.minecraft.server.level.ServerLevel shadow)) {
            return;
        }
        SpiritWarshipEntity ship = SpiritWarshipEntity.findByShadowPosition(shadow, event.getPos());
        if (ship != null) {
            ship.queueShadowRefresh(java.util.List.of(event.getPos()));
        }
    }
}
