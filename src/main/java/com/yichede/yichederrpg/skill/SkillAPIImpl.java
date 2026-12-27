package com.yichede.yichederrpg.skill;

import com.yichede.yichederrpg.accessory.AccessorySpecialEffectHandler;
import com.yichede.yichederrpg.alchemy.AlchemyEffectManager;
import com.yichede.yichederrpg.api.RPGSystemAPI;
import com.yichede.yichederrpg.api.skill.ISkillAPI;
import com.yichede.yichederrpg.api.skill.LearnedSkill;
import com.yichede.yichederrpg.api.skill.Skill;
import com.yichede.yichederrpg.api.skill.SkillCastResult;
import com.yichede.yichederrpg.api.skill.SkillType;
import com.yichede.yichederrpg.blockentity.SpiritTalismanAltarBlockEntity;
import com.yichede.yichederrpg.gm.RpgGmTestMode;
import com.yichede.yichederrpg.job.ClassQuestEventHandler;
import com.yichede.yichederrpg.network.packet.SyncSkillsPacket;
import com.yichede.yichederrpg.platform.RpgPlayerBridge;
import com.yichede.yichederrpg.playeranimation.RpgPlayerAnimationBroadcaster;
import com.yichede.yichederrpg.skill.rune.SkillRuneHooks;
import com.yichede.yichederrpg.skill.rune.SkillRuneRegistry;
import com.yichede.yichederrpg.skill.skills.ElementWingFlightSkill;
import com.yichede.yichederrpg.skilltree.SkillTreeRules;
import com.yichede.yichederrpg.skilltree.SkillTreeRuntimeContext;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

public class SkillAPIImpl implements ISkillAPI {

    private final Map<String, Skill> skills = new ConcurrentHashMap<>();

    @Override
    public void registerSkill(Skill skill) {
        skills.put(skill.getStringId(), skill);
        SkillRuneRegistry.ensureSkillCoverage(skill);
    }

    @Override
    public Optional<Skill> getSkill(String skillId) {
        return Optional.ofNullable(skills.get(skillId));
    }

    @Override
    public Collection<Skill> getAllSkills() {
        return skills.values();
    }

    @Override
    public List<LearnedSkill> getLearnedSkills(Player player) {
        return new ArrayList<>(getContainer(player).getAllLearnedSkills());
    }

    @Override
    public boolean hasLearned(Player player, String skillId) {
        return getContainer(player).hasLearned(skillId);
    }

    @Override
    public boolean learnSkill(Player player, String skillId) {
        if (player == null || player.level().isClientSide()) return false;
        Skill skill = skills.get(skillId);
        if (skill == null || (!RpgGmTestMode.isEnabled(player) && !SkillClassRequirementHelper.canLearn(player, skill))) {
            return false;
        }

        SkillContainer container = getContainer(player);
        if (container.hasLearned(skillId)) {
            return false;
        }

        container.learnSkill(skillId);
        sync(player);
        return true;
    }

    @Override
    public boolean forgetSkill(Player player, String skillId) {
        if (!skills.containsKey(skillId)) {
            return false;
        }

        SkillContainer container = getContainer(player);
        if (!container.forgetSkill(skillId)) {
            return false;
        }

        sync(player);
        return true;
    }

    @Override
    public boolean upgradeSkill(Player player, String skillId) {
        SkillContainer container = getContainer(player);
        LearnedSkill learned = container.getLearnedSkill(skillId);

        if (learned == null) {
            return false;
        }

        Skill skill = skills.get(skillId);
        if (skill == null) {
            return false;
        }
        boolean gmTestMode = RpgGmTestMode.isEnabled(player);
        int maxLevel = gmTestMode ? skill.getMaxLevel() : SkillClassRequirementHelper.maxLevelFor(player, skill);
        if (skill == null || maxLevel <= 0 || learned.level() >= Math.min(skill.getMaxLevel(), maxLevel)) {
            return false;
        }

        int booksRequired = SkillUpgradeRules.booksRequired(learned.level());
        int usesRequired = SkillUpgradeRules.usesRequired(skill, learned.level());
        if (!gmTestMode && (learned.booksUsed() < booksRequired || learned.usageCount() < usesRequired)) {
            return false;
        }
        if (!gmTestMode && !SkillEssenceRules.consumeUpgradeEssence(player, skill, learned.level())) {
            return false;
        }

        container.updateLearnedSkill(skillId, learned.levelUp());
        sync(player);
        return true;
    }

