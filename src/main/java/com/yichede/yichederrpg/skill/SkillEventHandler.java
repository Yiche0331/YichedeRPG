package com.yichede.yichederrpg.skill;

import com.yichede.yichederrpg.debug.RpgPerformance;
import com.yichede.yichederrpg.api.RPGSystemAPI;
import com.yichede.yichederrpg.accessory.AccessorySpecialEffectHandler;
import com.yichede.yichederrpg.alchemy.AlchemyEffectManager;
import com.yichede.yichederrpg.accessory.EquippedWeaponHelper;
import com.yichede.yichederrpg.api.skill.ISkillAPI;
import com.yichede.yichederrpg.api.skill.PassiveTriggerContext;
import com.yichede.yichederrpg.api.skill.Skill;
import com.yichede.yichederrpg.api.skill.SkillType;
import com.yichede.yichederrpg.platform.RpgPlayerBridge;
import com.yichede.yichederrpg.skill.rune.SkillRuneHooks;
import com.yichede.yichederrpg.skill.rune.SkillRuneVariantEffects;
import com.yichede.yichederrpg.skill.skills.ElementWingFlightSkill;
import com.yichede.yichederrpg.skill.skills.FlameEnchantSkill;
import com.yichede.yichederrpg.skilltree.SkillTreeRules;
import com.yichede.yichederrpg.skilltree.SkillTreeRuntimeContext;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.player.AttackEntityEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.item.CrossbowItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

public class SkillEventHandler {

    private static final String BLADE_STORM_SKILL_ID = "yichederrpg:blade_storm";
    private static final String ARROW_RAIN_SKILL_ID = "yichederrpg:arrow_rain";
    private static final String REMOVED_BASE_FLIGHT_SKILL_ID = "yichederrpg:flight";
    private static final String SWORD_FLIGHT_SKILL_ID = "yichederrpg:sword_flight";
    private static final String BERSERK_SKILL_ID = "yichederrpg:berserk";
    private static final String BATTLE_FOCUS_SKILL_ID = "yichederrpg:battle_focus";
    private static final String EVASION_SKILL_ID = "yichederrpg:evasion";
    private static final String IRON_WILL_SKILL_ID = "yichederrpg:iron_will";
    private static final String MANA_SHIELD_SKILL_ID = "yichederrpg:mana_shield";
    private static final String INDOMITABLE_WILL_SKILL_ID = "yichederrpg:indomitable_will";
    private static final String FLAME_ENCHANT_SKILL_ID = "yichederrpg:flame_enchant";
    private static final Set<String> MANUAL_ATTACK_PASSIVE_SKILLS = Set.of(
            com.yichede.yichederrpg.skill.skills.AssassinSkillEffectHandler.BACKSTAB_MASTERY_ID,
            com.yichede.yichederrpg.skill.skills.AssassinSkillEffectHandler.BLEEDING_CUT_ID,
            com.yichede.yichederrpg.skill.skills.AssassinSkillEffectHandler.EXECUTION_ID
    );
    private static final Set<String> INCOMING_DAMAGE_ONLY_SKILLS = Set.of(
            EVASION_SKILL_ID,
            IRON_WILL_SKILL_ID,
            MANA_SHIELD_SKILL_ID,
            INDOMITABLE_WILL_SKILL_ID
    );
    
    private final ISkillAPI api;
    private final Map<UUID, AttackTriggerStamp> bladeStormAttackAttempts = new HashMap<>();
    
    public SkillEventHandler(ISkillAPI api) {
        this.api = api;
    }
    
    @SubscribeEvent
    public void onPlayerClone(PlayerEvent.Clone event) {
        if (event.isWasDeath()) {
            SkillContainer oldContainer = RpgPlayerBridge.skills(event.getOriginal());
            SkillContainer newContainer = RpgPlayerBridge.skills(event.getEntity());
            newContainer.copyFrom(oldContainer);
        }
    }

