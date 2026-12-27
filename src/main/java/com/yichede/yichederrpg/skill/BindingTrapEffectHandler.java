package com.yichede.yichederrpg.skill;

import com.yichede.yichederrpg.effect.RpgEffectManager;
import com.yichede.yichederrpg.platform.RpgDamageBridge;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.tick.EntityTickEvent;

public class BindingTrapEffectHandler {
    public static final String BOUND_UNTIL_KEY = "yichederrpg:binding_trap_bound_until";
    private static final String BOUND_PREV_NO_AI_KEY = "yichederrpg:binding_trap_prev_no_ai";
    private static final String BOUND_LOCKED_KEY = "yichederrpg:binding_trap_locked";

    public static boolean applyBind(LivingEntity target, int durationTicks) {
        if (SpellControlHelper.isControlImmune(target) || !(target.level() instanceof ServerLevel level)) {
            return false;
        }

        if (com.yichede.yichederrpg.boss.BossEncounterRules.managed(target)) {
            int duration = com.yichede.yichederrpg.boss.BossControlRules.apply(target, durationTicks);
            if (duration <= 0) return false;
            renderBindBurst(level, target);
            return true;
        }
        int duration = Math.max(20, durationTicks);
        long until = level.getGameTime() + duration;
        target.getPersistentData().putLong(BOUND_UNTIL_KEY,
                Math.max(until, target.getPersistentData().getLongOr(BOUND_UNTIL_KEY, 0L)));

        if (target instanceof Mob mob) {
            if (!mob.getPersistentData().getBooleanOr(BOUND_LOCKED_KEY, false)) {
                mob.getPersistentData().putBoolean(BOUND_PREV_NO_AI_KEY, mob.isNoAi());
            }
            mob.getPersistentData().putBoolean(BOUND_LOCKED_KEY, true);
            mob.setNoAi(true);
        }

        target.setDeltaMovement(0.0D, Math.min(0.0D, target.getDeltaMovement().y), 0.0D);
        target.syncVelocity = true;
        RpgDamageBridge.addEffect(target, new MobEffectInstance(MobEffects.SLOWNESS, duration, 10, false, true, true), null);
        RpgDamageBridge.addEffect(target, new MobEffectInstance(MobEffects.WEAKNESS, duration, 0, false, true, true), null);
        renderBindBurst(level, target);
        level.playSound(null, target.getX(), target.getY(), target.getZ(),
                SoundEvents.COBWEB.placeSound().orElseThrow().value(), SoundSource.PLAYERS, 0.75F, 1.25F);
        return true;
    }

    @SubscribeEvent
    public void onEntityTick(EntityTickEvent.Post event) {
        if (!(event.getEntity() instanceof LivingEntity target) || !(target.level() instanceof ServerLevel level)) {
            return;
        }

        long until = target.getPersistentData().getLongOr(BOUND_UNTIL_KEY, 0L);
        if (until <= 0L) {
            return;
        }

        if (!target.isAlive() || level.getGameTime() >= until) {
            clearBind(target);
            renderBindBreak(level, target);
            return;
        }

        if (target instanceof Mob mob) {
            mob.setNoAi(true);
        }
        target.setDeltaMovement(0.0D, Math.min(0.0D, target.getDeltaMovement().y), 0.0D);
        target.syncVelocity = true;
        RpgDamageBridge.addEffect(target, new MobEffectInstance(MobEffects.SLOWNESS, 12, 10, false, true, true), null);

        if (target.tickCount % 5 == 0) {
            renderBindSustain(level, target);
        }
    }

    private static void clearBind(LivingEntity target) {
        target.getPersistentData().remove(BOUND_UNTIL_KEY);
        if (target instanceof Mob mob && mob.getPersistentData().getBooleanOr(BOUND_LOCKED_KEY, false)) {
            boolean previousNoAi = mob.getPersistentData().getBooleanOr(BOUND_PREV_NO_AI_KEY, false);
            mob.setNoAi(previousNoAi);
            mob.getPersistentData().remove(BOUND_PREV_NO_AI_KEY);
            mob.getPersistentData().remove(BOUND_LOCKED_KEY);
        }
    }

    private static void renderBindBurst(ServerLevel level, LivingEntity target) {
        playBindingVisual(level, target, RpgEffectManager.BINDING_CAGE_BURST);
    }

    private static void renderBindSustain(ServerLevel level, LivingEntity target) {
        playBindingVisual(level, target, RpgEffectManager.BINDING_CAGE_SUSTAIN);
    }

    private static void renderBindBreak(ServerLevel level, LivingEntity target) {
        playBindingVisual(level, target, RpgEffectManager.BINDING_CAGE_BREAK);
        level.playSound(null, target.getX(), target.getY(), target.getZ(),
                SoundEvents.TRIPWIRE_CLICK_OFF, SoundSource.PLAYERS, 0.55F, 1.2F);
    }

    private static void playBindingVisual(ServerLevel level, LivingEntity target, String effectId) {
        double radius = Math.max(0.72D, target.getBbWidth() * 0.92D);
        float height = (float) Math.max(1.10D, target.getBbHeight());
        RpgEffectManager.play(level, effectId, target.position(), Vec3.ZERO, radius, height, 0);
    }
}