    @Override
    public boolean directUpgradeSkill(Player player, String skillId) {
        SkillContainer container = getContainer(player);
        LearnedSkill learned = container.getLearnedSkill(skillId);
        Skill skill = skills.get(skillId);
        boolean gmTestMode = RpgGmTestMode.isEnabled(player);
        int maxLevel = skill == null ? 0 : gmTestMode ? skill.getMaxLevel() : SkillClassRequirementHelper.maxLevelFor(player, skill);
        if (learned == null || skill == null || maxLevel <= 0 || learned.level() >= Math.min(skill.getMaxLevel(), maxLevel)) {
            return false;
        }
        if (!gmTestMode && !SkillEssenceRules.consumeUpgradeEssence(player, skill, learned.level())) {
            return false;
        }
        container.updateLearnedSkill(skillId, learned.levelUp());
        sync(player);
        return true;
    }

    @Override
    public int getSkillLevel(Player player, String skillId) {
        LearnedSkill learned = getContainer(player).getLearnedSkill(skillId);
        Skill skill = skills.get(skillId);
        if (learned == null || skill == null) {
            return 0;
        }
        if (RpgGmTestMode.isEnabled(player)) {
            return Math.max(1, Math.min(skill.getMaxLevel(), learned.level()));
        }
        return SkillClassRequirementHelper.effectiveLevel(player, skill, learned.level());
    }

    @Override
    public boolean checkAndTrigger(Player player, String skillId) {
        Skill skill = skills.get(skillId);
        boolean gmTestMode = RpgGmTestMode.isEnabled(player);
        if (skill == null || (!gmTestMode && !SkillClassRequirementHelper.canUse(player, skill))) {
            return false;
        }

        SkillContainer container = getContainer(player);
        LearnedSkill learned = container.getLearnedSkill(skillId);
        if (learned == null) {
            return false;
        }
        int level = gmTestMode
                ? Math.max(1, Math.min(skill.getMaxLevel(), learned.level()))
                : SkillClassRequirementHelper.effectiveLevel(player, skill, learned.level());
        if (level <= 0) {
            return false;
        }
        if (!gmTestMode && !SkillWeaponRequirementHelper.canUseCurrentWeapon(player, skill)) {
            return false;
        }

        long currentTime = player.level().getGameTime();
        if (!gmTestMode && container.isOnCooldown(skillId, currentTime)) {
            return false;
        }

        Cost cost = adjustedCost(player, skill, level);
        if (!gmTestMode && !hasResources(player, cost)) {
            return false;
        }

        if (!gmTestMode && !skill.canCast(player, level)) {
            return false;
        }

        if (!gmTestMode) {
            consumeResources(player, cost);
        }
        int cooldown = adjustedCooldown(player, skill, level);
        if (!gmTestMode && cooldown > 0) {
            container.setCooldown(skillId, currentTime + cooldown);
        }
        SkillUsageHelper.recordTrigger(player, skillId);
        return true;
    }