    @SubscribeEvent
    public void onPlayerTick(PlayerTickEvent.Post event) {
        Player player = event.getEntity();
        if (player.level().isClientSide()) return;

        try (var timing = RpgPerformance.SKILLS.sample()) {
            migrateMisplacedEquippedSkills(player);

            List<String> equipped = singleExclusiveFlightPassiveView(api.getEquippedPassiveSkills(player));
            updateFlightAbility(player, equipped);
            for (String skillId : equipped) {
                if (skillId.isEmpty()) continue;

                api.getSkill(skillId).ifPresent(skill -> {
                    if (skill.getPassiveTriggerType() == Skill.PassiveTriggerType.CONTINUOUS) {
                        int level = api.getSkillLevel(player, skillId);
                        if (level > 0 && api.checkAndTrigger(player, skillId)) {
                            runWithSkillTreeContext(player, skillId, () -> skill.onPassiveTick(player, level));
                            SkillRuneVariantEffects.afterPassiveTick(player, skillId, level);
                        }
                    }
                });
            }

            SkillUsageHelper.flushPendingSync(player);
        }
    }

    @SubscribeEvent
    public void onLivingIncomingDamage(net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent event) {
        // 1. 處理攻擊者 (ON_ATTACK, 狂暴加成)
        if (event.getSource().getEntity() instanceof Player player) {
            float originalDamage = event.getAmount();
            float modifiedDamage = originalDamage;

            // 狂暴特殊處理
            int berserkLevel = api.getSkillLevel(player, BERSERK_SKILL_ID);
            if (berserkLevel > 0 && isEquipped(player, BERSERK_SKILL_ID)) {
                var skill = api.getSkill(BERSERK_SKILL_ID);
                if (skill.isPresent() && skill.get() instanceof com.yichede.yichederrpg.skill.skills.BerserkSkill berserk) {
                    if (hasSkillResources(player, skill.get(), berserkLevel)) {
                        float before = modifiedDamage;
                        modifiedDamage *= berserk.getDamageMultiplier(player, berserkLevel);
                        modifiedDamage = SkillTreeRules.adjustBonusDamage(player, BERSERK_SKILL_ID, before, modifiedDamage);
                        if (spendSkillResourcesIfChanged(player, skill.get(), berserkLevel, before, modifiedDamage)) {
                            SkillUsageHelper.recordTrigger(player, BERSERK_SKILL_ID);
                            playPassiveDamageEffect(player, event.getEntity(), SkillVisualEffects.BERSERK_SURGE,
                                    0.9D, 0.78F + berserkLevel * 0.06F);
                            SkillRuneVariantEffects.afterPassiveTrigger(player, BERSERK_SKILL_ID, berserkLevel,
                                    PassiveTriggerContext.onAttack(event.getEntity(), modifiedDamage, false));
                        }
                    }
                }
            }

            int battleFocusLevel = api.getSkillLevel(player, BATTLE_FOCUS_SKILL_ID);
            if (battleFocusLevel > 0 && isEquipped(player, BATTLE_FOCUS_SKILL_ID)) {
                var skill = api.getSkill(BATTLE_FOCUS_SKILL_ID);
                if (skill.isPresent() && hasSkillResources(player, skill.get(), battleFocusLevel)) {
                    com.yichede.yichederrpg.skill.skills.BattleFocusSkill.recordCombat(player, battleFocusLevel);
                    float before = modifiedDamage;
                    modifiedDamage *= com.yichede.yichederrpg.skill.skills.BattleFocusSkill.getDamageMultiplier(player, battleFocusLevel);
                    modifiedDamage = SkillTreeRules.adjustBonusDamage(player, BATTLE_FOCUS_SKILL_ID, before, modifiedDamage);
                    if (spendSkillResourcesIfChanged(player, skill.get(), battleFocusLevel, before, modifiedDamage)) {
                        SkillUsageHelper.recordTrigger(player, BATTLE_FOCUS_SKILL_ID);
                        playPassiveDamageEffect(player, event.getEntity(), SkillVisualEffects.BATTLE_FOCUS_STACK,
                                0.85D, 0.75F + battleFocusLevel * 0.05F);
                        SkillRuneVariantEffects.afterPassiveTrigger(player, BATTLE_FOCUS_SKILL_ID, battleFocusLevel,
                                PassiveTriggerContext.onAttack(event.getEntity(), modifiedDamage, false));
                    }
                }
            }

            if (modifiedDamage != originalDamage) {
                event.setAmount(modifiedDamage);
            }
        }

        // 2. 處理受傷者 (ON_HURT, 法力護盾, 不滅之志)
        if (event.getEntity() instanceof Player player) {
            if (event.getSource().is(DamageTypes.FELL_OUT_OF_WORLD)) {
                return;
            }
            float currentDamage = event.getAmount();

            LivingEntity attacker = event.getSource().getEntity() instanceof LivingEntity le ? le : null;

            int evasionLevel = api.getSkillLevel(player, EVASION_SKILL_ID);
            if (evasionLevel > 0 && isEquipped(player, EVASION_SKILL_ID) && api.checkAndTrigger(player, EVASION_SKILL_ID)) {
                float avoidedDamage = currentDamage;
                api.getSkill(EVASION_SKILL_ID).ifPresent(skill ->
                        runWithSkillTreeContext(player, EVASION_SKILL_ID,
                                () -> skill.onPassiveTrigger(player, evasionLevel,
                                        PassiveTriggerContext.onEvasion(attacker, avoidedDamage))));
                SkillRuneVariantEffects.afterPassiveTrigger(player, EVASION_SKILL_ID, evasionLevel,
                        PassiveTriggerContext.onEvasion(attacker, avoidedDamage));
                event.setAmount(0);
                return;
            }

            int ironWillLevel = api.getSkillLevel(player, IRON_WILL_SKILL_ID);
            if (ironWillLevel > 0 && isEquipped(player, IRON_WILL_SKILL_ID) && api.checkAndTrigger(player, IRON_WILL_SKILL_ID)) {
                var skill = api.getSkill(IRON_WILL_SKILL_ID);
                if (skill.isPresent() && skill.get() instanceof com.yichede.yichederrpg.skill.skills.IronWillSkill ironWill) {
                    float reducedDamage = ironWill.reduceDamage(currentDamage, ironWillLevel);
                    float damageBeforeIronWill = currentDamage;
                    runWithSkillTreeContext(player, IRON_WILL_SKILL_ID,
                            () -> skill.get().onPassiveTrigger(player, ironWillLevel,
                                    PassiveTriggerContext.onHurt(attacker, event.getSource(), damageBeforeIronWill)));
                    SkillRuneVariantEffects.afterPassiveTrigger(player, IRON_WILL_SKILL_ID, ironWillLevel,
                            PassiveTriggerContext.onHurt(attacker, event.getSource(), damageBeforeIronWill));
                    currentDamage = reducedDamage;
                    event.setAmount(currentDamage);
                }
            }
            
            // 法力護盾處理
            int shieldLevel = api.getSkillLevel(player, MANA_SHIELD_SKILL_ID);
            if (shieldLevel > 0 && isEquipped(player, MANA_SHIELD_SKILL_ID)) {
                var skill = api.getSkill(MANA_SHIELD_SKILL_ID);
                if (skill.isPresent() && skill.get() instanceof com.yichede.yichederrpg.skill.skills.ManaShieldSkill shield) {
                    float beforeShield = currentDamage;
                    currentDamage = shield.absorbDamage(player, shieldLevel, currentDamage);
                    if (currentDamage < beforeShield) {
                        SkillUsageHelper.recordTrigger(player, MANA_SHIELD_SKILL_ID);
                        SkillRuneVariantEffects.afterPassiveTrigger(player, MANA_SHIELD_SKILL_ID, shieldLevel,
                                PassiveTriggerContext.onHurt(attacker, event.getSource(), beforeShield));
                    }
                    event.setAmount(currentDamage);
                }
            }

            // 不滅之志處理 (檢查是否致死)
            if (currentDamage >= player.getHealth()) {
                int willLevel = api.getSkillLevel(player, INDOMITABLE_WILL_SKILL_ID);
                if (willLevel > 0 && isEquipped(player, INDOMITABLE_WILL_SKILL_ID) && api.checkAndTrigger(player, INDOMITABLE_WILL_SKILL_ID)) {
                    var skill = api.getSkill(INDOMITABLE_WILL_SKILL_ID);
                    if (skill.isPresent() && skill.get() instanceof com.yichede.yichederrpg.skill.skills.IndomitableWillSkill will) {
                        runWithSkillTreeContext(player, INDOMITABLE_WILL_SKILL_ID,
                                () -> will.onPassiveTrigger(player, willLevel, null));
                        SkillRuneVariantEffects.afterPassiveTrigger(player, INDOMITABLE_WILL_SKILL_ID, willLevel,
                                PassiveTriggerContext.onHurt(attacker, event.getSource(), currentDamage));
                        event.setAmount(0); // 抵消這次傷害
                    }
                }
            }
        }
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public void onAttackEntity(AttackEntityEvent event) {
        Player player = event.getEntity();
        if (player.level().isClientSide()
                || event.isCanceled()
                || !(event.getTarget() instanceof LivingEntity target)
                || !isEquipped(player, BLADE_STORM_SKILL_ID)) {
            return;
        }

        markBladeStormAttackAttempt(player, target);
        triggerPassiveSkill(player, target, 0.0f, Skill.PassiveTriggerType.ON_ATTACK, BLADE_STORM_SKILL_ID, null);
    }

    @SubscribeEvent
    public void onLivingDamage(LivingDamageEvent.Post event) {
        if (FlameEnchantSkill.isApplyingBonusDamage()) {
            return;
        }

        if (event.getSource().getEntity() instanceof Player player) {
            triggerPassives(player, event.getEntity(), event.getHealthDamage(), Skill.PassiveTriggerType.ON_ATTACK, event);
        }

        if (event.getEntity() instanceof Player player) {
            if (event.getSource().is(DamageTypes.FELL_OUT_OF_WORLD)) {
                return;
            }
            LivingEntity attacker = event.getSource().getEntity() instanceof LivingEntity le ? le : null;
            triggerPassives(player, attacker, event.getHealthDamage(), Skill.PassiveTriggerType.ON_HURT, event);
        }
    }

    @SubscribeEvent
    public void onLivingDeath(LivingDeathEvent event) {
        if (event.getSource().getEntity() instanceof Player player) {
            triggerPassives(player, event.getEntity(), 0, Skill.PassiveTriggerType.ON_KILL, event);
        }
    }

    @SubscribeEvent
    public void onPlayerLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        SkillUsageHelper.clear(event.getEntity());
        if (event.getEntity() instanceof net.minecraft.server.level.ServerPlayer player) {
            ElementWingFlightSkill.clear(player);
        }
    }

