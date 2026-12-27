package com.yichede.yichederrpg.accessory;

public final class SpaceRingSidebarState {
    private static boolean expanded = true;

    private SpaceRingSidebarState() {
    }

    public static boolean isExpanded() {
        return expanded;
    }

    public static void toggle() {
        expanded = !expanded;
    }
}
