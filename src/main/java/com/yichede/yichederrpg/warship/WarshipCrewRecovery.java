package com.yichede.yichederrpg.warship;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.portal.TeleportTransition;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import java.util.*;

/** Mobile bookmarks never store machine-space positions as a player's spawn point. */
public final class WarshipCrewRecovery {
    private static final String BED = "WarshipBed", DECK = "WarshipDeck";
    private record Pending(int ticks, boolean respawn, CompoundTag bookmark) {}
    private static final Map<UUID, Pending> PENDING = new HashMap<>();
    private WarshipCrewRecovery() {}
    public static void clearSession() { PENDING.clear(); }
    public static void disconnected(ServerPlayer player) { PENDING.remove(player.getUUID()); }
    private static CompoundTag bookmark(SpiritWarshipEntity ship, Vec3 local) {
        CompoundTag tag = new CompoundTag();
        tag.putString("Ship", ship.getUUID().toString());
        tag.putDouble("X", local.x); tag.putDouble("Y", local.y); tag.putDouble("Z", local.z);
        return tag;
    }
    public static void bindBed(ServerPlayer player, SpiritWarshipEntity ship, BlockPos bed) {
        if (!ship.canModify(player)) return;
        player.getPersistentData().put(BED, bookmark(ship, Vec3.atCenterOf(bed)));
        player.sendSystemMessage(Component.translatable("message.yichederrpg.warship.mobile_bed_bound"));
    }
    public static void copyBed(ServerPlayer oldPlayer, ServerPlayer newPlayer) {
        oldPlayer.getPersistentData().getCompound(BED).ifPresent(tag -> newPlayer.getPersistentData().put(BED, tag.copy()));
    }
    public static void queue(ServerPlayer player, boolean respawn) {
        player.getPersistentData().getCompound(respawn ? BED : DECK).ifPresent(tag ->
                PENDING.put(player.getUUID(), new Pending(20, respawn, tag.copy())));
    }
    public static void recordDeck(ServerPlayer player, SpiritWarshipEntity ship, Vec3 local) {
        if (!PENDING.containsKey(player.getUUID()) && ship.canModify(player))
            player.getPersistentData().put(DECK, bookmark(ship, local));
    }
    public static void leaveDeck(ServerPlayer player) {
        if (!PENDING.containsKey(player.getUUID())) player.getPersistentData().remove(DECK);
    }
    public static void tick(ServerPlayer player) {
        Pending pending = PENDING.get(player.getUUID());
        if (pending == null) return;
        if (pending.ticks > 0) {
            player.setDeltaMovement(Vec3.ZERO); player.fallDistance = 0;
            PENDING.put(player.getUUID(), new Pending(pending.ticks - 1, pending.respawn, pending.bookmark)); return;
        }
        PENDING.remove(player.getUUID());
        boolean recovered = restore(player, pending.bookmark, pending.respawn);
        if (!recovered) {
            // A normal death already has a vanilla-safe respawn. A stale login bookmark may be mid-air.
            if (!pending.respawn) {
                var fallback = player.findRespawnPositionAndUseSpawnBlock(false, TeleportTransition.DO_NOTHING);
                player.teleportTo(fallback.newLevel(), fallback.position().x, fallback.position().y, fallback.position().z,
                        Set.of(), fallback.yRot(), fallback.xRot(), false);
                player.setDeltaMovement(Vec3.ZERO); player.fallDistance = 0;
            }
            player.sendSystemMessage(Component.translatable("message.yichederrpg.warship.recovery_fallback"));
        }
        player.getPersistentData().remove(DECK);
    }
    private static boolean restore(ServerPlayer player, CompoundTag tag, boolean requireBed) {
        UUID id;
        try { id = UUID.fromString(tag.getStringOr("Ship", "")); } catch (IllegalArgumentException e) { return false; }
        Vec3 local = new Vec3(tag.getDoubleOr("X", 0), tag.getDoubleOr("Y", 0), tag.getDoubleOr("Z", 0));
        if (!Double.isFinite(local.x) || !Double.isFinite(local.y) || !Double.isFinite(local.z)) return false;
        for (ServerLevel level : player.level().getServer().getAllLevels()) {
            if (!(level.getEntity(id) instanceof SpiritWarshipEntity ship) || !ship.canModify(player) || !ship.ensureAwake()) continue;
            if (requireBed && !ship.isBedAt(BlockPos.containing(local))) return false;
            Optional<Vec3> spot = safeSpot(ship, local, player);
            if (spot.isEmpty()) return false;
            Vec3 target = spot.get();
            boolean success = player.teleportTo(level, target.x, target.y, target.z, Set.of(), ship.heading(), 0, false);
            if (success) { player.setDeltaMovement(Vec3.ZERO); player.fallDistance = 0; }
            return success;
        }
        return false;
    }
    public static Optional<Vec3> safeSpot(SpiritWarshipEntity ship, Vec3 local, ServerPlayer player) {
        for (int radius = 0; radius <= 3; radius++) for (int dx = -radius; dx <= radius; dx++) for (int dz = -radius; dz <= radius; dz++) {
            if (Math.max(Math.abs(dx), Math.abs(dz)) != radius) continue;
            double x = Math.floor(local.x) + dx + .5, z = Math.floor(local.z) + dz + .5;
            var bounds = ship.hullBounds();
            if (x < bounds.minX() + .4 || z < bounds.minZ() + .4
                    || x >= bounds.maxX() + .6 || z >= bounds.maxZ() + .6) continue;
            Vec3 probe = new Vec3(x, local.y + 2.5, z);
            double deck = ship.deckHeightBelow(probe, 4);
            if (!Double.isFinite(deck)) continue;
            Vec3 feet = new Vec3(x, deck + .05, z);
            if (!ship.hasHeadroom(feet)) continue;
            Vec3 world = ship.localToWorld(feet);
            AABB box = new AABB(world.x - .3, world.y, world.z - .3, world.x + .3, world.y + 1.8, world.z + .3);
            if (ship.level().getWorldBorder().isWithinBounds(BlockPos.containing(world))
                    && !ship.level().getBlockCollisions(player, box).iterator().hasNext()) return Optional.of(world);
        }
        return Optional.empty();
    }
}