    private void triggerPassives(Player player, LivingEntity target, float damage, Skill.PassiveTriggerType type, Object originalEvent) {
        if (player.level().isClientSide()) return;

        List<String> equipped = api.getEquippedPassiveSkills(player);
        for (String skillId : equipped) {
            if (skillId.isEmpty()) continue;
            if (type == Skill.PassiveTriggerType.ON_HURT && INCOMING_DAMAGE_ONLY_SKILLS.contains(skillId)) {
                continue;
            }
            if (type == Skill.PassiveTriggerType.ON_ATTACK
                    && BLADE_STORM_SKILL_ID.equals(skillId)
                    && wasBladeStormAttackAttemptedThisTick(player, target)) {
                continue;
            }
            if (type == Skill.PassiveTriggerType.ON_ATTACK
                    && ARROW_RAIN_SKILL_ID.equals(skillId)
                    && !canTriggerArrowRain(player, originalEvent)) {
                continue;
            }
            if (type == Skill.PassiveTriggerType.ON_ATTACK
                    && FLAME_ENCHANT_SKILL_ID.equals(skillId)
                    && !canTriggerWeaponOnly(player, originalEvent)) {
                continue;
            }
            if (type == Skill.PassiveTriggerType.ON_ATTACK && MANUAL_ATTACK_PASSIVE_SKILLS.contains(skillId)) {
                continue;
            }

            float contextDamage = passiveContextDamage(type, skillId, damage, originalEvent);
            triggerPassiveSkill(player, target, contextDamage, type, skillId, originalEvent);
        }
    }

