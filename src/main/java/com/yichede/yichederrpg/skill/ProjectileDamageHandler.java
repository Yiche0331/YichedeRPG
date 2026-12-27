package com.yichede.yichederrpg.skill;

import com.yichede.yichederrpg.YiCheDeRPG;
import com.yichede.yichederrpg.alchemy.AlchemyEffectManager;
import com.yichede.yichederrpg.api.RPGSystemAPI;
import com.yichede.yichederrpg.api.skill.ISkillAPI;
import com.yichede.yichederrpg.api.skill.PassiveTriggerContext;
import com.yichede.yichederrpg.api.skill.Skill;
import com.yichede.yichederrpg.accessory.AccessoryEffectHelper;
import com.yichede.yichederrpg.attribute.AttributeTypes;
import com.yichede.yichederrpg.config.RPGConfig;
import com.yichede.yichederrpg.firearm.entity.FirearmBulletEntity;
import com.yichede.yichederrpg.firearm.skill.SpiritGunnerSkillHooks;
import com.yichede.yichederrpg.item.MetalArrowItem;
import com.yichede.yichederrpg.platform.RpgRegistryBridge;
import com.yichede.yichederrpg.skilltree.SkillTreeRules;
import com.yichede.yichederrpg.skilltree.SkillTreeRuntimeContext;
import com.yichede.yichederrpg.skill.rune.SkillRuneVariantEffects;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public class ProjectileDamageHandler {
    
    private final ISkillAPI api;
    private final Map<UUID, Long> lastSkillSyncTickMap = new HashMap<>();
    private final Map<UUID, Long> lastProjectileCombatTickMap = new HashMap<>();
    
    private static final double INT_PROJECTILE_BONUS_PER_POINT = 0.03;
    private static final double PHYSICAL_ATTACK_PROJECTILE_ADD_RATIO = 0.10;
    
    private static final double HITSCAN_MIN_DISTANCE = 4.0;
    private static final long SKILL_SYNC_MIN_INTERVAL = 5L;
    private static final long COMBAT_IDLE_CLEANUP_TICKS = 20L * 8; // 8 ??
    private static final String PRECISION_SHOT_SKILL_ID = "yichederrpg:precision_shot";
    private static final String PIERCING_SHOT_SKILL_ID = "yichederrpg:piercing_shot";
    
    public ProjectileDamageHandler(ISkillAPI api) {
        this.api = api;
    }
    
    @SubscribeEvent(priority = EventPriority.HIGH)
    public void onProjectileDamage(LivingIncomingDamageEvent event) {
        if (!(event.getEntity() instanceof LivingEntity target)) return;
        final boolean debugEnabled = YiCheDeRPG.LOGGER.isDebugEnabled();
        
        DamageSource source = event.getSource();
        var directEntity = source.getDirectEntity();
        var sourceEntity = source.getEntity();
        
        // Comment removed: encoding was corrupted.
        if (!(sourceEntity instanceof Player player)) return;
        if (player.level().isClientSide()) return;
        lastProjectileCombatTickMap.put(player.getUUID(), player.level().getGameTime());
        
        // Comment removed: encoding was corrupted.
        RangedType rangedType = classifyRangedAttack(source, player, target);
        if (rangedType == RangedType.NOT_RANGED) return;
        
        if (debugEnabled) {
            YiCheDeRPG.LOGGER.debug("[Projectile Damage] rangedType={}, source={}, directEntity={}",
                rangedType,
                sourceEntity.getClass().getSimpleName(),
                directEntity != null ? directEntity.getClass().getSimpleName() : "null");
        }
        
        float originalDamage = event.getAmount();
        float modifiedDamage = originalDamage;
        // Gun growth is budgeted per trigger, then divided among pellets. Other projectiles retain their rules.
        float firearmGrowth = directEntity instanceof FirearmBulletEntity bullet ? bullet.growthMultiplier() : 1.0F;
        
        // Comment removed: encoding was corrupted.
        var attributeAPI = RPGSystemAPI.getAttributeAPI();
        if (attributeAPI.isPresent()) {
            double intelligence = attributeAPI.get().getAttribute(player, AttributeTypes.INTELLIGENCE);
            if (intelligence > 0) {
                double intBonus = 1.0 + (intelligence * INT_PROJECTILE_BONUS_PER_POINT);
                modifiedDamage = directEntity instanceof FirearmBulletEntity
                        ? modifiedDamage + (float) (6.0 * intelligence * INT_PROJECTILE_BONUS_PER_POINT * firearmGrowth)
                        : (float) (modifiedDamage * intBonus);
                
                if (debugEnabled) {
                    YiCheDeRPG.LOGGER.debug("[Projectile Damage] INT bonus: intelligence={}, damage {} -> {} (multiplier={})",
                        (int)intelligence, originalDamage, modifiedDamage, intBonus);
                }
            }

            double physicalAttack = attributeAPI.get().getAttribute(player, AttributeTypes.PHYSICAL_ATTACK);
            if (physicalAttack > 0) {
                float physicalAdd = (float) (physicalAttack * PHYSICAL_ATTACK_PROJECTILE_ADD_RATIO * firearmGrowth);
                modifiedDamage += physicalAdd;

                if (debugEnabled) {
                    YiCheDeRPG.LOGGER.debug("[Projectile Damage] physical attack bonus: attack={}, flatBonus={}", (int) physicalAttack, physicalAdd);
                }
            }
        }

        double accessoryRangedBonusPercent = AccessoryEffectHelper.getBowDamageBonusPercent(player);
        if (accessoryRangedBonusPercent > 0) {
            double accessoryMultiplier = 1.0 + (accessoryRangedBonusPercent / 100.0);
            float beforeAccessory = modifiedDamage;
            modifiedDamage = (float) (modifiedDamage * accessoryMultiplier);

            if (debugEnabled) {
                YiCheDeRPG.LOGGER.debug("[Projectile Damage] accessory percent bonus: +{}%, damage {} -> {}", accessoryRangedBonusPercent, beforeAccessory, modifiedDamage);
            }
        }

        double accessoryRangedFlat = AccessoryEffectHelper.getRangedDamageFlatBonus(player);
        if (accessoryRangedFlat > 0) {
            float beforeAccessoryFlat = modifiedDamage;
            modifiedDamage += (float) accessoryRangedFlat * firearmGrowth;
            if (debugEnabled) {
                YiCheDeRPG.LOGGER.debug("[Projectile Damage] accessory flat bonus: +{}, damage {} -> {}", accessoryRangedFlat, beforeAccessoryFlat, modifiedDamage);
            }
        }

        double metalArrowBonus = getMetalArrowBonus(directEntity);
        if (metalArrowBonus > 0) {
            modifiedDamage += (float) metalArrowBonus;
            if (debugEnabled) {
                YiCheDeRPG.LOGGER.debug("[Projectile Damage] metal arrow bonus: +{}", metalArrowBonus);
            }
        }

        if (directEntity instanceof FirearmBulletEntity bullet) {
            float beforeFirearmSkills = modifiedDamage;
            modifiedDamage = SpiritGunnerSkillHooks.modifyBulletDamage(api, player, bullet, target, modifiedDamage);
            if (debugEnabled && Float.compare(beforeFirearmSkills, modifiedDamage) != 0) {
                YiCheDeRPG.LOGGER.debug("[Projectile Damage] spirit gunner bonus: {} -> {}", beforeFirearmSkills, modifiedDamage);
            }
        }
        
        // Comment removed: encoding was corrupted.
        if (api instanceof SkillAPIImpl apiImpl) {
            List<Skill> equippedSkills = apiImpl.getEquippedSkillObjects(player);
            var resourceAPI = RPGSystemAPI.getResourceAPI();
            for (Skill skill : equippedSkills) {
                String skillId = skill.getStringId();
                int level = api.getSkillLevel(player, skillId);
                if (level > 0) {
                    int manaCost = SkillTreeRules.adjustCost(player, skillId, Math.max(0, skill.getManaCost(level)));
                    int staminaCost = SkillTreeRules.adjustCost(player, skillId, Math.max(0, skill.getStaminaCost(level)));
                    manaCost = AlchemyEffectManager.adjustSkillCost(player, manaCost);
                    staminaCost = AlchemyEffectManager.adjustSkillCost(player, staminaCost);
                    if (resourceAPI.isEmpty() && (manaCost > 0 || staminaCost > 0)) {
                        continue;
                    }
                    if (manaCost > 0 && !resourceAPI.get().hasMana(player, manaCost)) {
                        continue;
                    }
                    if (staminaCost > 0 && !resourceAPI.get().hasStamina(player, staminaCost)) {
                        continue;
                    }
                    float beforeSkill = modifiedDamage;
                    float skillInputDamage = beforeSkill;
                    float afterSkill = SkillTreeRuntimeContext.withSkill(player, skillId,
                            () -> skill.modifyOutgoingProjectileDamage(player, level, skillInputDamage, target));
                    afterSkill = SkillTreeRules.adjustBonusDamage(player, skillId, beforeSkill, afterSkill);
                    if (Float.compare(afterSkill, beforeSkill) != 0) {
                        final int finalManaCost = manaCost;
                        final int finalStaminaCost = staminaCost;
                        if (finalManaCost > 0) {
                            resourceAPI.ifPresent(api -> api.consumeMana(player, finalManaCost));
                        }
                        if (finalStaminaCost > 0) {
                            resourceAPI.ifPresent(api -> api.consumeStamina(player, finalStaminaCost));
                        }
                        modifiedDamage = afterSkill;
                        SkillUsageHelper.recordTrigger(player, skillId);
                        playProjectileDamageEffect(player, target, skillId, level);
                        SkillRuneVariantEffects.afterProjectileDamageModifier(player, skillId, level, target);
                    }
                }
            }
        }
        
        // Comment removed: encoding was corrupted.
        if (modifiedDamage != originalDamage) {
            event.setAmount(modifiedDamage);
            if (debugEnabled) {
                YiCheDeRPG.LOGGER.debug("[Projectile Damage] final damage changed: {} -> {}", originalDamage, modifiedDamage);
            }
        }
        
        // Comment removed: encoding was corrupted.
        triggerProjectilePassives(player, target, modifiedDamage, event);
    }
    
    private RangedType classifyRangedAttack(DamageSource source, Player player, LivingEntity target) {
        var directEntity = source.getDirectEntity();
        
        // Comment removed: encoding was corrupted.
        if (directEntity instanceof Projectile) {
            return RangedType.PROJECTILE_ENTITY;
        }
        
        // Comment removed: encoding was corrupted.
        // Comment removed: encoding was corrupted.
        if (source.is(DamageTypeTags.IS_PROJECTILE)) {
            return RangedType.DAMAGE_TAG;
        }

        if (source.is(DamageTypes.MAGIC)) {
            return RangedType.NOT_RANGED;
        }

        if (isExternalRangedWeapon(player.getMainHandItem()) || isExternalRangedWeapon(player.getOffhandItem())) {
            return RangedType.HITSCAN;
        }
        
        // Comment removed: encoding was corrupted.
        // Comment removed: encoding was corrupted.
        // Comment removed: encoding was corrupted.
        if (directEntity == player) {
            return RangedType.NOT_RANGED;
        }
        
        // Comment removed: encoding was corrupted.
        // Comment removed: encoding was corrupted.
        if (directEntity != null && directEntity != player && source.getEntity() == player) {
            // Comment removed: encoding was corrupted.
            double distance = player.distanceTo(target);
            if (distance > HITSCAN_MIN_DISTANCE) {
                return RangedType.CUSTOM_ENTITY;
            }
        }
        
        return RangedType.NOT_RANGED;
    }

    private boolean isExternalRangedWeapon(ItemStack stack) {
        if (stack.isEmpty()) {
            return false;
        }
        Identifier id = RpgRegistryBridge.itemId(stack.getItem());
        if (id == null) {
            return false;
        }
        String namespace = id.getNamespace().toLowerCase(java.util.Locale.ROOT);
        String path = id.getPath().toLowerCase(java.util.Locale.ROOT);

        if (containsConfigured(namespace, RPGConfig.INSTANCE.externalRangedWeaponNamespaces.get())) {
            return true;
        }
        return containsConfigured(path, RPGConfig.INSTANCE.externalRangedWeaponKeywords.get());
    }

    private double getMetalArrowBonus(Object directEntity) {
        if (!(directEntity instanceof Projectile projectile)) {
            return 0.0;
        }
        return Math.max(0.0, projectile.getPersistentData().getDoubleOr(MetalArrowItem.ARROW_ATTACK_BONUS_TAG, 0.0D));
    }

    private boolean containsConfigured(String text, List<? extends String> keywords) {
        if (keywords == null || keywords.isEmpty()) {
            return false;
        }
        for (String keyword : keywords) {
            if (keyword != null && text.contains(keyword.trim().toLowerCase(java.util.Locale.ROOT))) {
                return true;
            }
        }
        return false;
    }

    private void playProjectileDamageEffect(Player player, LivingEntity target, String skillId, int level) {
        int effectType = switch (skillId) {
            case PRECISION_SHOT_SKILL_ID -> SkillVisualEffects.PRECISION_SHOT_TRIGGER;
            case PIERCING_SHOT_SKILL_ID -> SkillVisualEffects.PIERCING_SHOT_TRIGGER;
            default -> 0;
        };
        if (effectType == 0 || !(player.level() instanceof ServerLevel serverLevel)) {
            return;
        }

        Vec3 origin = center(player);
        SkillVisualEffects.play(serverLevel, effectType, origin, center(target),
                0.8D, 0.72F + level * 0.05F, 0);
    }

    private static Vec3 center(LivingEntity entity) {
        return entity.position().add(0.0D, entity.getBbHeight() * 0.55D, 0.0D);
    }
    
    private void triggerProjectilePassives(Player player, LivingEntity target, float damage,
                                            LivingIncomingDamageEvent event) {
        if (!(api instanceof SkillAPIImpl apiImpl)) return;
        final boolean debugEnabled = YiCheDeRPG.LOGGER.isDebugEnabled();
        
        List<Skill> equippedSkills = apiImpl.getEquippedSkillObjects(player);
        boolean anyTriggered = false;
        
        for (Skill skill : equippedSkills) {
            if (skill.getPassiveTriggerType() == Skill.PassiveTriggerType.ON_PROJECTILE_HIT) {
                String skillId = skill.getStringId();
                int level = api.getSkillLevel(player, skillId);
                
                if (level > 0 && api.checkAndTrigger(player, skillId)) {
                    try {
                        PassiveTriggerContext ctx = PassiveTriggerContext.onProjectileHit(
                            target, event.getSource(), damage);
                        SkillTreeRuntimeContext.withSkill(player, skillId, () -> {
                            skill.onPassiveTrigger(player, level, ctx);
                            SkillRuneVariantEffects.afterPassiveTrigger(player, skillId, level, ctx);
                            return Boolean.TRUE;
                        });
                        anyTriggered = true;
                        
                        if (debugEnabled) {
                            // localized log message removed
                        }
                    } catch (Exception e) {
                        YiCheDeRPG.LOGGER.error("[Projectile Damage] Failed to trigger skill {}: {}", skillId, e.getMessage(), e);
                    }
                }
            }
        }
        
        // Comment removed: encoding was corrupted.
        if (anyTriggered && player instanceof ServerPlayer serverPlayer) {
            syncSkillData(serverPlayer);
        }
    }

    @SubscribeEvent
    public void onPlayerTick(PlayerTickEvent.Post event) {
        Player player = event.getEntity();
        if (player.level().isClientSide()) return;

        if (player.tickCount % 40 != 0) return;

        UUID playerUUID = player.getUUID();
        long currentTick = player.level().getGameTime();
        long lastCombatTick = lastProjectileCombatTickMap.getOrDefault(playerUUID, Long.MIN_VALUE);
        if (currentTick - lastCombatTick > COMBAT_IDLE_CLEANUP_TICKS) {
            lastProjectileCombatTickMap.remove(playerUUID);
            lastSkillSyncTickMap.remove(playerUUID);
        }
    }

    @SubscribeEvent
    public void onPlayerLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        UUID playerUUID = event.getEntity().getUUID();
        lastProjectileCombatTickMap.remove(playerUUID);
        lastSkillSyncTickMap.remove(playerUUID);
    }
    
    private void syncSkillData(ServerPlayer player) {
        long currentGameTime = player.level().getGameTime();
        UUID playerUUID = player.getUUID();
        long lastSyncTick = lastSkillSyncTickMap.getOrDefault(playerUUID, -SKILL_SYNC_MIN_INTERVAL);
        if (currentGameTime - lastSyncTick < SKILL_SYNC_MIN_INTERVAL) {
            return;
        }
        lastSkillSyncTickMap.put(playerUUID, currentGameTime);

        com.yichede.yichederrpg.network.packet.SyncSkillsPacket.sync(player);
    }
    
    private enum RangedType {
        NOT_RANGED,
        PROJECTILE_ENTITY,
        DAMAGE_TAG,
        HITSCAN,
        CUSTOM_ENTITY
    }
}
