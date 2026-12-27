package com.yichede.yichederrpg.dungeon;

import com.yichede.yichederrpg.platform.RpgDamageBridge;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.ai.attributes.Attributes;

import java.util.Random;

@SuppressWarnings({"null", "deprecation"})
public class BossPhaseSystem {
    private static final String PHASE_TAG = "yichederrpg:boss_phase";
    private static final Random RANDOM = new Random();

    public static boolean checkAndTriggerPhase(Mob boss, ServerLevel level) {
        if (boss == null || !boss.isAlive() || com.yichede.yichederrpg.boss.BossControlRules.active(boss)) return false;
        if (!boss.getPersistentData().contains("yichederrpg:rift_guardian")) return false;

        var healthAttr = boss.getAttribute(Attributes.MAX_HEALTH);
        if (healthAttr == null) return false;

        double maxHealth = Math.max(1, boss.getMaxHealth());
        double currentHealth = boss.getHealth();
        double healthPercent = currentHealth / maxHealth;

        int currentPhase = boss.getPersistentData().getIntOr(PHASE_TAG, 0);

        // Comment removed: encoding was corrupted.
        if (healthPercent <= 0.75 && currentPhase < 1) {
            triggerPhase1(boss, level);
            boss.getPersistentData().putInt(PHASE_TAG, 1);
            return true;
        }
        // Comment removed: encoding was corrupted.
        else if (healthPercent <= 0.50 && currentPhase < 2) {
            triggerPhase2(boss, level);
            boss.getPersistentData().putInt(PHASE_TAG, 2);
            return true;
        }
        // Comment removed: encoding was corrupted.
        else if (healthPercent <= 0.25 && currentPhase < 3) {
            triggerPhase3(boss, level);
            boss.getPersistentData().putInt(PHASE_TAG, 3);
            return true;
        }

        return false;
    }

    private static void triggerPhase1(Mob boss, ServerLevel level) {
        BlockPos bossPos = boss.blockPosition();
        
        // Comment removed: encoding was corrupted.
        for (int i = 0; i < 50; i++) {
            double offsetX = (RANDOM.nextDouble() - 0.5) * 5.0;
            double offsetZ = (RANDOM.nextDouble() - 0.5) * 5.0;
            level.sendParticles(ParticleTypes.SOUL,
                bossPos.getX() + offsetX, bossPos.getY() + 1, bossPos.getZ() + offsetZ,
                1, 0, 0.5, 0, 0.1);
        }

        // Comment removed: encoding was corrupted.
        EntityType<?>[] minionTypes = {EntityTypes.ZOMBIE, EntityTypes.SKELETON, EntityTypes.SPIDER, EntityTypes.CREEPER};
        for (int i = 0; i < 4; i++) {
            double angle = (Math.PI * 2 / 4) * i;
            double spawnX = bossPos.getX() + Math.cos(angle) * 5;
            double spawnZ = bossPos.getZ() + Math.sin(angle) * 5;
            BlockPos spawnPos = new BlockPos((int)spawnX, bossPos.getY(), (int)spawnZ);
            
            Mob minion = (Mob) minionTypes[i % minionTypes.length].create(level, null, spawnPos, EntitySpawnReason.EVENT, true, false);
            if (minion != null) {
                minion.setTarget(boss.getTarget());
                level.addFreshEntity(minion);
            }
        }

        // Comment removed: encoding was corrupted.
        level.playSound(null, bossPos, SoundEvents.WITHER_SPAWN, SoundSource.HOSTILE, 1.0f, 0.8f);
        level.players().forEach(p -> com.yichede.yichederrpg.platform.RpgPlayerBridge.sendClientMessage(p, Component.translatable("message.yichederrpg.boss_phase_changed"), true));

    }

    private static void triggerPhase2(Mob boss, ServerLevel level) {
        BlockPos bossPos = boss.blockPosition();
        
        // Comment removed: encoding was corrupted.
        RpgDamageBridge.addEffect(boss, new MobEffectInstance(MobEffects.STRENGTH, 300, 0));
        RpgDamageBridge.addEffect(boss, new MobEffectInstance(MobEffects.SPEED, 300, 0));

        // Comment removed: encoding was corrupted.
        for (int i = 0; i < 5; i++) {
            double offsetX = (RANDOM.nextDouble() - 0.5) * 10;
            double offsetZ = (RANDOM.nextDouble() - 0.5) * 10;
            BlockPos strikePos = bossPos.offset((int)offsetX, 0, (int)offsetZ);
            
            LightningBolt lightning = EntityTypes.LIGHTNING_BOLT.create(level, null, strikePos, EntitySpawnReason.EVENT, true, false);
            if (lightning != null) {
                lightning.setVisualOnly(true);
                level.addFreshEntity(lightning);
            }
        }

        // Comment removed: encoding was corrupted.
        for (int i = 0; i < 100; i++) {
            level.sendParticles(ParticleTypes.ELECTRIC_SPARK,
                bossPos.getX() + (RANDOM.nextDouble() - 0.5) * 3,
                bossPos.getY() + RANDOM.nextDouble() * 3,
                bossPos.getZ() + (RANDOM.nextDouble() - 0.5) * 3,
                1, 0, 0, 0, 0.2);
        }

        level.playSound(null, bossPos, SoundEvents.LIGHTNING_BOLT_THUNDER, SoundSource.HOSTILE, 2.0f, 1.0f);
        level.players().forEach(p -> com.yichede.yichederrpg.platform.RpgPlayerBridge.sendClientMessage(p, Component.translatable("message.yichederrpg.boss_phase_changed"), true));

    }

    private static void triggerPhase3(Mob boss, ServerLevel level) {
        BlockPos bossPos = boss.blockPosition();
        
        // Comment removed: encoding was corrupted.
        RpgDamageBridge.addEffect(boss, new MobEffectInstance(MobEffects.STRENGTH, 400, 1));
        RpgDamageBridge.addEffect(boss, new MobEffectInstance(MobEffects.REGENERATION, 100, 0));

        // Comment removed: encoding was corrupted.
        com.yichede.yichederrpg.effect.BossVisuals.impact(boss, "rift_wither", boss.position(), boss.position(), 15);

        RiftGuardianTelegraphManager.queueFinalPhaseBurst(level, boss);

        level.playSound(null, bossPos, SoundEvents.ENDER_DRAGON_GROWL, SoundSource.HOSTILE, 3.0f, 0.5f);
        level.players().forEach(p -> com.yichede.yichederrpg.platform.RpgPlayerBridge.sendClientMessage(p, Component.translatable("message.yichederrpg.boss_final_phase"), true));

    }
}