    private float passiveContextDamage(Skill.PassiveTriggerType type, String skillId, float damage, Object originalEvent) {
        if (type == Skill.PassiveTriggerType.ON_ATTACK
                && FLAME_ENCHANT_SKILL_ID.equals(skillId)
                && originalEvent instanceof LivingDamageEvent.Post event) {
            return event.getOriginalDamage();
        }
        return damage;
    }

    private void triggerPassiveSkill(Player player, LivingEntity target, float damage, Skill.PassiveTriggerType type, String skillId, Object originalEvent) {
        api.getSkill(skillId).ifPresent(skill -> {
            if (skill.getPassiveTriggerType() == type) {
                int level = api.getSkillLevel(player, skillId);
                if (level > 0 && api.checkAndTrigger(player, skillId)) {
                    net.minecraft.world.damagesource.DamageSource source = originalEvent instanceof LivingDamageEvent.Post event
                            ? event.getSource()
                            : null;
                    PassiveTriggerContext ctx = new PassiveTriggerContext(type, target, source, damage, false);
                    runWithSkillTreeContext(player, skillId, () -> skill.onPassiveTrigger(player, level, ctx));
                    SkillRuneVariantEffects.afterPassiveTrigger(player, skillId, level, ctx);
                }
            }
        });
    }

