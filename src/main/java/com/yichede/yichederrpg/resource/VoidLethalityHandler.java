package com.yichede.yichederrpg.resource;

import com.yichede.yichederrpg.dimension.HubIslandGenerator;
import com.yichede.yichederrpg.dimension.ModDimensions;
import com.yichede.yichederrpg.platform.RpgDamageBridge;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

public class VoidLethalityHandler {
    private static final String VOID_HEALTH_CEILING_TAG = "yichederrpg:void_health_ceiling";
    private static final int DAMAGE_INTERVAL_TICKS = 10;
    private static final float MIN_DAMAGE = 8.0F;
    private static final float MAX_HEALTH_DAMAGE_RATIO = 0.12F;
    private static final double HUB_VOID_Y = HubIslandGenerator.TOP_Y - 160.0D;

    @SubscribeEvent
    public void onPlayerTick(PlayerTickEvent.Post event) {
        Player player = event.getEntity();
        if (player.level().isClientSide()
                || !(player instanceof ServerPlayer serverPlayer)
                || player.isCreative()
                || player.isSpectator()) {
            clearVoidHealthCeiling(player);
            return;
        }

        if (!isInVoid(player)) {
            clearVoidHealthCeiling(player);
            return;
        }

        RpgDamageBridge.removeEffect(player, MobEffects.REGENERATION);
        player.setAbsorptionAmount(0.0F);

        float cappedHealth = voidHealthCeiling(player);
        if (player.getHealth() > cappedHealth) {
            player.setHealth(cappedHealth);
        }

        if (player.tickCount % DAMAGE_INTERVAL_TICKS != 0) {
            setVoidHealthCeiling(player, player.getHealth());
            return;
        }

        float baseline = Math.min(player.getHealth(), cappedHealth);
        float damage = Math.max(MIN_DAMAGE, player.getMaxHealth() * MAX_HEALTH_DAMAGE_RATIO);
        float nextHealth = baseline - damage;
        if (nextHealth <= 0.5F) {
            forceVoidDeath(serverPlayer);
            return;
        }

        DamageSource source = RpgDamageBridge.fellOutOfWorld(player);
        serverPlayer.setInvulnerableTime(0);
        RpgDamageBridge.hurt(serverPlayer, source, damage);
        if (!serverPlayer.isDeadOrDying()) {
            player.setHealth(Math.min(player.getHealth(), nextHealth));
            setVoidHealthCeiling(player, player.getHealth());
        }
    }

    public static boolean shouldBlockHealing(Player player) {
        return isInVoid(player) && !player.isCreative() && !player.isSpectator();
    }

    public static boolean isInVoid(Player player) {
        if (ModDimensions.isRPGHub(player.level())) {
            return player.getY() < HUB_VOID_Y;
        }
        return player.getY() < player.level().getMinY();
    }

    private static float voidHealthCeiling(Player player) {
        CompoundTag data = player.getPersistentData();
        if (!data.contains(VOID_HEALTH_CEILING_TAG)) {
            data.putFloat(VOID_HEALTH_CEILING_TAG, player.getHealth());
        }
        return Math.max(0.0F, data.getFloatOr(VOID_HEALTH_CEILING_TAG, player.getHealth()));
    }

    private static void setVoidHealthCeiling(Player player, float health) {
        player.getPersistentData().putFloat(VOID_HEALTH_CEILING_TAG, Math.max(0.0F, health));
    }

    private static void clearVoidHealthCeiling(Player player) {
        player.getPersistentData().remove(VOID_HEALTH_CEILING_TAG);
    }

    private static void forceVoidDeath(ServerPlayer player) {
        DamageSource source = RpgDamageBridge.fellOutOfWorld(player);
        player.setInvulnerableTime(0);
        RpgDamageBridge.hurt(player, source, Float.MAX_VALUE);
        if (!player.isDeadOrDying()) {
            player.setHealth(0.0F);
            player.die(source);
        }
        clearVoidHealthCeiling(player);
    }
}
