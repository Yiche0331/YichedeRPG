package com.yichede.yichederrpg.skill.skills;

import com.yichede.yichederrpg.api.skill.ISkillAPI;
import com.yichede.yichederrpg.api.skill.PassiveTriggerContext;
import com.yichede.yichederrpg.api.skill.Skill;
import com.yichede.yichederrpg.skill.SkillVisualEffects;
import com.yichede.yichederrpg.skill.rune.SkillRuneVariantEffects;
import com.yichede.yichederrpg.skilltree.SkillTreeRules;
import com.yichede.yichederrpg.skilltree.SkillTreeRuntimeContext;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;

public class AssassinSkillEffectHandler {
    public static final String BACKSTAB_MASTERY_ID = "yichederrpg:backstab_mastery";
    public static final String BLEEDING_CUT_ID = "yichederrpg:bleeding_cut";
    public static final String EXECUTION_ID = "yichederrpg:execution";
    private static final float BURST_BONUS_CAP = 0.90F;

    private final ISkillAPI api;

    public AssassinSkillEffectHandler(ISkillAPI api) {
        this.api = api;
    }

    @SubscribeEvent(priority = EventPriority.HIGH)
    public void onIncomingDamage(LivingIncomingDamageEvent event) {
        if (!(event.getSource().getEntity() instanceof Player player)
                || player.level().isClientSide()
                || !AssassinSkillHelper.hasUsableDagger(player)) {
            return;
        }

        LivingEntity target = event.getEntity();
        if (target == null || !target.isAlive() || target == player || event.getAmount() <= 0.0F) {
            return;
        }

        float originalAmount = event.getAmount();
        float bonusMultiplier = 0.0F;

        bonusMultiplier += assassinsMarkBonus(player, target);

        int backstabLevel = equippedLevel(player, BACKSTAB_MASTERY_ID);
        if (backstabLevel > 0
                && AssassinSkillHelper.isBackstab(player, target)
                && api.checkAndTrigger(player, BACKSTAB_MASTERY_ID)) {
            bonusMultiplier += SkillTreeRules.adjustBonusMultiplier(player, BACKSTAB_MASTERY_ID,
                    (float) BackstabMasterySkill.damageBonus(backstabLevel));
            triggerVisual(player, target, originalAmount * (1.0F + Math.min(bonusMultiplier, BURST_BONUS_CAP)),
                    BACKSTAB_MASTERY_ID, backstabLevel);
        }

        int executionLevel = equippedLevel(player, EXECUTION_ID);
        if (executionLevel > 0
                && target.getHealth() / Math.max(1.0F, target.getMaxHealth()) <= ExecutionSkill.healthThreshold(executionLevel)
                && api.checkAndTrigger(player, EXECUTION_ID)) {
            bonusMultiplier += SkillTreeRules.adjustBonusMultiplier(player, EXECUTION_ID,
                    (float) ExecutionSkill.damageMultiplier(executionLevel));
            triggerVisual(player, target, originalAmount * (1.0F + Math.min(bonusMultiplier, BURST_BONUS_CAP)),
                    EXECUTION_ID, executionLevel);
        }

        int bleedingLevel = equippedLevel(player, BLEEDING_CUT_ID);
        if (bleedingLevel > 0 && api.checkAndTrigger(player, BLEEDING_CUT_ID)) {
            triggerVisual(player, target, originalAmount * (1.0F + Math.min(bonusMultiplier, BURST_BONUS_CAP)),
                    BLEEDING_CUT_ID, bleedingLevel);
        }

        float modifiedAmount = originalAmount * (1.0F + Math.min(bonusMultiplier, BURST_BONUS_CAP));
        if (Float.compare(originalAmount, modifiedAmount) != 0) {
            event.setAmount(modifiedAmount);
        }
    }

    @SubscribeEvent
    public void onLivingDeath(LivingDeathEvent event) {
        AssassinsMarkSkill.clearMark(event.getEntity());
    }

    private float assassinsMarkBonus(Player player, LivingEntity target) {
        if (!AssassinsMarkSkill.hasValidMark(target, player, player.level().getGameTime())) {
            return 0.0F;
        }
        double bonus = AssassinsMarkSkill.markBonus(target);
        if (bonus <= 0.0D) {
            return 0.0F;
        }
        if (player.level() instanceof ServerLevel serverLevel) {
            SkillVisualEffects.play(serverLevel, SkillVisualEffects.GENERIC_ENCHANT_HIT,
                    target.position().add(0.0D, target.getBbHeight() * 0.72D, 0.0D),
                    target.getBbWidth(), 1.0F, 0);
        }
        return (float) bonus;
    }

    private int equippedLevel(Player player, String skillId) {
        if (!api.getEquippedPassiveSkills(player).contains(skillId)) {
            return 0;
        }
        return api.getSkillLevel(player, skillId);
    }

    private void triggerVisual(Player player, LivingEntity target, float damage, String skillId, int level) {
        api.getSkill(skillId)
                .filter(skill -> skill.getPassiveTriggerType() == Skill.PassiveTriggerType.ON_ATTACK)
                .ifPresent(skill -> SkillTreeRuntimeContext.withSkill(player, skillId, () -> {
                    skill.onPassiveTrigger(player, level,
                            new PassiveTriggerContext(Skill.PassiveTriggerType.ON_ATTACK, target, null, damage, false));
                    SkillRuneVariantEffects.afterPassiveTrigger(player, skillId, level,
                            new PassiveTriggerContext(Skill.PassiveTriggerType.ON_ATTACK, target, null, damage, false));
                    return Boolean.TRUE;
                }));
    }
}
