package com.yichede.yichederrpg.platform;

import com.yichede.yichederrpg.accessory.AccessoryContainer;
import com.yichede.yichederrpg.alchemy.AlchemyPlayerData;
import com.yichede.yichederrpg.attribute.AttributeContainer;
import com.yichede.yichederrpg.job.ClassQuestContainer;
import com.yichede.yichederrpg.lifeskill.LifeSkillContainer;
import com.yichede.yichederrpg.party.PartyMembership;
import com.yichede.yichederrpg.quest.QuestContainer;
import com.yichede.yichederrpg.registry.ModAttachments;
import com.yichede.yichederrpg.resource.ResourceContainer;
import com.yichede.yichederrpg.skill.SkillContainer;
import com.yichede.yichederrpg.skilltree.SkillTreeContainer;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.attachment.AttachmentType;

import java.util.function.Supplier;

public final class RpgPlayerBridge {
    private RpgPlayerBridge() {
    }

    public static AttributeContainer attributes(Player player) {
        return player.getData(ModAttachments.ATTRIBUTES.get());
    }

    public static ResourceContainer resources(Player player) {
        return player.getData(ModAttachments.RESOURCES.get());
    }

    public static SkillContainer skills(Player player) {
        return player.getData(ModAttachments.SKILLS.get());
    }

    public static SkillTreeContainer skillTree(Player player) {
        return player.getData(ModAttachments.SKILL_TREE.get());
    }

    public static QuestContainer quests(Player player) {
        return player.getData(ModAttachments.QUESTS.get());
    }

    public static AccessoryContainer accessories(Player player) {
        return player.getData(ModAttachments.ACCESSORIES.get());
    }

    public static LifeSkillContainer lifeSkills(Player player) {
        return player.getData(ModAttachments.LIFE_SKILLS.get());
    }

    public static PartyMembership partyMembership(Player player) {
        return player.getData(ModAttachments.PARTY_MEMBERSHIP.get());
    }

    public static ClassQuestContainer classQuests(Player player) {
        return player.getData(ModAttachments.CLASS_QUEST.get());
    }

    public static com.yichede.yichederrpg.progression.LifeGrowthState lifeGrowth(Player player) {
        return player.getData(ModAttachments.LIFE_GROWTH.get());
    }

    public static AlchemyPlayerData alchemy(Player player) {
        return player.getData(ModAttachments.ALCHEMY.get());
    }

    public static boolean pesticideFrenzied(LivingEntity entity) {
        return entity.getData(ModAttachments.PESTICIDE_FRENZIED.get());
    }

    public static void setPesticideFrenzied(LivingEntity entity, boolean frenzied) {
        if (entity.getData(ModAttachments.PESTICIDE_FRENZIED.get()) == frenzied) {
            return;
        }
        entity.setData(ModAttachments.PESTICIDE_FRENZIED.get(), frenzied);
        if (!entity.level().isClientSide()) {
            entity.syncData(ModAttachments.PESTICIDE_FRENZIED.get());
        }
    }

    public static void sendClientMessage(Player player, Component message, boolean actionBar) {
        if (player == null || message == null) {
            return;
        }
        if (actionBar) {
            player.sendOverlayMessage(message);
        } else {
            player.sendSystemMessage(message);
        }
    }

    public static boolean attributesAttachmentReady() {
        return attachmentReady(ModAttachments.ATTRIBUTES);
    }

    public static boolean resourcesAttachmentReady() {
        return attachmentReady(ModAttachments.RESOURCES);
    }

    public static boolean skillsAttachmentReady() {
        return attachmentReady(ModAttachments.SKILLS);
    }

    public static boolean questsAttachmentReady() {
        return attachmentReady(ModAttachments.QUESTS);
    }

    private static boolean attachmentReady(Supplier<? extends AttachmentType<?>> attachment) {
        try {
            return attachment.get() != null;
        } catch (RuntimeException e) {
            return false;
        }
    }
}
