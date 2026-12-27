package com.yichede.yichederrpg.skill.skills;

import com.yichede.yichederrpg.YiCheDeRPG;
import com.yichede.yichederrpg.api.Rarity;
import com.yichede.yichederrpg.api.skill.PassiveTriggerContext;
import com.yichede.yichederrpg.skill.PassiveSkill;
import com.yichede.yichederrpg.skill.SkillCastContext;
import com.yichede.yichederrpg.skill.SkillVisualEffects;
import com.yichede.yichederrpg.skill.SpellArea;
import com.yichede.yichederrpg.skill.SpellDamage;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

import java.util.List;

public class ThunderStrikeSkill extends PassiveSkill {

    public ThunderStrikeSkill() {
        super(
            Identifier.fromNamespaceAndPath(YiCheDeRPG.MOD_ID, "thunder_strike"),
            Component.translatable("skill.yichederrpg.thunder_strike"),
            Rarity.EPIC,
            10,
            PassiveTriggerType.ON_ATTACK
        );
    }

    @Override
    public int getManaCost(int level) {
        return 15;
    }

    @Override
    public int getCooldown(int level) {
        return Math.max(40, 100 - level * 6);
    }

    @Override
    public Component getDescription(int level) {
        int triggerChance = (int)(15 + level * 2);
        int chainTargets = 2 + level / 3;
        double cooldownSec = getCooldown(level) / 20.0;
        return Component.translatable("skill_desc.yichederrpg.thunder_strike", triggerChance, chainTargets,
                String.format("%.1f", cooldownSec));
    }

    @Override
    public boolean canCast(Player player, int level) {
        // Comment removed: encoding was corrupted.
        float baseChance = 0.15f;
        float levelBonus = level * 0.02f;
        float finalChance = baseChance + levelBonus;
        
        return player.getRandom().nextFloat() < finalChance;
    }

    @Override
    public void onPassiveTrigger(Player player, int level, PassiveTriggerContext context) {
        LivingEntity target = context.target();
        if (target == null || player.level().isClientSide()) return;

        ServerLevel serverLevel = (ServerLevel) player.level();
        
        // Comment removed: encoding was corrupted.
        int maxChains = 2 + level / 3;
        double chainRange = 8.0; // Chain search radius.
        float magicAttack = SkillCastContext.create(player, level)
                .map(SkillCastContext::magicAttack)
                .orElse(0.0D)
                .floatValue();
        double baseDamage = 2.5 + level * 0.7 + magicAttack * 0.60;
        
        LivingEntity currentTarget = target;
        
        for (int chain = 0; chain < maxChains && currentTarget != null; chain++) {
            // Comment removed: encoding was corrupted.
            float damage = (float)(baseDamage * Math.pow(0.82, chain)); // Each chain loses 18% damage.
            float cappedDamage = Math.min(damage, (float) currentTarget.getMaxHealth() * 0.12f);
            SpellDamage.magic(serverLevel, player, currentTarget, Math.max(1.0f, cappedDamage));
            
            // Comment removed: encoding was corrupted.
            renderStrikeImpact(serverLevel, currentTarget, chain);
            
            // Comment removed: encoding was corrupted.
            LivingEntity nextTarget = findNearestEnemy(serverLevel, currentTarget, player, chainRange);
            
            // Comment removed: encoding was corrupted.
            if (nextTarget != null) {
                createLightningEffect(
                    serverLevel,
                    currentTarget.getEyePosition(),
                    nextTarget.getEyePosition()
                );
            }
            
            currentTarget = nextTarget;
        }
        
        // Comment removed: encoding was corrupted.
        serverLevel.playSound(null, target.getX(), target.getY(), target.getZ(),
            SoundEvents.LIGHTNING_BOLT_THUNDER, SoundSource.PLAYERS, 0.8f, 1.0f);
    }
    
    private LivingEntity findNearestEnemy(ServerLevel level, LivingEntity from, Player player, double range) {
        List<LivingEntity> nearbyEntities = SpellArea.livingTargets(level, player, from.position(), range, range);
        
        if (nearbyEntities.isEmpty()) return null;
        
        LivingEntity nearest = null;
        double nearestDistance = Double.MAX_VALUE;
        
        for (LivingEntity entity : nearbyEntities) {
            if (entity == from) {
                continue;
            }
            double distance = entity.distanceToSqr(from);
            if (distance < nearestDistance) {
                nearestDistance = distance;
                nearest = entity;
            }
        }
        
        return nearest;
    }

    private void renderStrikeImpact(ServerLevel level, LivingEntity target, int chainIndex) {
        Vec3 pos = target.getEyePosition();

        SkillVisualEffects.play(level, SkillVisualEffects.THUNDER_CHAIN_HIT, pos, 1.0D, chainIndex, 0);

        float pitch = 1.15f + chainIndex * 0.05f;
        level.playSound(
            null,
            target.getX(), target.getY(), target.getZ(),
            SoundEvents.TRIDENT_THUNDER,
            SoundSource.PLAYERS,
            0.60f,
            pitch
        );
    }
    
    private void createLightningEffect(ServerLevel level, Vec3 from, Vec3 to) {
        SkillVisualEffects.playLine(level, SkillVisualEffects.THUNDER_CHAIN_ARC, from, to, 1.0D);
    }
}