    private boolean canTriggerArrowRain(Player player, Object originalEvent) {
        if (!(originalEvent instanceof LivingDamageEvent.Post event)
                || event.getSource().is(DamageTypes.MAGIC)
                || !isHoldingBow(player)) {
            return false;
        }
        return event.getSource().getDirectEntity() instanceof Projectile
                || event.getSource().is(DamageTypeTags.IS_PROJECTILE);
    }

    private boolean canTriggerWeaponOnly(Player player, Object originalEvent) {
        if (FlameEnchantSkill.isApplyingBonusDamage()) {
            return false;
        }
        if (originalEvent instanceof LivingDamageEvent.Post event
                && (event.getSource().is(DamageTypes.MAGIC) || event.getSource().is(DamageTypeTags.IS_PROJECTILE))) {
            return false;
        }
        ItemStack weapon = EquippedWeaponHelper.getPrimaryWeapon(player);
        return !weapon.isEmpty() && EquippedWeaponHelper.isWeaponItem(weapon);
    }

    private boolean isHoldingBow(Player player) {
        return isBowLike(EquippedWeaponHelper.getPrimaryWeapon(player));
    }

    private boolean isBowLike(ItemStack stack) {
        return !stack.isEmpty()
                && (stack.getItem() instanceof BowItem
                        || stack.getItem() instanceof CrossbowItem
                        || stack.is(ItemTags.BOW_ENCHANTABLE)
                        || stack.is(ItemTags.CROSSBOW_ENCHANTABLE));
    }

    private void markBladeStormAttackAttempt(Player player, LivingEntity target) {
        bladeStormAttackAttempts.put(player.getUUID(),
                new AttackTriggerStamp(player.level().getGameTime(), target.getId()));
    }

    private boolean wasBladeStormAttackAttemptedThisTick(Player player, LivingEntity target) {
        if (target == null) {
            return false;
        }
        AttackTriggerStamp stamp = bladeStormAttackAttempts.get(player.getUUID());
        if (stamp == null) {
            return false;
        }
        long currentTime = player.level().getGameTime();
        if (currentTime - stamp.gameTime() > 1) {
            bladeStormAttackAttempts.remove(player.getUUID());
            return false;
        }
        return stamp.gameTime() == currentTime && stamp.targetId() == target.getId();
    }

    private static void playPassiveDamageEffect(Player player, LivingEntity target, int effectType, double radius, float scale) {
        if (!(player.level() instanceof ServerLevel serverLevel)) {
            return;
        }
        Vec3 origin = center(player);
        SkillVisualEffects.play(serverLevel, effectType, origin, target == null ? origin : center(target),
                radius, scale, 0);
    }

