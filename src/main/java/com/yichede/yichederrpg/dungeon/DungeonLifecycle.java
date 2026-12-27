package com.yichede.yichederrpg.dungeon;

public enum DungeonLifecycle {
    PREPARING, READY, ENTERING, RUNNING, BOSS, EXTRACTING, ABORTED;
    public boolean mayEnter(DungeonLifecycle next) {
        if (next == this) return true;
        if (next == ABORTED) return true;
        return switch (this) {
            case PREPARING -> next == READY;
            case READY -> next == ENTERING;
            case ENTERING -> next == RUNNING;
            case RUNNING -> next == BOSS || next == EXTRACTING;
            case BOSS -> next == EXTRACTING;
            default -> false;
        };
    }
}
