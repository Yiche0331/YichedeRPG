package com.yichede.yichederrpg.api.quest;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.item.ItemStack;

public record QuestReward(
    RewardType type,
    int amount,
    ItemStack itemStack
) {
    
    public static final Codec<QuestReward> CODEC = RecordCodecBuilder.create(instance ->
            instance.group(
                    RewardType.CODEC.fieldOf("type").forGetter(QuestReward::type),
                    Codec.INT.fieldOf("amount").forGetter(QuestReward::amount),
                    ItemStack.CODEC.optionalFieldOf("item", ItemStack.EMPTY).forGetter(QuestReward::itemStack)
            ).apply(instance, QuestReward::new)
    );

    public static QuestReward experience(int amount) {
        return new QuestReward(RewardType.EXPERIENCE, amount, ItemStack.EMPTY);
    }
    
    public static QuestReward item(ItemStack stack) {
        return new QuestReward(RewardType.ITEM, stack.getCount(), stack);
    }
    
    public enum RewardType implements StringRepresentable {
        EXPERIENCE("exp"),
        ITEM("item"),
        SKILL_POINT("skill_point"),
        ATTRIBUTE_POINT("attr_point");

        public static final Codec<RewardType> CODEC = StringRepresentable.fromEnum(RewardType::values);
        private final String id;

        RewardType(String id) {
            this.id = id;
        }

        @Override
        public String getSerializedName() {
            return id;
        }
    }
}