    private static Vec3 center(LivingEntity entity) {
        return entity.position().add(0.0D, entity.getBbHeight() * 0.55D, 0.0D);
    }

    private boolean isEquipped(Player player, String skillId) {
        return api.getEquippedPassiveSkills(player).contains(skillId);
    }

    private void migrateMisplacedEquippedSkills(Player player) {
        SkillContainer container = RpgPlayerBridge.skills(player);
        boolean changed = clearRemovedSkill(container, REMOVED_BASE_FLIGHT_SKILL_ID);

        List<String> passiveSlots = List.copyOf(container.getEquippedPassiveSkills());
        for (int i = 0; i < passiveSlots.size(); i++) {
            String skillId = passiveSlots.get(i);
            if (skillId == null || skillId.isBlank()) {
                continue;
            }
            Skill skill = api.getSkill(skillId).orElse(null);
            if (skill == null || skill.getType() != SkillType.ACTIVE) {
                continue;
            }
            boolean migrated = container.getEquippedActiveSkills().contains(skillId);
            if (!migrated) {
                int targetSlot = firstEmptySlot(container.getEquippedActiveSkills());
                if (targetSlot >= 0) {
                    container.equipActiveSkill(skillId, targetSlot);
                    migrated = true;
                }
            }
            if (migrated) {
                container.unequipPassiveSkill(i);
                changed = true;
            }
        }

        List<String> activeSlots = List.copyOf(container.getEquippedActiveSkills());
        for (int i = 0; i < activeSlots.size(); i++) {
            String skillId = activeSlots.get(i);
            if (skillId == null || skillId.isBlank()) {
                continue;
            }
            Skill skill = api.getSkill(skillId).orElse(null);
            if (skill == null || skill.getType() != SkillType.PASSIVE) {
                continue;
            }
            boolean migrated = container.getEquippedPassiveSkills().contains(skillId);
            if (!migrated) {
                int targetSlot = firstEmptySlot(container.getEquippedPassiveSkills());
                if (targetSlot >= 0) {
                    container.equipPassiveSkill(skillId, targetSlot);
                    migrated = true;
                }
            }
            if (migrated) {
                container.unequipActiveSkill(i);
                changed = true;
            }
        }

        if (changed && player instanceof net.minecraft.server.level.ServerPlayer serverPlayer) {
            com.yichede.yichederrpg.network.packet.SyncSkillsPacket.sync(serverPlayer);
        }
    }

    private static boolean clearRemovedSkill(SkillContainer container, String skillId) {
        boolean changed = container.forgetSkill(skillId);

        List<String> passiveSlots = List.copyOf(container.getEquippedPassiveSkills());
        for (int i = 0; i < passiveSlots.size(); i++) {
            if (skillId.equals(passiveSlots.get(i))) {
                container.unequipPassiveSkill(i);
                changed = true;
            }
        }

        List<String> activeSlots = List.copyOf(container.getEquippedActiveSkills());
        for (int i = 0; i < activeSlots.size(); i++) {
            if (skillId.equals(activeSlots.get(i))) {
                container.unequipActiveSkill(i);
                changed = true;
            }
        }

        return changed;
    }

    private static List<String> singleExclusiveFlightPassiveView(List<String> equippedSkills) {
        List<String> filtered = new ArrayList<>(equippedSkills.size());
        boolean hasExclusiveFlightSkill = false;
        for (String skillId : equippedSkills) {
            if (ElementWingFlightSkill.isExclusiveFlightSkill(skillId)) {
                if (hasExclusiveFlightSkill) {
                    continue;
                }
                hasExclusiveFlightSkill = true;
            }
            filtered.add(skillId);
        }
        return filtered;
    }

    private static int firstEmptySlot(List<String> slots) {
        for (int i = 0; i < slots.size(); i++) {
            String value = slots.get(i);
            if (value == null || value.isBlank()) {
                return i;
            }
        }
        return -1;
    }

