package com.yichede.yichederrpg.client.gui;

import com.yichede.yichederrpg.YiCheDeRPG;
import com.yichede.yichederrpg.api.RPGSystemAPI;
import com.yichede.yichederrpg.api.skill.Skill;
import com.yichede.yichederrpg.client.SkillHotbarModeClient;
import com.yichede.yichederrpg.job.client.ClassProgressText;
import com.yichede.yichederrpg.skill.SkillAvailabilityHelper;
import com.yichede.yichederrpg.skill.SkillContainer;
import com.yichede.yichederrpg.skill.client.SkillClientData;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import com.yichede.yichederrpg.client.gui.GuiGraphics;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

import java.util.List;

public class SkillHotbarOverlay {
    public static final Identifier SKILL_HOTBAR_LAYER =
            Identifier.fromNamespaceAndPath(YiCheDeRPG.MOD_ID, "skill_hotbar");

    private static final int SLOT_SIZE = 20;
    private static final int SLOT_GAP = 2;
    private static final int SLOTS_PER_ROW = 5;
    private static final int PANEL_PADDING = 3;
    private static final long ATTEMPT_MESSAGE_TICKS = 60L;
    private static int attemptedBlockedSlot = -1;
    private static String attemptedBlockedSkillId = "";
    private static Component attemptedBlockedReason = null;
    private static long attemptedBlockedUntil = 0L;

    public static void render(GuiGraphicsExtractor graphics) {
        render(new GuiGraphics(graphics), graphics.deltaTracker());
    }

