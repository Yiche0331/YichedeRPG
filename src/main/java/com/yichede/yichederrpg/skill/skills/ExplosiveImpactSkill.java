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

import java.util.List;

public class ExplosiveImpactSkill extends PassiveSkill {

    private static final double AOE_RADIUS = 3.0;

    public ExplosiveImpactSkill() {
        super(
            Identifier.fromNamespaceAndPath(YiCheDeRPG.MOD_ID, "explosive_impact"),
            Component.translatable("skill.yichederrpg.explosive_impact"),
            Rarity.EPIC,
            5,
            PassiveTriggerType.ON_PROJECTILE_HIT
        );
    }

    @Override
    public int getManaCost(int level) {
        return 18;
    }

    @Override
    public int getCooldown(int level) {
        // Comment removed: encoding was corrupted.
        return Math.max(20, 60 - (level - 1) * 8);
    }

    @Override
    public Component getDescription(int level) {
        int chance = level * 6;
        int aoeDmg = 25 + level * 6;
        double cooldown = getCooldown(level) / 20.0;
        return Component.translatable("skill_desc.yichederrpg.explosive_impact", chance, aoeDmg,
                String.format("%.1f", cooldown));

    }

    @Override
    public boolean canCast(Player player, int level) {
        // Comment removed: encoding was corrupted.
        float chance = level * 0.06f;
        return player.getRandom().nextFloat() < chance;
    }

    @Override
    public void onPassiveTrigger(Player player, int level, PassiveTriggerContext context) {
        LivingEntity target = context.target();
        if (target == null || player.level().isClientSide()) return;

        ServerLevel serverLevel = (ServerLevel) player.level();
        float magicAttack = SkillCastContext.create(player, level)
                .map(SkillCastContext::magicAttack)
                .orElse(0.0D)
                .floatValue();
        
        // Comment removed: encoding was corrupted.
        float aoeDamagePercent = 0.25f + (level * 0.06f);
        float aoeDamage = context.damage() * aoeDamagePercent + magicAttack * 0.12f;
        
        // Comment removed: encoding was corrupted.
        List<LivingEntity> nearbyEntities = SpellArea.livingTargets(serverLevel, player, target.position(), AOE_RADIUS, AOE_RADIUS);
        
        for (LivingEntity entity : nearbyEntities) {
            if (entity == target) {
                continue;
            }
            // Comment removed: encoding was corrupted.
            double distance = entity.distanceTo(target);
            float distanceFactor = (float) Math.max(0.3, 1.0 - (distance / AOE_RADIUS));
            float damage = aoeDamage * distanceFactor;
            float cappedDamage = Math.min(damage, (float) entity.getMaxHealth() * 0.12f);
            SpellDamage.magic(serverLevel, player, entity, Math.max(1.0f, cappedDamage));
        }
        
        // Comment removed: encoding was corrupted.
        SkillVisualEffects.play(serverLevel, SkillVisualEffects.EXPLOSIVE_IMPACT,
                target.position().add(0.0D, target.getBbHeight() * 0.5D, 0.0D),
                AOE_RADIUS, level, 0);
        
        // Comment removed: encoding was corrupted.
        serverLevel.playSound(null, target.getX(), target.getY(), target.getZ(),
            SoundEvents.GENERIC_EXPLODE.value(), SoundSource.PLAYERS, 0.8f, 1.2f);

        if (YiCheDeRPG.LOGGER.isDebugEnabled()) {
            YiCheDeRPG.LOGGER.debug("[Explosive Impact] Lv{}: hit {} nearby entities, aoeDamage={}",
                level, nearbyEntities.size(), aoeDamage);
        }
    }
}
