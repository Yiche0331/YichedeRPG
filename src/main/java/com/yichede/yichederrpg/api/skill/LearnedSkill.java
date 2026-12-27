package com.yichede.yichederrpg.api.skill;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

public record LearnedSkill(
    String skillId,
    int level,
    int usageCount,
    int booksUsed
) {
    
    public static final Codec<LearnedSkill> CODEC = RecordCodecBuilder.create(instance ->
            instance.group(
                    Codec.STRING.fieldOf("skillId").forGetter(LearnedSkill::skillId),
                    Codec.INT.fieldOf("level").forGetter(LearnedSkill::level),
                    Codec.INT.fieldOf("usageCount").forGetter(LearnedSkill::usageCount),
                    Codec.INT.fieldOf("booksUsed").forGetter(LearnedSkill::booksUsed)
            ).apply(instance, LearnedSkill::new)
    );
    
    public static LearnedSkill create(String skillId) {
        return new LearnedSkill(skillId, 1, 0, 1);
    }
    
    public LearnedSkill incrementUsage() {
        return new LearnedSkill(skillId, level, usageCount + 1, booksUsed);
    }
    
    public LearnedSkill addBook() {
        return new LearnedSkill(skillId, level, usageCount, booksUsed + 1);
    }
    
    public LearnedSkill levelUp() {
        return new LearnedSkill(skillId, level + 1, usageCount, booksUsed);
    }
}
