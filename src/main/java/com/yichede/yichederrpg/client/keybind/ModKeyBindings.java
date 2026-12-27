package com.yichede.yichederrpg.client.keybind;

import com.mojang.blaze3d.platform.InputConstants;
import com.yichede.yichederrpg.YiCheDeRPG;
import net.minecraft.client.KeyMapping;
import net.minecraft.resources.Identifier;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.client.settings.KeyConflictContext;

public class ModKeyBindings {
    public static final KeyMapping.Category RPG_CATEGORY = new KeyMapping.Category(
            Identifier.fromNamespaceAndPath(YiCheDeRPG.MOD_ID, "rpg_system"));

    public static KeyMapping OPEN_CHARACTER;
    public static KeyMapping OPEN_SKILL_TREE;
    public static KeyMapping TOGGLE_SKILL_HOTBAR;
    public static KeyMapping FIREARM_RELOAD;

    public static void registerKeyMappings(RegisterKeyMappingsEvent event) {
        event.registerCategory(RPG_CATEGORY);
        OPEN_CHARACTER = new KeyMapping(
                "key." + YiCheDeRPG.MOD_ID + ".open_character",
                InputConstants.Type.KEYBOARD,
                InputConstants.KEY_C,
                RPG_CATEGORY
        );
        event.register(OPEN_CHARACTER);

        OPEN_SKILL_TREE = new KeyMapping(
                "key." + YiCheDeRPG.MOD_ID + ".open_skill_tree",
                InputConstants.Type.KEYBOARD,
                InputConstants.KEY_K,
                RPG_CATEGORY
        );
        event.register(OPEN_SKILL_TREE);

        TOGGLE_SKILL_HOTBAR = new KeyMapping(
                "key." + YiCheDeRPG.MOD_ID + ".toggle_skill_hotbar",
                KeyConflictContext.IN_GAME,
                InputConstants.Type.KEYBOARD,
                InputConstants.KEY_TAB,
                RPG_CATEGORY
        );
        event.register(TOGGLE_SKILL_HOTBAR);

        FIREARM_RELOAD = new KeyMapping(
                "key." + YiCheDeRPG.MOD_ID + ".firearm_reload",
                KeyConflictContext.IN_GAME,
                InputConstants.Type.KEYBOARD,
                InputConstants.KEY_R,
                RPG_CATEGORY
        );
        event.register(FIREARM_RELOAD);
    }
}