    public static void render(GuiGraphics graphics, DeltaTracker deltaTracker) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || com.yichede.yichederrpg.client.RpgClientBridge.hideGui() || com.yichede.yichederrpg.client.RpgClientBridge.hasScreen() || !SkillHotbarModeClient.isActive()) {
            return;
        }

        int slotCount = SkillContainer.ACTIVE_SKILL_SLOTS;
        int rowWidth = SLOT_SIZE * SLOTS_PER_ROW + SLOT_GAP * (SLOTS_PER_ROW - 1);
        int screenWidth = mc.getWindow().getGuiScaledWidth();
        int screenHeight = mc.getWindow().getGuiScaledHeight();
        int hotbarRight = screenWidth / 2 + 91;
        int x = Math.max(2, Math.min(hotbarRight + 8, screenWidth - rowWidth - 4));
        int bottomRowY = screenHeight - SLOT_SIZE - 2;
        int topRowY = bottomRowY - SLOT_SIZE - SLOT_GAP;
        long gameTime = mc.player.level().getGameTime();

        int panelY = topRowY - PANEL_PADDING;
        int panelHeight = SLOT_SIZE * 2 + SLOT_GAP + PANEL_PADDING * 2;
        graphics.fill(x - PANEL_PADDING, panelY, x + rowWidth + PANEL_PADDING, panelY + panelHeight, 0xDD15120F);
        drawOutline(graphics, x - PANEL_PADDING, panelY, rowWidth + PANEL_PADDING * 2, panelHeight, 0xFFE0C46C);

        for (int i = 0; i < slotCount; i++) {
            int row = i / SLOTS_PER_ROW;
            int col = i % SLOTS_PER_ROW;
            int slotX = x + col * (SLOT_SIZE + SLOT_GAP);
            int slotY = row == 0 ? topRowY : bottomRowY;
            renderSlot(graphics, mc, slotX, slotY, i, SkillHotbarModeClient.keyLabel(i), gameTime);
        }

        Component blockedReason = activeAttemptBlockedReason(mc, gameTime);
        if (blockedReason != null && panelY >= 13) {
            int textWidth = mc.font.width(blockedReason);
            int textX = x + rowWidth / 2 - textWidth / 2;
            int textY = panelY - 11;
            graphics.fill(textX - 3, textY - 2, textX + textWidth + 3, textY + 9, 0xCC15120F);
            graphics.drawString(mc.font, blockedReason, textX, textY, 0xFFFFD8A6, false);
        }
    }

    public static boolean handleSkillAttempt(Minecraft mc, int slot, long gameTime) {
        SlotState state = slotState(mc, slot, true);
        if (state.empty()) {
            clearAttemptMessage();
            return false;
        }
        if (state.blocked()) {
            showAttemptMessage(state, gameTime);
            return false;
        }
        clearAttemptMessage();
        return true;
    }

    public static void clearAttemptMessage() {
        attemptedBlockedSlot = -1;
        attemptedBlockedSkillId = "";
        attemptedBlockedReason = null;
        attemptedBlockedUntil = 0L;
    }

    private static void renderSlot(GuiGraphics graphics, Minecraft mc, int x, int y,
                                   int slot, String keyLabel, long gameTime) {
        SlotState state = slotState(mc, slot, true);
        boolean empty = state.empty();
        int fillColor = empty ? 0xAA161616 : 0xCC243A52;
        Skill skill = state.skill();
        SkillAvailabilityHelper.Result availability = state.availability();
        boolean blocked = state.blocked();
        if (blocked) {
            fillColor = 0xCC4A2424;
        }
        graphics.fill(x, y, x + SLOT_SIZE, y + SLOT_SIZE, fillColor);
        drawOutline(graphics, x, y, SLOT_SIZE, SLOT_SIZE, empty ? 0xFF555555 : blocked ? 0xFFFF6C55 : 0xFFE0C46C);

        if (!empty) {
            String mark = java.util.Optional.ofNullable(skill)
                    .map(Skill::getDisplayName)
                    .map(Component::getString)
                    .filter(name -> !name.isBlank())
                    .map(name -> name.substring(0, 1))
                    .orElse("?");
            drawCenteredNoShadow(graphics, mc, mark, x + SLOT_SIZE / 2, y + 10, 0xFFFFFFFF);

            long remaining = Math.max(0L, SkillClientData.getCooldowns().getOrDefault(state.skillId(), 0L) - gameTime);
            if (remaining > 0) {
                graphics.fill(x + 1, y + 1, x + SLOT_SIZE - 1, y + SLOT_SIZE - 1, 0xAA000000);
            }
            if (blocked) {
                graphics.fill(x + 1, y + 12, x + SLOT_SIZE - 1, y + SLOT_SIZE - 1, 0xAA000000);
                drawCenteredNoShadow(graphics, mc, SkillAvailabilityHelper.shortLabel(availability, skill).getString(),
                        x + SLOT_SIZE / 2, y + 12, 0xFFFFD8A6);
            }
        }

        drawKeyLabelNoShadow(graphics, mc, keyLabel, x + 2, y + 1, SLOT_SIZE - 4, 0xFFE8E0C8);
    }

    private static SlotState slotState(Minecraft mc, int slot, boolean includeCastCondition) {
        if (mc == null || mc.player == null || slot < 0 || slot >= SkillContainer.ACTIVE_SKILL_SLOTS) {
            return SlotState.empty(slot);
        }
        List<String> equipped = SkillClientData.getEquippedActive();
        String skillId = slot < equipped.size() ? equipped.get(slot) : "";
        if (skillId == null || skillId.isBlank()) {
            return SlotState.empty(slot);
        }
        Skill skill = RPGSystemAPI.getSkillAPI()
                .flatMap(api -> api.getSkill(skillId))
                .orElse(null);
        SkillAvailabilityHelper.Result availability = SkillAvailabilityHelper.check(
                ClassProgressText.currentClass(),
                mc.player,
                skill,
                skillId,
                SkillClientData.getLevel(skillId),
                SkillClientData.getCooldowns().getOrDefault(skillId, 0L),
                includeCastCondition
        );
        return new SlotState(slot, skillId, skill, availability, false);
    }

    private static void showAttemptMessage(SlotState state, long gameTime) {
        attemptedBlockedSlot = state.slot();
        attemptedBlockedSkillId = state.skillId();
        attemptedBlockedReason = state.blockedReason();
        attemptedBlockedUntil = gameTime + ATTEMPT_MESSAGE_TICKS;
    }

    private static Component activeAttemptBlockedReason(Minecraft mc, long gameTime) {
        if (attemptedBlockedReason == null || gameTime > attemptedBlockedUntil) {
            clearAttemptMessage();
            return null;
        }
        SlotState current = slotState(mc, attemptedBlockedSlot, true);
        if (current.empty()
                || !current.skillId().equals(attemptedBlockedSkillId)
                || !current.blocked()) {
            clearAttemptMessage();
            return null;
        }
        attemptedBlockedReason = current.blockedReason();
        return attemptedBlockedReason;
    }

    private record SlotState(int slot, String skillId, Skill skill,
                             SkillAvailabilityHelper.Result availability, boolean empty) {
        private static SlotState empty(int slot) {
            return new SlotState(slot, "", null,
                    new SkillAvailabilityHelper.Result(SkillAvailabilityHelper.State.UNKNOWN, 0), true);
        }

        private boolean blocked() {
            return !empty && !availability.usable();
        }

        private Component blockedReason() {
            Component skillName = skill == null ? Component.literal(skillId) : skill.getDisplayName();
            return Component.translatable("screen.yichederrpg.skill_hotbar.unusable",
                    skillName, SkillAvailabilityHelper.label(availability, skill));
        }
    }

    private static void drawCenteredNoShadow(GuiGraphics graphics, Minecraft mc, String text, int centerX, int y, int color) {
        graphics.drawString(mc.font, text, centerX - mc.font.width(text) / 2, y, color, false);
    }

    private static void drawKeyLabelNoShadow(GuiGraphics graphics, Minecraft mc, String text, int x, int y, int maxWidth, int color) {
        int width = mc.font.width(text);
        if (width <= maxWidth) {
            graphics.drawString(mc.font, text, x, y, color, false);
            return;
        }

        float scale = Math.max(0.55F, maxWidth / (float) width);
        graphics.pose().pushPose();
        graphics.pose().translate(x, y, 0.0F);
        graphics.pose().scale(scale, scale, 1.0F);
        graphics.drawString(mc.font, text, 0, 0, color, false);
        graphics.pose().popPose();
    }

    private static void drawOutline(GuiGraphics graphics, int x, int y, int width, int height, int color) {
        graphics.fill(x, y, x + width, y + 1, color);
        graphics.fill(x, y + height - 1, x + width, y + height, color);
        graphics.fill(x, y, x + 1, y + height, color);
        graphics.fill(x + width - 1, y, x + width, y + height, color);
    }
}
