package com.yichede.yichederrpg.client;

import com.yichede.yichederrpg.YiCheDeRPG;
import com.yichede.yichederrpg.api.RPGSystemAPI;
import com.yichede.yichederrpg.api.skill.Skill;
import com.yichede.yichederrpg.item.SkillBookItem;
import com.yichede.yichederrpg.registry.ModDataComponents;
import com.yichede.yichederrpg.platform.RpgItemDataBridge;
import com.yichede.yichederrpg.skill.*;
import com.yichede.yichederrpg.skill.client.SkillClientData;
import com.yichede.yichederrpg.progression.LifeProgressionClient;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.ItemTooltipEvent;
import java.util.*;

/** Client snapshots are for explanation only; the server always rechecks on use/exchange. */
@EventBusSubscriber(modid = YiCheDeRPG.MOD_ID, value = Dist.CLIENT)
public final class SkillLearningTooltip {
    private SkillLearningTooltip() {}
    public static List<Component> details(Skill skill) {
        List<Component> lines = new ArrayList<>();
        var player = Minecraft.getInstance().player;
        if (player == null || skill == null) return lines;
        var failures = SkillClassRequirementHelper.learningFailures(player, skill);
        failures.forEach(line -> lines.add(line.copy().withColor(0xFF7777)));
        String id = skill.getStringId();
        int learned = SkillClientData.getLevel(id), books = SkillClientData.getBooksUsed(id);
        int cap = SkillClientData.isGmTestMode() ? skill.getMaxLevel()
                : SkillClassRequirementHelper.maxLevelFor(LifeProgressionClient.rank(), skill);
        if (learned <= 0) {
            lines.add(Component.translatable(failures.isEmpty() ? "skill_learning.yichederrpg.action_learn" : "skill_learning.yichederrpg.action_locked"));
            return lines;
        }
        lines.add(Component.translatable("skill_learning.yichederrpg.progress", learned, cap, skill.getMaxLevel()));
        lines.add(Component.translatable("skill_learning.yichederrpg.books", books, SkillLearningRules.bookLimit(skill)));
        if (learned >= skill.getMaxLevel()) {
            lines.add(Component.translatable("skill_learning.yichederrpg.final_max"));
            return lines;
        }
        lines.add(Component.translatable(!failures.isEmpty() ? "skill_learning.yichederrpg.action_locked"
                : books >= SkillLearningRules.bookLimit(skill)
                ? "skill_learning.yichederrpg.books_stored" : "skill_learning.yichederrpg.action_add"));
        if (learned >= cap) lines.add(Component.translatable("skill_learning.yichederrpg.rank_cap"));
        lines.add(Component.translatable("skill_learning.yichederrpg.next_upgrade", learned + 1,
                books, SkillUpgradeRules.booksRequired(learned), SkillClientData.getUsageCount(id),
                SkillUpgradeRules.usesRequired(skill, learned)));
        lines.add(Component.translatable("skill_learning.yichederrpg.essence",
                SkillEssenceRules.countSkillEssence(player), SkillEssenceRules.upgradeCost(skill, learned)));
        return lines;
    }
    public static Component description(Skill skill) {
        var text = Component.empty().append(SkillClassRequirementHelper.requirementLabel(skill));
        text.append("\n").append(Component.translatable("skill_learning.yichederrpg.free"));
        if (skill != null && SkillClassRequirementHelper.hasWeaponRequirement(skill)) text.append("\n").append(
                Component.translatable("skill_learning.yichederrpg.casting_weapon", SkillClassRequirementHelper.weaponRequirementLabel(skill)));
        for (Component line : details(skill)) text.append("\n").append(line);
        return text;
    }
    @SubscribeEvent
    public static void item(ItemTooltipEvent event) {
        if (!(event.getItemStack().getItem() instanceof SkillBookItem)) return;
        String id = RpgItemDataBridge.get(event.getItemStack(), ModDataComponents.SKILL_ID);
        if (id == null) return;
        RPGSystemAPI.getSkillAPI().flatMap(api -> api.getSkill(id)).ifPresent(skill -> event.getToolTip().addAll(details(skill)));
    }
}
