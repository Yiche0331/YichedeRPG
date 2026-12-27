package com.yichede.yichederrpg.api.quest;

import com.mojang.serialization.Codec;
import net.minecraft.util.StringRepresentable;

public enum QuestMode implements StringRepresentable {
    SOLO("solo", "單人"),
    PARTY("party", "組隊");

    public static final Codec<QuestMode> CODEC = StringRepresentable.fromEnum(QuestMode::values);

    private final String id;
    private final String displayName;

    QuestMode(String id, String displayName) {
        this.id = id;
        this.displayName = displayName;
    }

    public String getDisplayName() {
        return displayName;
    }

    @Override
    public String getSerializedName() {
        return id;
    }
}
