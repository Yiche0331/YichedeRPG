package com.yichede.yichederrpg.effect;

import com.yichede.yichederrpg.YiCheDeRPG;
import com.yichede.yichederrpg.network.packet.RpgEffectPacket;
import com.yichede.yichederrpg.platform.RpgNetworkBridge;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.EntityLeaveLevelEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import java.util.*;

/** Start/update/cancel messages, not a server loop emitting individual particles. */
@EventBusSubscriber(modid = YiCheDeRPG.MOD_ID)
public final class BossVisuals {
    private record Entry(ServerLevel level, UUID owner, RpgEffectPacket packet) {}
    private static final Map<String, Entry> ACTIVE = new HashMap<>();
    private BossVisuals() {}
    public static void warning(LivingEntity owner, String slot, String style, String shape, Vec3 pos,
                               Vec3 direction, double radius, double length, int remaining) {
        if (!(owner.level() instanceof ServerLevel level) || remaining <= 0) return;
        String key = owner.getUUID() + ":" + slot;
        var packet = new RpgEffectPacket("boss_warn|" + style + "|" + shape,
                pos.x, pos.y, pos.z, direction.x, direction.y, direction.z, (float) radius, (float) length,
                remaining, key.hashCode(), key, level.dimension().identifier().toString(), level.getGameTime() + remaining, owner.getId());
        ACTIVE.put(key, new Entry(level, owner.getUUID(), packet));
        RpgNetworkBridge.sendToNearby(level, pos, range(packet), packet);
    }
    public static void impact(LivingEntity owner, String style, Vec3 pos, Vec3 target, double radius) {
        if (!(owner.level() instanceof ServerLevel level)) return;
        var packet = new RpgEffectPacket("boss_hit|" + style + "|burst", pos.x, pos.y, pos.z,
                target.x, target.y, target.z, (float) radius, 1, 16, level.getRandom().nextLong(),
                UUID.randomUUID().toString(), level.dimension().identifier().toString(), level.getGameTime() + 16, -1);
        RpgNetworkBridge.sendToNearby(level, pos, range(packet), packet);
    }
    public static void cancel(LivingEntity owner) {
        if (!(owner.level() instanceof ServerLevel level)) return;
        String prefix = owner.getUUID() + ":";
        if (!ACTIVE.keySet().removeIf(key -> key.startsWith(prefix))) return;
        var packet = new RpgEffectPacket("__cancel", 0, 0, 0, 0, 0, 0, 0, 0, 0, 0,
                prefix, level.dimension().identifier().toString(), 0, owner.getId());
        // Reach previous recipients even when the caster/target moved during the warning.
        for (ServerPlayer player : level.players()) RpgNetworkBridge.sendToPlayer(player, packet);
    }
    public static void cancelSlot(LivingEntity owner, String slot) {
        if (!(owner.level() instanceof ServerLevel level)) return;
        String key = owner.getUUID() + ":" + slot;
        if (ACTIVE.remove(key) == null) return;
        var packet = new RpgEffectPacket("__cancel_exact", 0, 0, 0, 0, 0, 0, 0, 0, 0, 0,
                key, level.dimension().identifier().toString(), 0, owner.getId());
        for (ServerPlayer player : level.players()) RpgNetworkBridge.sendToPlayer(player, packet);
    }
    private static double range(RpgEffectPacket packet) {
        return Math.min(192, Math.max(96, Math.abs(packet.scale()) + Math.abs(packet.radius()) + 48));
    }
    @SubscribeEvent
    public static void tracking(PlayerEvent.StartTracking event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        UUID owner = event.getTarget().getUUID();
        for (Entry entry : ACTIVE.values()) if (entry.owner.equals(owner) && player.level() == entry.level
                && entry.packet.endsAt() > entry.level.getGameTime()) RpgNetworkBridge.sendToPlayer(player, entry.packet);
    }
    @SubscribeEvent
    public static void leave(EntityLeaveLevelEvent event) {
        if (event.getEntity() instanceof LivingEntity entity) cancel(entity);
    }
    @SubscribeEvent
    public static void tick(ServerTickEvent.Post event) {
        ACTIVE.values().removeIf(entry -> entry.packet.endsAt() < entry.level.getGameTime());
    }
    @SubscribeEvent
    public static void stop(ServerStoppedEvent event) { ACTIVE.clear(); }
}