    public SkillCastResult castSkill(Player player, String skillId) {
        Skill skill = skills.get(skillId);
        if (skill == null) {
            return SkillCastResult.fail(SkillCastResult.FailReason.CANNOT_CAST,
                    SkillCastFailureHints.unknownSkill(skillId));
        }
        if (!(skill instanceof ActiveSkill)) {
            return SkillCastResult.fail(SkillCastResult.FailReason.CANNOT_CAST,
                    SkillCastFailureHints.notActiveSkill(skill));
        }

        SkillContainer container = getContainer(player);
        LearnedSkill learned = container.getLearnedSkill(skillId);
        if (learned == null) {
            return SkillCastResult.fail(SkillCastResult.FailReason.NOT_LEARNED);
        }
        boolean gmTestMode = RpgGmTestMode.isEnabled(player);
        int level = gmTestMode
                ? Math.max(1, Math.min(skill.getMaxLevel(), learned.level()))
                : SkillClassRequirementHelper.effectiveLevel(player, skill, learned.level());
        if (level <= 0) {
            return SkillCastResult.fail(
                    SkillCastResult.FailReason.CANNOT_CAST,
                    Component.translatable("message.yichederrpg.skill_stage_required", SkillClassRequirementHelper.requirementLabel(skill))
            );
        }
        Component weaponFailure = gmTestMode ? null : SkillWeaponRequirementHelper.failureMessage(player, skill);
        if (weaponFailure != null) {
            return SkillCastResult.fail(SkillCastResult.FailReason.CANNOT_CAST, weaponFailure);
        }

        long currentTime = player.level().getGameTime();
        if (!gmTestMode && container.isOnCooldown(skillId, currentTime)) {
            return SkillCastResult.fail(SkillCastResult.FailReason.ON_COOLDOWN);
        }

        if (!gmTestMode && !skill.canCast(player, level)) {
            return SkillCastResult.fail(SkillCastResult.FailReason.CANNOT_CAST,
                    SkillCastFailureHints.cannotCast(player, skill, level));
        }

        Cost cost = gmTestMode ? new Cost(0, 0) : adjustedCost(player, skill, level);
        SkillCastResult resourceCheck = checkResourceResult(player, cost);
        if (!resourceCheck.isSuccess()) {
            return resourceCheck;
        }

        if (player instanceof ServerPlayer serverPlayer) {
            Optional<SpiritTalismanAltarBlockEntity> talismanAltar = findTalismanAltar(serverPlayer, (ActiveSkill) skill);
            if (talismanAltar.isPresent()) {
                SpiritTalismanAltarBlockEntity altar = talismanAltar.get();
                SkillCastResult imprintReady = altar.validateImprintTarget();
                if (!imprintReady.isSuccess()) {
                    return imprintReady;
                }

                SkillCastResult castResult = SkillTreeRuntimeContext.withSkill(
                        player,
                        skill.getStringId(),
                        () -> skill.cast(player, level)
                );
                if (!castResult.isSuccess()) {
                    return castResult;
                }

                SkillCastResult imprintResult = altar.tryImprint(serverPlayer, (ActiveSkill) skill, level);
                if (!imprintResult.isSuccess()) {
                    return imprintResult;
                }
                if (!gmTestMode) {
                    consumeResources(player, cost);
                }
                int cooldown = adjustedCooldown(player, skill, level);
                if (!gmTestMode && cooldown > 0) {
                    container.setCooldown(skillId, currentTime + cooldown);
                }
                SkillUsageHelper.recordTrigger(player, skillId);
                ClassQuestEventHandler.recordActiveSkillUse(player);
                RpgPlayerAnimationBroadcaster.playSkillAnimation(serverPlayer, skill.getStringId());
                sync(player);
                return imprintResult;
            }
        }

        if (player instanceof ServerPlayer serverPlayer && StaffSpellWindup.shouldDelay(skill)) {
            ActiveSkill activeSkill = (ActiveSkill) skill;
            SkillCastResult windupReady = StaffSpellWindup.validateStart(player, activeSkill);
            if (!windupReady.isSuccess()) {
                return windupReady;
            }

            if (!gmTestMode) {
                consumeResources(player, cost);
            }
            int cooldown = adjustedCooldown(player, skill, level);
            if (!gmTestMode && cooldown > 0) {
                container.setCooldown(skillId, currentTime + cooldown);
            }
            SkillUsageHelper.recordTrigger(player, skillId);
            ClassQuestEventHandler.recordActiveSkillUse(player);
            StaffSpellWindup.WindupPose windupPose = StaffSpellWindup.playStart(serverPlayer, skill);
            StaffSpellWindup.scheduleRelease(serverPlayer, activeSkill, level, windupPose);
            sync(player);
            return SkillCastResult.success();
        }

        SkillCastResult result = SkillTreeRuntimeContext.withSkill(
                player,
                skill.getStringId(),
                () -> skill.cast(player, level)
        );
        if (!result.isSuccess()) {
            return result;
        }

        if (!gmTestMode) {
            consumeResources(player, cost);
        }
        int cooldown = adjustedCooldown(player, skill, level);
        if (!gmTestMode && cooldown > 0) {
            container.setCooldown(skillId, currentTime + cooldown);
        }
        SkillUsageHelper.recordTrigger(player, skillId);
        ClassQuestEventHandler.recordActiveSkillUse(player);
        if (player instanceof ServerPlayer serverPlayer) {
            RpgPlayerAnimationBroadcaster.playSkillAnimation(serverPlayer, skill.getStringId());
        }
        sync(player);
        return result;
    }

