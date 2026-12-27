package com.yichede.yichederrpg.registry;

import com.yichede.yichederrpg.YiCheDeRPG;
import com.yichede.yichederrpg.accessory.AccessoryContainer;
import com.yichede.yichederrpg.alchemy.AlchemyPlayerData;
import com.yichede.yichederrpg.attribute.AttributeContainer;
import com.yichede.yichederrpg.job.ClassQuestContainer;
import com.yichede.yichederrpg.lifeskill.LifeSkillContainer;
import com.yichede.yichederrpg.party.PartyMembership;
import com.yichede.yichederrpg.quest.QuestContainer;
import com.yichede.yichederrpg.resource.ResourceContainer;
import com.yichede.yichederrpg.skill.SkillContainer;
import com.yichede.yichederrpg.skilltree.SkillTreeContainer;
import net.minecraft.network.codec.ByteBufCodecs;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

import java.util.function.Supplier;

public class ModAttachments {
    
    public static final DeferredRegister<AttachmentType<?>> ATTACHMENT_TYPES = 
            DeferredRegister.create(NeoForgeRegistries.Keys.ATTACHMENT_TYPES, YiCheDeRPG.MOD_ID);
    
    // 屬性容器（自動持久化，手動網絡同步）
    public static final Supplier<AttachmentType<AttributeContainer>> ATTRIBUTES = 
            ATTACHMENT_TYPES.register("attributes", () -> 
                    AttachmentType.builder(AttributeContainer::new)
                            .serialize(AttributeContainer.CODEC)
                            .copyOnDeath()
                            .build()
            );
    
    // 資源容器
    public static final Supplier<AttachmentType<ResourceContainer>> RESOURCES = 
            ATTACHMENT_TYPES.register("resources", () -> 
                    AttachmentType.builder(ResourceContainer::new)
                            .serialize(ResourceContainer.CODEC)
                            .build()
            );
    
    // 技能容器
    public static final Supplier<AttachmentType<SkillContainer>> SKILLS = 
            ATTACHMENT_TYPES.register("skills", () -> 
                    AttachmentType.builder(SkillContainer::new)
                            .serialize(SkillContainer.CODEC)
                            .copyOnDeath()
                            .build()
            );

    public static final Supplier<AttachmentType<SkillTreeContainer>> SKILL_TREE =
            ATTACHMENT_TYPES.register("skill_tree", () ->
                    AttachmentType.builder(SkillTreeContainer::new)
                            .serialize(SkillTreeContainer.CODEC)
                            .copyOnDeath()
                            .build()
            );
    
    // 任務容器
    public static final Supplier<AttachmentType<QuestContainer>> QUESTS =
            ATTACHMENT_TYPES.register("quests", () ->
                    AttachmentType.builder(QuestContainer::new)
                            .serialize(QuestContainer.CODEC)
                            .copyOnDeath()
                            .build()
            );

    // 武器欄位容器
    public static final Supplier<AttachmentType<AccessoryContainer>> ACCESSORIES =
            ATTACHMENT_TYPES.register("accessories", () ->
                    AttachmentType.builder(AccessoryContainer::new)
                            .serialize(AccessoryContainer.CODEC)
                            .copyOnDeath()
                            .build()
            );

    public static final Supplier<AttachmentType<LifeSkillContainer>> LIFE_SKILLS =
            ATTACHMENT_TYPES.register("life_skills", () ->
                    AttachmentType.builder(LifeSkillContainer::new)
                            .serialize(LifeSkillContainer.CODEC)
                            .copyOnDeath()
                            .build()
            );

    // 隊伍成員關聯（僅儲存玩家所屬隊伍/邀請）
    public static final Supplier<AttachmentType<PartyMembership>> PARTY_MEMBERSHIP =
            ATTACHMENT_TYPES.register("party_membership", () ->
                    AttachmentType.builder(PartyMembership::new)
                            .serialize(PartyMembership.CODEC)
                            .copyOnDeath()
                            .build()
            );

    public static final Supplier<AttachmentType<ClassQuestContainer>> CLASS_QUEST =
            ATTACHMENT_TYPES.register("class_quest", () ->
                    AttachmentType.builder(ClassQuestContainer::new)
                            .serialize(ClassQuestContainer.CODEC)
                            .copyOnDeath()
                            .build()
            );

    public static final Supplier<AttachmentType<com.yichede.yichederrpg.progression.LifeGrowthState>> LIFE_GROWTH =
            ATTACHMENT_TYPES.register("life_growth", () ->
                    AttachmentType.builder(com.yichede.yichederrpg.progression.LifeGrowthState::new)
                            .serialize(com.yichede.yichederrpg.progression.LifeGrowthState.CODEC)
                            .copyOnDeath().build());

    public static final Supplier<AttachmentType<AlchemyPlayerData>> ALCHEMY =
            ATTACHMENT_TYPES.register("alchemy", () ->
                    AttachmentType.builder(AlchemyPlayerData::new)
                            .serialize(AlchemyPlayerData.CODEC)
                            .build()
            );

    public static final Supplier<AttachmentType<Boolean>> PESTICIDE_FRENZIED =
            ATTACHMENT_TYPES.register("pesticide_frenzied", () ->
                    AttachmentType.builder(() -> false)
                            .sync(ByteBufCodecs.BOOL)
                            .build()
            );

    public static void register(IEventBus eventBus) {
        ATTACHMENT_TYPES.register(eventBus);
        YiCheDeRPG.LOGGER.info("數據附件註冊完成！");
    }
}
