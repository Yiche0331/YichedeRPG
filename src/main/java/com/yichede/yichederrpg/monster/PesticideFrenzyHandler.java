package com.yichede.yichederrpg.monster;

import com.yichede.yichederrpg.api.RPGSystemAPI;
import com.yichede.yichederrpg.api.Rarity;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.tick.EntityTickEvent;

public class PesticideFrenzyHandler {
    public static final int DURATION_TICKS = 20 * 30;
    public static final double ATTACK_MULTIPLIER = 1.5;
    public static final double VISUAL_SCALE_MULTIPLIER = 1.45;
    public static final double MOVE_SPEED_MULTIPLIER = 1.2;
    public static final double DEFENSE_MULTIPLIER = 0.7;
    public static final double LOOT_MULTIPLIER = 2.0;

    private static final String EXPIRE_TICK_TAG = "yichederrpg:pesticide_frenzy_expire";
    private static final String ORIGINAL_ATTACK_TAG = "yichederrpg:pesticide_original_attack";
    private static final String ORIGINAL_SPEED_TAG = "yichederrpg:pesticide_original_speed";
    private static final String ORIGINAL_SCALE_TAG = "yichederrpg:pesticide_original_scale";

    @SubscribeEvent
    public void onEntityTick(EntityTickEvent.Post event) {
        if (!(event.getEntity() instanceof Mob mob) || mob.level().isClientSide()) {
            return;
        }
        if (mob.getPersistentData().getLongOr(EXPIRE_TICK_TAG, 0L) <= 0L) {
            return;
        }
        if (!isFrenzied(mob)) {
            restore(mob);
            return;
        }
        setVisualFrenzy(mob, true);
        if (mob.getPersistentData().contains(ORIGINAL_SCALE_TAG)) {
            restoreAttribute(mob, Attributes.SCALE, ORIGINAL_SCALE_TAG);
            mob.refreshDimensions();
        }
    }

    public static void apply(Mob mob) {
        if (mob.level().isClientSide()) {
            return;
        }

        long expireTick = mob.level().getGameTime() + DURATION_TICKS;
        boolean alreadyActive = isFrenzied(mob);
        mob.getPersistentData().putLong(EXPIRE_TICK_TAG, expireTick);

        if (!alreadyActive) {
            rememberAndScale(mob, Attributes.ATTACK_DAMAGE, ORIGINAL_ATTACK_TAG, ATTACK_MULTIPLIER);
            rememberAndScale(mob, Attributes.MOVEMENT_SPEED, ORIGINAL_SPEED_TAG, MOVE_SPEED_MULTIPLIER);
        }
        if (mob.getPersistentData().contains(ORIGINAL_SCALE_TAG)) {
            restoreAttribute(mob, Attributes.SCALE, ORIGINAL_SCALE_TAG);
            mob.refreshDimensions();
        }
        setVisualFrenzy(mob, true);

        if (mob.level() instanceof ServerLevel serverLevel) {
            serverLevel.sendParticles(
                    ParticleTypes.ANGRY_VILLAGER,
                    mob.getX(),
                    mob.getY() + mob.getBbHeight() * 0.8,
                    mob.getZ(),
                    8,
                    0.35,
                    0.35,
                    0.35,
                    0.02
            );
        }
    }

    public static boolean isFrenzied(Mob mob) {
        long expireTick = mob.getPersistentData().getLongOr(EXPIRE_TICK_TAG, 0L);
        return expireTick > 0L && mob.level().getGameTime() < expireTick;
    }

    public static boolean hasVisualFrenzy(LivingEntity entity) {
        return entity instanceof PesticideFrenzyVisualState visualState
                && visualState.yichederrpg$isPesticideFrenzied();
    }

    public static double currentHealthDamageRatio(Mob mob) {
        Rarity rarity = RPGSystemAPI.getMonsterAPI()
                .map(api -> api.getRarity(mob))
                .orElse(Rarity.COMMON);
        return switch (rarity) {
            case COMMON -> 0.50;
            case UNCOMMON -> 0.40;
            case RARE -> 0.30;
            case EPIC -> 0.20;
            case LEGENDARY -> 0.10;
        };
    }

    public static Rarity upgradeLootRarity(Rarity rarity) {
        int next = Math.min(Rarity.LEGENDARY.ordinal(), rarity.ordinal() + 1);
        return Rarity.values()[next];
    }

    private static void rememberAndScale(Mob mob, Holder<Attribute> attribute, String originalTag, double multiplier) {
        var instance = mob.getAttribute(attribute);
        if (instance == null) {
            return;
        }
        if (!mob.getPersistentData().contains(originalTag)) {
            mob.getPersistentData().putDouble(originalTag, instance.getBaseValue());
        }
        instance.setBaseValue(mob.getPersistentData().getDoubleOr(originalTag, instance.getBaseValue()) * multiplier);
    }

    private static void restore(Mob mob) {
        restoreAttribute(mob, Attributes.ATTACK_DAMAGE, ORIGINAL_ATTACK_TAG);
        restoreAttribute(mob, Attributes.MOVEMENT_SPEED, ORIGINAL_SPEED_TAG);
        restoreAttribute(mob, Attributes.SCALE, ORIGINAL_SCALE_TAG);
        mob.getPersistentData().remove(EXPIRE_TICK_TAG);
        setVisualFrenzy(mob, false);
        mob.refreshDimensions();
    }

    private static void setVisualFrenzy(LivingEntity entity, boolean frenzied) {
        if (entity instanceof PesticideFrenzyVisualState visualState) {
            visualState.yichederrpg$setPesticideFrenzied(frenzied);
        }
    }

    private static void restoreAttribute(Mob mob, Holder<Attribute> attribute, String originalTag) {
        if (!mob.getPersistentData().contains(originalTag)) {
            return;
        }
        var instance = mob.getAttribute(attribute);
        if (instance != null) {
            instance.setBaseValue(mob.getPersistentData().getDoubleOr(originalTag, instance.getBaseValue()));
        }
        mob.getPersistentData().remove(originalTag);
    }
}