    @Override
    public SkillCastResult castEquippedActiveSkill(Player player, int slot) {
        List<String> equipped = getEquippedActiveSkills(player);
        if (slot < 0 || slot >= equipped.size()) {
            return SkillCastResult.fail(SkillCastResult.FailReason.CANNOT_CAST,
                    SkillCastFailureHints.invalidSlot(slot));
        }
        String skillId = equipped.get(slot);
        if (skillId == null || skillId.isBlank()) {
            return SkillCastResult.fail(SkillCastResult.FailReason.CANNOT_CAST,
                    SkillCastFailureHints.emptySlot(slot));
        }
        return castSkill(player, skillId);
    }

    @Override
    public long getCooldownRemaining(Player player, String skillId) {
        long currentTime = player.level().getGameTime();
        return getContainer(player).getCooldownRemaining(skillId, currentTime);
    }

    @Override
    public boolean isOnCooldown(Player player, String skillId) {
        long currentTime = player.level().getGameTime();
        return getContainer(player).isOnCooldown(skillId, currentTime);
    }

    @Override
    public boolean isGCDReady(Player player) {
        long currentTime = player.level().getGameTime();
        return getContainer(player).isPassiveGCDReady(currentTime);
    }

    public boolean isGCDReady(Player player, SkillType type) {
        return isGCDReady(player);
    }

    @Override
    public List<String> getEquippedActiveSkills(Player player) {
        return getContainer(player).getEquippedActiveSkills();
    }

    @Override
    public List<String> getEquippedPassiveSkills(Player player) {
        return getContainer(player).getEquippedPassiveSkills();
    }

    public List<Skill> getEquippedSkillObjects(Player player) {
        List<Skill> result = new ArrayList<>();
        boolean exclusiveFlightSkillAdded = false;
        for (String id : getEquippedPassiveSkills(player)) {
            Skill skill = skills.get(id);
            if (skill != null) {
                if (ElementWingFlightSkill.isExclusiveFlightSkill(id)) {
                    if (exclusiveFlightSkillAdded) {
                        continue;
                    }
                    exclusiveFlightSkillAdded = true;
                }
                result.add(skill);
            }
        }
        return result;
    }

    @Override
    public boolean equipSkill(Player player, String skillId, int slot, boolean activeSlot) {
        if (!hasLearned(player, skillId)) {
            return false;
        }

        Skill skill = skills.get(skillId);
        if (skill == null) {
            return false;
        }

        SkillContainer container = getContainer(player);
        if (activeSlot) {
            if (skill.getType() != SkillType.ACTIVE) {
                return false;
            }
            container.equipActiveSkill(skillId, slot);
        } else {
            if (skill.getType() != SkillType.PASSIVE) {
                return false;
            }
            if (ElementWingFlightSkill.isExclusiveFlightSkill(skillId)
                    && hasOtherExclusiveFlightPassive(container, slot)) {
                RpgPlayerBridge.sendClientMessage(player,
                        Component.translatable("message.yichederrpg.flight_skill.exclusive"), true);
                return false;
            }
            container.equipPassiveSkill(skillId, slot);
        }

        sync(player);
        return true;
    }

    private boolean hasOtherExclusiveFlightPassive(SkillContainer container, int targetSlot) {
        List<String> equippedSkills = container.getEquippedPassiveSkills();
        for (int i = 0; i < equippedSkills.size(); i++) {
            if (i != targetSlot && ElementWingFlightSkill.isExclusiveFlightSkill(equippedSkills.get(i))) {
                return true;
            }
        }
        return false;
    }

