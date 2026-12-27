package com.yichede.yichederrpg.item;

import com.yichede.yichederrpg.api.RPGSystemAPI;
import com.yichede.yichederrpg.api.skill.ISkillAPI;
import com.yichede.yichederrpg.platform.RpgPlayerBridge;
import com.yichede.yichederrpg.skill.SkillClassRequirementHelper;
import com.yichede.yichederrpg.skill.SkillContainer;
import com.yichede.yichederrpg.skill.SkillEssenceRules;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.ArrayList;
import java.util.List;

public class SkillUpgradePotionItem extends Item {

    private static final Logger LOGGER = LoggerFactory.getLogger(SkillUpgradePotionItem.class);

    public SkillUpgradePotionItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);

        if (level.isClientSide()) {
            return InteractionResult.SUCCESS;
        }

        var skillAPI = RPGSystemAPI.getSkillAPI();
        if (skillAPI.isEmpty()) {
            com.yichede.yichederrpg.platform.RpgPlayerBridge.sendClientMessage(player, Component.translatable("message.yichederrpg.skill_system_unavailable"), true);
            return InteractionResult.FAIL;
        }

        var api = skillAPI.get();
        var skillContainer = RpgPlayerBridge.skills(player);
        List<String> candidates = new ArrayList<>();

        for (String id : skillContainer.getEquippedActiveSkills()) {
            addUpgradeableCandidate(player, api, skillContainer, candidates, id);
        }
        for (String id : skillContainer.getEquippedPassiveSkills()) {
            addUpgradeableCandidate(player, api, skillContainer, candidates, id);
        }

        if (candidates.isEmpty()) {
            com.yichede.yichederrpg.platform.RpgPlayerBridge.sendClientMessage(player, Component.translatable("message.yichederrpg.skill_potion_no_target"), true);
            return InteractionResult.FAIL;
        }

        String selectedSkill = candidates.get(player.getRandom().nextInt(candidates.size()));
        boolean success = api.directUpgradeSkill(player, selectedSkill);
        if (!success) {
            LOGGER.warn("[Skill Upgrade Potion] Failed to upgrade {}", selectedSkill);
            com.yichede.yichederrpg.platform.RpgPlayerBridge.sendClientMessage(player, Component.translatable("message.yichederrpg.skill_potion_failed"), true);
            return InteractionResult.FAIL;
        }

        int newLevel = api.getSkillLevel(player, selectedSkill);
        String skillName = api.getSkill(selectedSkill)
                .map(skill -> skill.getDisplayName().getString())
                .orElse(selectedSkill);
        com.yichede.yichederrpg.platform.RpgPlayerBridge.sendClientMessage(player, Component.translatable("message.yichederrpg.skill_potion_upgraded", skillName, newLevel), true);
        stack.shrink(1);

        if (player instanceof ServerPlayer serverPlayer) {
            com.yichede.yichederrpg.network.packet.SyncSkillsPacket.sync(serverPlayer);
        }

        return InteractionResult.CONSUME;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, net.minecraft.world.item.component.TooltipDisplay display, java.util.function.Consumer<Component> tooltipConsumer, TooltipFlag tooltipFlag) {
        List<Component> tooltip = com.yichede.yichederrpg.util.TooltipListAdapter.wrap(tooltipConsumer);
        tooltip.add(Component.translatable("tooltip.yichederrpg.skill_upgrade_potion.use").withStyle(style -> style.withColor(0x00FF00)));
        tooltip.add(Component.translatable("tooltip.yichederrpg.consumed_on_use").withStyle(style -> style.withColor(0xAAAAAA)));
    }

    private static void addUpgradeableCandidate(Player player,
                                                ISkillAPI api,
                                                SkillContainer skillContainer,
                                                List<String> candidates,
                                                String id) {
        if (id == null || id.isBlank() || candidates.contains(id)) {
            return;
        }
        var learned = skillContainer.getLearnedSkill(id);
        var skill = api.getSkill(id);
        if (learned != null
                && skill.isPresent()
                && learned.level() < Math.min(skill.get().getMaxLevel(), SkillClassRequirementHelper.maxLevelFor(player, skill.get()))
                && SkillEssenceRules.hasUpgradeEssence(player, skill.get(), learned.level())) {
            candidates.add(id);
        }
    }
}
