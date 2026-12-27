package com.yichede.yichederrpg.boss;

import com.yichede.yichederrpg.YiCheDeRPG;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.EntityTickEvent;
import net.neoforged.neoforge.event.entity.living.MobEffectEvent;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;

/** One lock owns boss AI across both freeze and bind; their independent legacy locks never overlap. */
@EventBusSubscriber(modid = YiCheDeRPG.MOD_ID)
public final class BossControlRules {
    private static final String STACK = "yichederrpg:boss_control_stacks", RESET = "yichederrpg:boss_control_reset",
            UNTIL = "yichederrpg:boss_control_until", LOCK = "yichederrpg:boss_control_lock",
            PREVIOUS = "yichederrpg:boss_control_previous_ai";
    private BossControlRules() {}
    private static final ThreadLocal<Boolean> REPLACING = ThreadLocal.withInitial(() -> false);
    public static int apply(LivingEntity target, int requested) {
        if (!(target instanceof Mob mob) || mob.level().isClientSide() || !BossEncounterRules.managed(mob)) return 0;
        release(mob);
        int duration = admit(mob, requested);
        if (duration == 0) return 0;
        var data = mob.getPersistentData();
        data.putBoolean(PREVIOUS, mob.isNoAi()); data.putBoolean(LOCK, true);
        mob.setNoAi(true); mob.getNavigation().stop(); mob.setDeltaMovement(0, 0, 0);
        return duration;
    }
    private static int admit(Mob mob, int requested) {
        var data = mob.getPersistentData();
        var result = BossBalance.control(data.getIntOr(STACK, 0), data.getLongOr(RESET, 0),
                data.getLongOr(UNTIL, 0), mob.level().getGameTime(), requested);
        if (result.duration() == 0) return 0;
        data.putInt(STACK, result.stacks()); data.putLong(RESET, result.resetAt());
        data.putLong(UNTIL, result.activeUntil());
        return result.duration();
    }
    @SubscribeEvent
    public static void onControlEffect(MobEffectEvent.Applicable event) {
        if (REPLACING.get() || !(event.getEntity() instanceof Mob mob) || mob.level().isClientSide()
                || !BossEncounterRules.managed(mob)) return;
        MobEffectInstance effect = event.getEffectInstance();
        if (!effect.is(MobEffects.SLOWNESS) && !effect.is(MobEffects.LEVITATION)) return;
        int duration = admit(mob, effect.isInfiniteDuration() ? 40 : effect.getDuration());
        event.setResult(MobEffectEvent.Applicable.Result.DO_NOT_APPLY);
        if (duration <= 0) return;
        REPLACING.set(true);
        try {
            mob.addEffect(new MobEffectInstance(effect.getEffect(), duration, Math.min(1, effect.getAmplifier()),
                    effect.isAmbient(), effect.isVisible(), effect.showIcon()), event.getEffectSource());
        } finally { REPLACING.remove(); }
    }
    public static boolean active(LivingEntity entity) {
        return entity.getPersistentData().getBooleanOr(LOCK, false)
                && entity.level().getGameTime() < entity.getPersistentData().getLongOr(UNTIL, 0);
    }
    private static void release(Mob mob) {
        var data = mob.getPersistentData();
        if (data.getBooleanOr(LOCK, false) && (!mob.isAlive() || !active(mob))) {
            mob.setNoAi(data.getBooleanOr(PREVIOUS, false));
            data.remove(LOCK); data.remove(PREVIOUS);
        }
    }
    @SubscribeEvent
    public static void tick(EntityTickEvent.Pre event) {
        if (event.getEntity() instanceof Mob mob && !mob.level().isClientSide()) {
            release(mob);
            if (active(mob)) { mob.setNoAi(true); mob.setDeltaMovement(0, 0, 0); }
        }
    }
}