    @Override
    public void unequipSkill(Player player, int slot, boolean activeSlot) {
        if (activeSlot) {
            getContainer(player).unequipActiveSkill(slot);
        } else {
            getContainer(player).unequipPassiveSkill(slot);
        }
        sync(player);
    }

    private Cost adjustedCost(Player player, Skill skill, int level) {
        int manaCost = SkillTreeRules.adjustCost(player, skill.getStringId(), Math.max(0, skill.getManaCost(level)));
        int staminaCost = SkillTreeRules.adjustCost(player, skill.getStringId(), Math.max(0, skill.getStaminaCost(level)));
        manaCost = SkillRuneHooks.adjustCost(player, skill.getStringId(), manaCost);
        staminaCost = SkillRuneHooks.adjustCost(player, skill.getStringId(), staminaCost);
        boolean waivedCost = AccessorySpecialEffectHandler.tryWaiveSkillCost(player, manaCost, staminaCost);
        if (waivedCost) {
            return new Cost(0, 0);
        }
        return new Cost(
                AlchemyEffectManager.adjustSkillCost(player, AccessorySpecialEffectHandler.adjustSkillCost(player, manaCost)),
                AlchemyEffectManager.adjustSkillCost(player, AccessorySpecialEffectHandler.adjustSkillCost(player, staminaCost))
        );
    }

    private int adjustedCooldown(Player player, Skill skill, int level) {
        int cooldown = SkillTreeRules.adjustCooldown(player, skill.getStringId(), skill.getCooldown(level));
        return SkillRuneHooks.adjustCooldown(player, skill.getStringId(), cooldown);
    }

    private boolean hasResources(Player player, Cost cost) {
        return checkResourceResult(player, cost).isSuccess();
    }

    private SkillCastResult checkResourceResult(Player player, Cost cost) {
        if (cost.mana <= 0 && cost.stamina <= 0) {
            return SkillCastResult.success();
        }
        var resourceAPI = RPGSystemAPI.getResourceAPI();
        if (resourceAPI.isEmpty()) {
            return SkillCastResult.fail(SkillCastResult.FailReason.CANNOT_CAST,
                    Component.translatable("message.yichederrpg.skill_cast.resource_unavailable"));
        }
        if (cost.mana > 0 && !resourceAPI.get().hasMana(player, cost.mana)) {
            return SkillCastResult.fail(SkillCastResult.FailReason.NOT_ENOUGH_MANA);
        }
        if (cost.stamina > 0 && !resourceAPI.get().hasStamina(player, cost.stamina)) {
            return SkillCastResult.fail(SkillCastResult.FailReason.NOT_ENOUGH_STAMINA);
        }
        return SkillCastResult.success();
    }

    private void consumeResources(Player player, Cost cost) {
        if (cost.mana <= 0 && cost.stamina <= 0) {
            return;
        }
        RPGSystemAPI.getResourceAPI().ifPresent(api -> {
            if (cost.mana > 0) {
                api.consumeMana(player, cost.mana);
            }
            if (cost.stamina > 0) {
                api.consumeStamina(player, cost.stamina);
            }
        });
    }

    private Optional<SpiritTalismanAltarBlockEntity> findTalismanAltar(ServerPlayer player, ActiveSkill skill) {
        if (!(player.level() instanceof ServerLevel serverLevel)) {
            return Optional.empty();
        }

        double range = Math.max(4.0D, skill.getCastRange());
        Vec3 eye = player.getEyePosition();
        Vec3 end = eye.add(player.getViewVector(1.0F).normalize().scale(range));
        BlockHitResult hit = serverLevel.clip(new ClipContext(eye, end,
                ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
        if (hit.getType() != HitResult.Type.BLOCK) {
            return Optional.empty();
        }
        if (serverLevel.getBlockEntity(hit.getBlockPos()) instanceof SpiritTalismanAltarBlockEntity altar) {
            return Optional.of(altar);
        }
        return Optional.empty();
    }

    private void sync(Player player) {
        if (player instanceof ServerPlayer sp) {
            SyncSkillsPacket.sync(sp);
        }
    }

    private SkillContainer getContainer(Player player) {
        return RpgPlayerBridge.skills(player);
    }

    private record Cost(int mana, int stamina) {
    }
}
