package com.yichede.yichederrpg.client;

import com.mojang.blaze3d.platform.InputConstants;
import com.yichede.yichederrpg.client.gui.SkillHotbarOverlay;
import com.yichede.yichederrpg.client.keybind.ModKeyBindings;
import com.yichede.yichederrpg.network.packet.CastActiveSkillPacket;
import com.yichede.yichederrpg.platform.RpgNetworkBridge;
import com.yichede.yichederrpg.skill.SkillContainer;
import net.minecraft.client.Minecraft;
import net.minecraft.network.protocol.game.ServerboundSetCarriedItemPacket;

public final class SkillHotbarModeClient {
    private static final int SHORT_TAB_PRESS_TICKS = 7;
    private static final long AUTO_CLOSE_TICKS = 100L;
    private static final int[] SKILL_KEY_CODES = {
            InputConstants.KEY_1,
            InputConstants.KEY_2,
            InputConstants.KEY_3,
            InputConstants.KEY_4,
            InputConstants.KEY_5,
            InputConstants.KEY_6,
            InputConstants.KEY_7,
            InputConstants.KEY_8,
            InputConstants.KEY_9,
            InputConstants.KEY_0
    };
    private static final String[] SKILL_KEY_LABELS = {
            "1", "2", "3", "4", "5", "6", "7", "8", "9", "0"
    };

    private static boolean active;
    private static boolean tabWasDown;
    private static int tabHeldTicks;
    private static long lastSkillInputGameTime;
    private static int protectedHotbarSlot = -1;
    private static final boolean[] skillKeyWasDown = new boolean[SkillContainer.ACTIVE_SKILL_SLOTS];

    private SkillHotbarModeClient() {
    }

    public static void tick(Minecraft mc) {
        if (mc.player == null || mc.getConnection() == null) {
            reset();
            return;
        }
        if (RpgClientBridge.hasScreen()) {
            deactivate();
            tabWasDown = false;
            tabHeldTicks = 0;
            syncSkillKeyStates(mc);
            return;
        }

        long gameTime = mc.player.level().getGameTime();
        handleToggleKey(mc, gameTime);
        if (!active) {
            syncSkillKeyStates(mc);
            return;
        }

        restoreProtectedHotbarSlot(mc);
        handleSkillKeys(mc, gameTime);
        restoreProtectedHotbarSlot(mc);
        if (gameTime - lastSkillInputGameTime >= AUTO_CLOSE_TICKS) {
            deactivate();
        }
    }

    public static boolean isActive() {
        return active;
    }

    public static void refreshCombatInput(Minecraft mc) {
        if (!active || mc == null || mc.player == null) {
            return;
        }
        lastSkillInputGameTime = mc.player.level().getGameTime();
    }

    public static String keyLabel(int slot) {
        if (slot < 0 || slot >= SKILL_KEY_LABELS.length) {
            return "?";
        }
        return SKILL_KEY_LABELS[slot];
    }

    private static void handleToggleKey(Minecraft mc, long gameTime) {
        boolean fastClickQueued = false;
        if (ModKeyBindings.TOGGLE_SKILL_HOTBAR != null) {
            while (ModKeyBindings.TOGGLE_SKILL_HOTBAR.consumeClick()) {
                fastClickQueued = true;
            }
        }

        boolean tabDown = ModKeyBindings.TOGGLE_SKILL_HOTBAR != null && ModKeyBindings.TOGGLE_SKILL_HOTBAR.isDown();
        if (fastClickQueued && !tabDown) {
            toggle(mc, gameTime);
        }

        if (tabDown) {
            if (!tabWasDown) {
                tabHeldTicks = 0;
            } else {
                tabHeldTicks++;
            }
        } else if (tabWasDown) {
            if (tabHeldTicks <= SHORT_TAB_PRESS_TICKS) {
                toggle(mc, gameTime);
            }
            tabHeldTicks = 0;
        }
        tabWasDown = tabDown;
    }

    private static void toggle(Minecraft mc, long gameTime) {
        if (active) {
            deactivate();
            return;
        }
        active = true;
        lastSkillInputGameTime = gameTime;
        protectedHotbarSlot = mc.player == null ? -1 : mc.player.getInventory().getSelectedSlot();
        syncSkillKeyStates(mc);
    }

    private static void deactivate() {
        active = false;
        protectedHotbarSlot = -1;
        SkillHotbarOverlay.clearAttemptMessage();
    }

    private static void handleSkillKeys(Minecraft mc, long gameTime) {
        for (int i = 0; i < skillKeyWasDown.length; i++) {
            boolean down = isSkillKeyDown(mc, i);
            if (down && !skillKeyWasDown[i]) {
                castSkillSlot(mc, i, gameTime);
                lastSkillInputGameTime = gameTime;
            }
            skillKeyWasDown[i] = down;
        }
    }

    private static void castSkillSlot(Minecraft mc, int slot, long gameTime) {
        if (mc.getConnection() == null) {
            return;
        }
        restoreProtectedHotbarSlot(mc);
        if (!SkillHotbarOverlay.handleSkillAttempt(mc, slot, gameTime)) {
            return;
        }
        RpgNetworkBridge.sendToServer(new CastActiveSkillPacket(slot));
    }

    private static void restoreProtectedHotbarSlot(Minecraft mc) {
        if (mc.player == null || mc.getConnection() == null || protectedHotbarSlot < 0 || protectedHotbarSlot > 8) {
            return;
        }
        if (mc.player.getInventory().getSelectedSlot() == protectedHotbarSlot) {
            return;
        }
        mc.player.getInventory().setSelectedSlot(protectedHotbarSlot);
        mc.getConnection().send(new ServerboundSetCarriedItemPacket(protectedHotbarSlot));
    }

    private static void syncSkillKeyStates(Minecraft mc) {
        for (int i = 0; i < skillKeyWasDown.length; i++) {
            skillKeyWasDown[i] = isSkillKeyDown(mc, i);
        }
    }

    private static boolean isSkillKeyDown(Minecraft mc, int slot) {
        if (slot < 0 || slot >= SKILL_KEY_CODES.length || mc.getWindow() == null) {
            return false;
        }
        return InputConstants.isKeyDown(SKILL_KEY_CODES[slot]);
    }

    private static void reset() {
        deactivate();
        tabWasDown = false;
        tabHeldTicks = 0;
        for (int i = 0; i < skillKeyWasDown.length; i++) {
            skillKeyWasDown[i] = false;
        }
    }
}
