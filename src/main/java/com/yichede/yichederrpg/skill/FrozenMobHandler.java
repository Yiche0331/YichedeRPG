package com.yichede.yichederrpg.skill;

import com.yichede.yichederrpg.platform.RpgDamageBridge;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.tick.EntityTickEvent;

public class FrozenMobHandler {

    public static final String FROZEN_UNTIL_KEY = "yichederrpg:frozen_until";
    private static final String FROZEN_PREV_NO_AI_KEY = "yichederrpg:frozen_prev_no_ai";
    private static final String FROZEN_LOCKED_KEY = "yichederrpg:frozen_locked";

    public static boolean applyFreeze(LivingEntity target, int durationTicks) {
        if (!(target instanceof Mob mob) || SpellControlHelper.isControlImmune(target) || !(target.level() instanceof ServerLevel level)) {
            return false;
        }

        if (com.yichede.yichederrpg.boss.BossEncounterRules.managed(target)) {
            int duration = com.yichede.yichederrpg.boss.BossControlRules.apply(target, durationTicks);
            if (duration <= 0) return false;
            SkillVisualEffects.play(level, SkillVisualEffects.FROZEN_SHELL, target.position().add(0, target.getBbHeight() * 0.5, 0),
                    target.getBbWidth(), target.getBbHeight(), duration);
            return true;
        }
        long until = level.getGameTime() + Math.max(20, durationTicks);
        if (!mob.getPersistentData().getBooleanOr(FROZEN_LOCKED_KEY, false)) {
            mob.getPersistentData().putBoolean(FROZEN_PREV_NO_AI_KEY, mob.isNoAi());
        }

        mob.getPersistentData().putBoolean(FROZEN_LOCKED_KEY, true);
        mob.getPersistentData().putLong(FROZEN_UNTIL_KEY, until);
        mob.setNoAi(true);
        mob.setDeltaMovement(0.0D, 0.0D, 0.0D);
        RpgDamageBridge.addEffect(mob, new MobEffectInstance(MobEffects.SLOWNESS, durationTicks, 10, false, false), null);
        RpgDamageBridge.addEffect(mob, new MobEffectInstance(MobEffects.WEAKNESS, durationTicks, 2, false, false), null);
        RpgDamageBridge.setFullyFrozen(mob);

        renderFreezeBurst(level, mob);
        level.playSound(null, mob.getX(), mob.getY(), mob.getZ(), SoundEvents.PLAYER_HURT_FREEZE, SoundSource.PLAYERS, 0.9F, 1.45F);
        return true;
    }

    public static void renderControlImmuneIce(ServerLevel level, LivingEntity target) {
        double y = target.getY() + target.getBbHeight() * 0.5D;
        SkillVisualEffects.play(level, SkillVisualEffects.FROZEN_IMMUNE,
                new net.minecraft.world.phys.Vec3(target.getX(), y, target.getZ()),
                target.getBbWidth(),
                target.getBbHeight(),
                0);
        level.playSound(null, target.getX(), target.getY(), target.getZ(), SoundEvents.GLASS.breakSound().orElseThrow().value(), SoundSource.PLAYERS, 0.45F, 1.65F);
    }

    @SubscribeEvent
    public void onEntityTick(EntityTickEvent.Post event) {
        if (!(event.getEntity() instanceof Mob mob) || !(mob.level() instanceof ServerLevel level)) {
            return;
        }
        if (!mob.getPersistentData().getBooleanOr(FROZEN_LOCKED_KEY, false)) {
            return;
        }

        long until = mob.getPersistentData().getLongOr(FROZEN_UNTIL_KEY, 0L);
        if (!mob.isAlive() || level.getGameTime() >= until) {
            clearFreeze(mob);
            renderBreak(level, mob);
            return;
        }

        mob.setNoAi(true);
        mob.setDeltaMovement(0.0D, 0.0D, 0.0D);
        RpgDamageBridge.setFullyFrozen(mob);
    }

    private static void clearFreeze(Mob mob) {
        boolean previousNoAi = mob.getPersistentData().getBooleanOr(FROZEN_PREV_NO_AI_KEY, false);
        mob.setNoAi(previousNoAi);
        mob.getPersistentData().remove(FROZEN_UNTIL_KEY);
        mob.getPersistentData().remove(FROZEN_PREV_NO_AI_KEY);
        mob.getPersistentData().remove(FROZEN_LOCKED_KEY);
    }

    private static void renderFreezeBurst(ServerLevel level, LivingEntity target) {
        double y = target.getY() + target.getBbHeight() * 0.5D;
        net.minecraft.world.phys.Vec3 center = new net.minecraft.world.phys.Vec3(target.getX(), y, target.getZ());
        SkillVisualEffects.play(level, SkillVisualEffects.FROZEN_BURST, center, target.getBbWidth(), target.getBbHeight(), 0);
        SkillVisualEffects.play(level, SkillVisualEffects.FROZEN_SHELL, center, target.getBbWidth(), target.getBbHeight(),
                (int) Math.max(20L, target.getPersistentData().getLongOr(FROZEN_UNTIL_KEY, 0L) - level.getGameTime()));
    }

    private static void renderBreak(ServerLevel level, LivingEntity target) {
        double y = target.getY() + target.getBbHeight() * 0.5D;
        SkillVisualEffects.play(level, SkillVisualEffects.FROZEN_BREAK,
                new net.minecraft.world.phys.Vec3(target.getX(), y, target.getZ()),
                target.getBbWidth(),
                target.getBbHeight(),
                0);
        level.playSound(null, target.getX(), target.getY(), target.getZ(), SoundEvents.GLASS.breakSound().orElseThrow().value(), SoundSource.PLAYERS, 0.55F, 1.35F);
    }
}