    private void updateFlightAbility(Player player, List<String> equippedSkills) {
        if (!(player instanceof net.minecraft.server.level.ServerPlayer serverPlayer)) {
            return;
        }

        boolean hasSwordFlight = equippedSkills.contains(SWORD_FLIGHT_SKILL_ID) && api.getSkillLevel(player, SWORD_FLIGHT_SKILL_ID) > 0;
        String wingFlightSkillId = ElementWingFlightSkill.firstEquippedWingSkill(api, player, equippedSkills).orElse("");
        boolean hasWingFlight = !wingFlightSkillId.isBlank();
        if (!hasSwordFlight && !hasWingFlight) {
            com.yichede.yichederrpg.skill.skills.SwordFlightSkill.stop(serverPlayer, null, false);
            ElementWingFlightSkill.stop(serverPlayer);
            com.yichede.yichederrpg.skill.skills.FlightSkill.disableFlight(serverPlayer);
            return;
        }

        com.yichede.yichederrpg.skill.skills.FlightSkill.enableFlight(serverPlayer);
        if (serverPlayer.onGround()) {
            boolean hadActiveFlight = com.yichede.yichederrpg.skill.skills.SwordFlightSkill.isActive(serverPlayer)
                    || ElementWingFlightSkill.isActive(serverPlayer);
            com.yichede.yichederrpg.skill.skills.SwordFlightSkill.stop(serverPlayer, null, false);
            ElementWingFlightSkill.stop(serverPlayer);
            if (hadActiveFlight) {
                com.yichede.yichederrpg.skill.skills.FlightSkill.stopFlying(serverPlayer);
            }
            return;
        }
        if (!serverPlayer.getAbilities().flying) {
            com.yichede.yichederrpg.skill.skills.SwordFlightSkill.stop(serverPlayer, null, false);
            ElementWingFlightSkill.stop(serverPlayer);
            return;
        }

        String activeFlightSkillId = hasSwordFlight ? SWORD_FLIGHT_SKILL_ID : wingFlightSkillId;
        if (!hasSwordFlight) {
            com.yichede.yichederrpg.skill.skills.SwordFlightSkill.stop(serverPlayer, null, false);
        }
        if (!hasWingFlight || !wingFlightSkillId.equals(activeFlightSkillId)) {
            ElementWingFlightSkill.stop(serverPlayer);
        }
        int activeFlightLevel = api.getSkillLevel(player, activeFlightSkillId);
        if (api.getCooldownRemaining(player, activeFlightSkillId) > 0) {
            if (hasSwordFlight) {
                com.yichede.yichederrpg.skill.skills.SwordFlightSkill.ensureActive(serverPlayer, activeFlightLevel);
            } else if (hasWingFlight) {
                ElementWingFlightSkill.ensureActive(serverPlayer, activeFlightSkillId, activeFlightLevel);
            }
            return;
        }

        api.getSkill(activeFlightSkillId).ifPresent(skill -> {
            int manaCost = SkillTreeRules.adjustCost(player, activeFlightSkillId, Math.max(0, skill.getManaCost(activeFlightLevel)));
            manaCost = SkillRuneHooks.adjustCost(player, activeFlightSkillId, manaCost);
            if (manaCost <= 0) {
                if (SWORD_FLIGHT_SKILL_ID.equals(activeFlightSkillId)) {
                    com.yichede.yichederrpg.skill.skills.SwordFlightSkill.ensureActive(serverPlayer, activeFlightLevel);
                } else if (ElementWingFlightSkill.WingType.fromSkillId(activeFlightSkillId) != null) {
                    ElementWingFlightSkill.ensureActive(serverPlayer, activeFlightSkillId, activeFlightLevel);
                }
                return;
            }
            var resourceAPI = RPGSystemAPI.getResourceAPI();
            manaCost = AlchemyEffectManager.adjustSkillCost(player, AccessorySpecialEffectHandler.adjustSkillCost(player, manaCost));
            if (resourceAPI.isEmpty() || !resourceAPI.get().hasMana(player, manaCost)) {
                if (SWORD_FLIGHT_SKILL_ID.equals(activeFlightSkillId)) {
                    com.yichede.yichederrpg.skill.skills.SwordFlightSkill.stop(
                            serverPlayer,
                            net.minecraft.network.chat.Component.translatable("message.yichederrpg.sword_flight.no_mana"),
                            false
                    );
                } else if (ElementWingFlightSkill.WingType.fromSkillId(activeFlightSkillId) != null) {
                    ElementWingFlightSkill.stop(serverPlayer);
                }
                com.yichede.yichederrpg.skill.skills.FlightSkill.disableFlight(serverPlayer);
            } else if (SWORD_FLIGHT_SKILL_ID.equals(activeFlightSkillId)) {
                com.yichede.yichederrpg.skill.skills.SwordFlightSkill.ensureActive(serverPlayer, activeFlightLevel);
            } else if (ElementWingFlightSkill.WingType.fromSkillId(activeFlightSkillId) != null) {
                ElementWingFlightSkill.ensureActive(serverPlayer, activeFlightSkillId, activeFlightLevel);
            }
        });
    }

