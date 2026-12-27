package com.yichede.yichederrpg.skill.skills;

import com.yichede.yichederrpg.YiCheDeRPG;
import com.yichede.yichederrpg.api.Rarity;
import com.yichede.yichederrpg.accessory.EquippedWeaponHelper;
import com.yichede.yichederrpg.api.skill.PassiveTriggerContext;
import com.yichede.yichederrpg.skill.PassiveSkill;
import net.minecraft.tags.ItemTags;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.MaceItem;
import net.minecraft.world.item.TridentItem;
import net.minecraft.world.phys.Vec3;

public class BladeStormPassiveSkill extends PassiveSkill {

    public BladeStormPassiveSkill() {
        super(
            Identifier.fromNamespaceAndPath(YiCheDeRPG.MOD_ID, "blade_storm"),
            Component.translatable("skill.yichederrpg.blade_storm"),
            Rarity.RARE,
            15,
            PassiveTriggerType.ON_ATTACK
        );
    }

    @Override
    public int getStaminaCost(int level) {
        return 15;
    }

    @Override
    public int getCooldown(int level) {
        // Level 1: 86 ticks (4.3 seconds).
        // Level 10: 46 ticks (2.3 seconds).
        // Level 15: 26 ticks (1.3 seconds).
        return Math.max(26, 90 - level * 4);
    }

    @Override
    public Component getDescription(int level) {
        // Comment removed: encoding was corrupted.
        double triggerChance = 15.0 + level * 1.5;
        // Damage formula: 2.5 + level * 0.4 + PATK * 0.35.
        double damage = 2.5 + level * 0.4;
        // Tooltip cooldown value.
        double cooldownSec = getCooldown(level) / 20.0;
        return Component.translatable("skill_desc.yichederrpg.blade_storm", String.format("%.1f", triggerChance),
                String.format("%.1f", damage), String.format("%.1f", cooldownSec));
    }

    @Override
    public boolean canCast(Player player, int level) {
        // Comment removed: encoding was corrupted.
        if (!isBladeStormWeapon(EquippedWeaponHelper.getPrimaryWeapon(player))) {
            return false;
        }
        
        // Comment removed: encoding was corrupted.
        // Level 1: 16.5%, level 10: 30%, level 15: 37.5%.
        float baseChance = 0.15f;
        float levelBonus = level * 0.015f;
        float finalChance = baseChance + levelBonus;
        
        float roll = player.getRandom().nextFloat();
        boolean result = roll < finalChance;
        if (YiCheDeRPG.LOGGER.isDebugEnabled()) {
            YiCheDeRPG.LOGGER.debug("[Blade Storm] trigger chance {:.0f}% (roll: {:.2f}, threshold: {:.2f})",
                finalChance * 100, roll, finalChance);
        }
        
        return result;
    }

    private boolean isBladeStormWeapon(ItemStack stack) {
        if (stack.isEmpty()) {
            return false;
        }

        if (stack.is(ItemTags.SWORDS) || stack.is(ItemTags.SPEARS) || stack.is(ItemTags.AXES)) {
            return true;
        }

        return stack.getItem() instanceof TridentItem
                || stack.getItem() instanceof MaceItem;
    }

    @Override
    public void onPassiveTrigger(Player player, int level, PassiveTriggerContext context) {
        LivingEntity target = context.target();
        if (target == null || player.level().isClientSide()) return;

        ServerLevel serverLevel = (ServerLevel) player.level();
        float physicalAttack = (float) WarriorSkillHelper.physicalAttack(player);
        
        // Comment removed: encoding was corrupted.
        double perSwordDamage = Math.max(1.0, 2.5 + level * 0.4 + physicalAttack * 0.35);
        
        // Comment removed: encoding was corrupted.
        int swordCount = 5 + level;
        Vec3 targetPos = target.getEyePosition();
        double targetHeightOffset = Math.max(1.6, target.getBbHeight() + 1.2);
        
        for (int i = 0; i < swordCount; i++) {
            double angle = (2 * Math.PI * i) / swordCount;
            double offsetX = Math.cos(angle) * 0.3;
            double offsetZ = Math.sin(angle) * 0.3;
            
            // Comment removed: encoding was corrupted.
            Vec3 spawnPos = new Vec3(
                targetPos.x + offsetX,
                targetPos.y + targetHeightOffset,
                targetPos.z + offsetZ
            );
            
            // Comment removed: encoding was corrupted.
            double speed = 2.5 + level * 0.2;
            
            // Comment removed: encoding was corrupted.
            int maxTicks = 50 + level * 3;
            int delayTicks = i;
            BladeStormProjectile projectile = new BladeStormProjectile(
                serverLevel,
                spawnPos.x, spawnPos.y, spawnPos.z,
                player,
                target,
                level,
                perSwordDamage,
                maxTicks,
                speed,
                delayTicks
            );
            
            // Comment removed: encoding was corrupted.
            projectile.setDeltaMovement(Vec3.ZERO);
            
            // Spawn the orbiting projectile.
            serverLevel.addFreshEntity(projectile);
        }
        
        // Comment removed: encoding was corrupted.
        serverLevel.playSound(null, target.getX(), target.getY(), target.getZ(),
            SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.PLAYERS, 1.0f, 0.9f);
    }
}
