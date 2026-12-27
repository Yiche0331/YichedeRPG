package com.yichede.yichederrpg.api.quest;

import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

public abstract class QuestType {
    
    protected final Identifier id;
    protected final Component displayName;
    
    public QuestType(Identifier id, Component displayName) {
        this.id = id;
        this.displayName = displayName;
    }
    
    public Identifier getId() {
        return id;
    }
    
    public String getStringId() {
        return id.toString();
    }
    
    public Component getDisplayName() {
        return displayName;
    }
    
    public abstract int generateTargetAmount(QuestDifficulty difficulty);
    
    public abstract Component generateDescription(int targetAmount);
    
    public abstract boolean matchesEvent(Object event);
    
    public abstract int getProgressFromEvent(Object event);
}