    private boolean hasSkillResources(Player player, Skill skill, int level) {
        int manaCost = SkillTreeRules.adjustCost(player, skill.getStringId(), Math.max(0, skill.getManaCost(level)));
        int staminaCost = SkillTreeRules.adjustCost(player, skill.getStringId(), Math.max(0, skill.getStaminaCost(level)));
        manaCost = SkillRuneHooks.adjustCost(player, skill.getStringId(), manaCost);
        staminaCost = SkillRuneHooks.adjustCost(player, skill.getStringId(), staminaCost);
        manaCost = AccessorySpecialEffectHandler.adjustSkillCost(player, manaCost);
        staminaCost = AccessorySpecialEffectHandler.adjustSkillCost(player, staminaCost);
        manaCost = AlchemyEffectManager.adjustSkillCost(player, manaCost);
        staminaCost = AlchemyEffectManager.adjustSkillCost(player, staminaCost);
        if (manaCost <= 0 && staminaCost <= 0) {
            return true;
        }
        var resourceAPI = RPGSystemAPI.getResourceAPI();
        return resourceAPI.isPresent()
                && (manaCost <= 0 || resourceAPI.get().hasMana(player, manaCost))
                && (staminaCost <= 0 || resourceAPI.get().hasStamina(player, staminaCost));
    }

    private boolean spendSkillResourcesIfChanged(Player player, Skill skill, int level, float before, float after) {
        int manaCost = SkillTreeRules.adjustCost(player, skill.getStringId(), Math.max(0, skill.getManaCost(level)));
        int staminaCost = SkillTreeRules.adjustCost(player, skill.getStringId(), Math.max(0, skill.getStaminaCost(level)));
        manaCost = SkillRuneHooks.adjustCost(player, skill.getStringId(), manaCost);
        staminaCost = SkillRuneHooks.adjustCost(player, skill.getStringId(), staminaCost);
        if (Float.compare(before, after) == 0) {
            return false;
        }
        if (AccessorySpecialEffectHandler.tryWaiveSkillCost(player, manaCost, staminaCost)) {
            return true;
        }
        manaCost = AccessorySpecialEffectHandler.adjustSkillCost(player, manaCost);
        staminaCost = AccessorySpecialEffectHandler.adjustSkillCost(player, staminaCost);
        manaCost = AlchemyEffectManager.adjustSkillCost(player, manaCost);
        staminaCost = AlchemyEffectManager.adjustSkillCost(player, staminaCost);
        if (manaCost <= 0 && staminaCost <= 0) {
            return true;
        }
        final int finalManaCost = manaCost;
        final int finalStaminaCost = staminaCost;
        RPGSystemAPI.getResourceAPI().ifPresent(api -> {
            if (finalManaCost > 0) {
                api.consumeMana(player, finalManaCost);
            }
            if (finalStaminaCost > 0) {
                api.consumeStamina(player, finalStaminaCost);
            }
        });
        return true;
    }

    private static void runWithSkillTreeContext(Player player, String skillId, Runnable action) {
        SkillTreeRuntimeContext.withSkill(player, skillId, () -> {
            action.run();
            return Boolean.TRUE;
        });
    }

    private record AttackTriggerStamp(long gameTime, int targetId) {
    }
}
