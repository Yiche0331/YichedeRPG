package com.yichede.yichederrpg.client.gui;

import com.yichede.yichederrpg.YiCheDeRPG;
import com.yichede.yichederrpg.api.quest.Quest;
import com.yichede.yichederrpg.dimension.ModDimensions;
import com.yichede.yichederrpg.dungeon.client.DungeonTimerClientData;
import com.yichede.yichederrpg.hubraid.client.HubRaidClientData;
import com.yichede.yichederrpg.nest.client.NestClientData;
import com.yichede.yichederrpg.platform.RpgRegistryBridge;
import com.yichede.yichederrpg.quest.client.QuestClientData;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import com.yichede.yichederrpg.client.gui.GuiGraphics;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;

import java.util.ArrayList;
import java.util.List;

public final class QuestHudOverlay {
    public static final Identifier QUEST_HUD_LAYER = Identifier.fromNamespaceAndPath(
            YiCheDeRPG.MOD_ID, "quest_hud");

    private static final int MIN_WIDTH = 128;
    private static final int MAX_WIDTH = 178;
    private static final int MARGIN = 8;
    private static final int TOP_MARGIN = 42;
    private static final int HOTBAR_RESERVED_HEIGHT = 72;
    private static final int CLASS_DETAIL_LINES = 6;
    private static final int TITLE_COLOR = 0xFFFFD36A;
    private static final int TEXT_COLOR = 0xFFF3E8D0;
    private static final int MUTED_COLOR = 0xFFBFAF93;
    private static final int DONE_COLOR = 0xFF72E08B;
    private static final int BAR_BG = 0xAA000000;
    private static final int BAR_FILL = 0xFF73C269;

    private QuestHudOverlay() {
    }

    public static void render(GuiGraphicsExtractor graphics) {
        render(new GuiGraphics(graphics), graphics.deltaTracker());
    }

    public static void render(GuiGraphics graphics, DeltaTracker deltaTracker) {
        Minecraft mc = Minecraft.getInstance();
        Player player = mc.player;
        var currentScreen = com.yichede.yichederrpg.client.RpgClientBridge.screen();
        if (player == null || com.yichede.yichederrpg.client.RpgClientBridge.hideGui() || (currentScreen != null && !(currentScreen instanceof ChatScreen))) {
            return;
        }

        List<Quest> activeQuests = QuestClientData.getActiveQuests();
        boolean hasNestEvent = NestClientData.isActive();
        boolean hasHubRaidEvent = HubRaidClientData.isActive();
        boolean hasDungeonTimer = DungeonTimerClientData.isActive()
                && mc.level != null
                && ModDimensions.isDungeon(mc.level);
        if (!hasDungeonTimer && !hasHubRaidEvent && !hasNestEvent && activeQuests.isEmpty()) {
            return;
        }

        int screenWidth = mc.getWindow().getGuiScaledWidth();
        int screenHeight = mc.getWindow().getGuiScaledHeight();
        if (screenWidth < 260 || screenHeight < 160) {
            return;
        }

        int width = Math.min(MAX_WIDTH, Math.max(MIN_WIDTH, screenWidth / 4));
        int x = screenWidth - width - MARGIN;
        int y = TOP_MARGIN;
        int maxBottom = screenHeight - HOTBAR_RESERVED_HEIGHT;
        int contentWidth = width - 12;

        int titleHeight = 16;
        drawBox(graphics, x, y, width, titleHeight, 0xAA17110A, 0xFF6B4A21);
        graphics.drawString(mc.font, Component.translatable("screen.yichederrpg.quest_hud.title"), x + 6, y + 4, TITLE_COLOR, false);
        y += titleHeight + 4;

        if (hasHubRaidEvent) {
            int boxHeight = hubRaidEventBoxHeight();
            if (y + boxHeight <= maxBottom) {
                drawHubRaidEventBox(graphics, mc, x, y, width, contentWidth);
                y += boxHeight + 4;
            }
        }

        if (hasDungeonTimer) {
            int boxHeight = dungeonTimerBoxHeight();
            if (y + boxHeight <= maxBottom) {
                drawDungeonTimerBox(graphics, mc, x, y, width, contentWidth);
                y += boxHeight + 4;
            }
        }

        if (hasNestEvent) {
            int boxHeight = nestEventBoxHeight();
            if (y + boxHeight <= maxBottom) {
                drawNestEventBox(graphics, mc, x, y, width, contentWidth);
                y += boxHeight + 4;
            }
        }

        int rendered = 0;
        for (Quest quest : activeQuests) {
            List<FormattedCharSequence> nameLines = limitLines(mc.font.split(quest.displayName(), contentWidth), 2);
            List<FormattedCharSequence> detailLines = new ArrayList<>();
            for (String detail : questRequirementLines(player, quest)) {
                detailLines.addAll(limitLines(mc.font.split(Component.literal(detail), contentWidth - 6), 2 - detailLines.size()));
                if (detailLines.size() >= 2) {
                    break;
                }
            }

            int boxHeight = 11 + nameLines.size() * 10 + detailLines.size() * 10 + 14;
            if (y + boxHeight > maxBottom) {
                drawMoreLine(graphics, mc, x, y, width, activeQuests.size() - rendered);
                break;
            }

            drawQuestBox(graphics, mc, quest, x, y, width, nameLines, detailLines);
            y += boxHeight + 4;
            rendered++;
        }
    }

    private static int nestEventBoxHeight() {
        return 62;
    }

    private static int hubRaidEventBoxHeight() {
        return 62;
    }

    private static int dungeonTimerBoxHeight() {
        return 64;
    }

    private static void drawDungeonTimerBox(GuiGraphics graphics, Minecraft mc, int x, int y, int width, int contentWidth) {
        drawBox(graphics, x, y, width, dungeonTimerBoxHeight(), 0xAA101923, 0xFF4FA9D8);

        Component dungeonName = Component.translatable("dungeon.yichederrpg." + DungeonTimerClientData.dungeonTypeId());
        List<FormattedCharSequence> titleLines = limitLines(mc.font.split(
                Component.translatable("screen.yichederrpg.dungeon_timer.title", dungeonName), contentWidth), 1);
        int lineY = y + 5;
        for (FormattedCharSequence line : titleLines) {
            graphics.drawString(mc.font, line, x + 6, lineY, 0xFFBDEBFF, false);
            lineY += 11;
        }

        int remainingSeconds = DungeonTimerClientData.remainingSeconds();
        int timeColor = remainingSeconds <= 60 ? 0xFFFF7777 : TEXT_COLOR;
        graphics.drawString(mc.font, Component.translatable(
                "screen.yichederrpg.dungeon_timer.remaining",
                formatDuration(remainingSeconds)), x + 6, lineY, timeColor, false);

        int barX = x + 6;
        int objectiveY = y + 30;
        for (var line : limitLines(mc.font.split(Component.literal(DungeonTimerClientData.objective()), contentWidth), 2)) {
            graphics.drawString(mc.font, line, x + 6, objectiveY, 0xFFBDEBFF, false); objectiveY += 10;
        }
        int barY = y + 55;
        int barWidth = width - 12;
        graphics.fill(barX, barY, barX + barWidth, barY + 4, BAR_BG);
        int filled = (int) Math.round((barWidth - 2) * DungeonTimerClientData.progress());
        graphics.fill(barX + 1, barY + 1, barX + 1 + filled, barY + 3,
                remainingSeconds <= 60 ? 0xFFFF6666 : 0xFF4FA9D8);
    }

    private static String formatDuration(int totalSeconds) {
        int minutes = Math.max(0, totalSeconds) / 60;
        int seconds = Math.max(0, totalSeconds) % 60;
        return minutes + ":" + (seconds < 10 ? "0" : "") + seconds;
    }

    private static void drawHubRaidEventBox(GuiGraphics graphics, Minecraft mc, int x, int y, int width, int contentWidth) {
        drawBox(graphics, x, y, width, hubRaidEventBoxHeight(), 0xAA0D1D24, 0xFF64CFE3);

        int lineY = y + 5;
        List<FormattedCharSequence> titleLines = limitLines(mc.font.split(Component.literal(HubRaidClientData.title()), contentWidth), 1);
        for (FormattedCharSequence line : titleLines) {
            graphics.drawString(mc.font, line, x + 6, lineY, 0xFFBFF7FF, false);
            lineY += 10;
        }

        graphics.drawString(mc.font, Component.literal(HubRaidClientData.objective()), x + 6, lineY, TEXT_COLOR, false);
        lineY += 10;

        int barX = x + 6;
        int barY = lineY + 1;
        int barWidth = width - 12;
        graphics.fill(barX, barY, barX + barWidth, barY + 4, BAR_BG);
        int filled = (int) Math.round((barWidth - 2) * Math.max(0.0F, Math.min(1.0F, HubRaidClientData.progress())));
        graphics.fill(barX + 1, barY + 1, barX + 1 + filled, barY + 3, 0xFF64CFE3);

        lineY = barY + 8;
        if (!HubRaidClientData.line1().isBlank()) {
            graphics.drawString(mc.font, Component.literal(HubRaidClientData.line1()), x + 8, lineY, MUTED_COLOR, false);
            lineY += 10;
        }
        if (!HubRaidClientData.line2().isBlank()) {
            graphics.drawString(mc.font, Component.literal(HubRaidClientData.line2()), x + 8, lineY, MUTED_COLOR, false);
        }
    }

    private static void drawNestEventBox(GuiGraphics graphics, Minecraft mc, int x, int y, int width, int contentWidth) {
        drawBox(graphics, x, y, width, nestEventBoxHeight(), 0xAA171322, 0xFF8D65FF);

        int lineY = y + 5;
        List<FormattedCharSequence> titleLines = limitLines(mc.font.split(Component.literal(NestClientData.title()), contentWidth), 1);
        for (FormattedCharSequence line : titleLines) {
            graphics.drawString(mc.font, line, x + 6, lineY, 0xFFD8C6FF, false);
            lineY += 10;
        }

        graphics.drawString(mc.font, Component.literal(NestClientData.objective()), x + 6, lineY, TEXT_COLOR, false);
        lineY += 10;

        int barX = x + 6;
        int barY = lineY + 1;
        int barWidth = width - 12;
        graphics.fill(barX, barY, barX + barWidth, barY + 4, BAR_BG);
        int filled = (int) Math.round((barWidth - 2) * Math.max(0.0F, Math.min(1.0F, NestClientData.progress())));
        graphics.fill(barX + 1, barY + 1, barX + 1 + filled, barY + 3, 0xFF9E7DFF);

        lineY = barY + 8;
        if (!NestClientData.line1().isBlank()) {
            graphics.drawString(mc.font, Component.literal(NestClientData.line1()), x + 8, lineY, MUTED_COLOR, false);
            lineY += 10;
        }
        if (!NestClientData.line2().isBlank()) {
            graphics.drawString(mc.font, Component.literal(NestClientData.line2()), x + 8, lineY, MUTED_COLOR, false);
        }
    }

    private static void drawQuestBox(GuiGraphics graphics, Minecraft mc, Quest quest, int x, int y, int width,
                                     List<FormattedCharSequence> nameLines, List<FormattedCharSequence> detailLines) {
        int boxHeight = 11 + nameLines.size() * 10 + detailLines.size() * 10 + 14;
        int borderColor = quest.completed() ? 0xFF3F8C4B : 0xFF5E4A2D;
        drawBox(graphics, x, y, width, boxHeight, 0xAA1D1710, borderColor);

        int lineY = y + 5;
        int textColor = quest.completed() ? DONE_COLOR : TEXT_COLOR;
        for (FormattedCharSequence line : nameLines) {
            graphics.drawString(mc.font, line, x + 6, lineY, textColor, false);
            lineY += 10;
        }

        String progress = quest.completed()
                ? Component.translatable("screen.yichederrpg.quest_hud.completed").getString()
                : progressText(quest);
        graphics.drawString(mc.font, progress, x + 6, lineY, quest.completed() ? DONE_COLOR : MUTED_COLOR, false);

        int barX = x + 6;
        int barY = lineY + 10;
        int barWidth = width - 12;
        graphics.fill(barX, barY, barX + barWidth, barY + 4, BAR_BG);
        int filled = (int) Math.round((barWidth - 2) * Math.max(0.0D, Math.min(1.0D, quest.getProgressPercent() / 100.0D)));
        graphics.fill(barX + 1, barY + 1, barX + 1 + filled, barY + 3, quest.completed() ? DONE_COLOR : BAR_FILL);

        lineY = barY + 8;
        for (FormattedCharSequence line : detailLines) {
            graphics.drawString(mc.font, line, x + 8, lineY, MUTED_COLOR, false);
            lineY += 10;
        }
    }

    private static void drawMoreLine(GuiGraphics graphics, Minecraft mc, int x, int y, int width, int remaining) {
        if (remaining <= 0) {
            return;
        }
        drawBox(graphics, x, y, width, 16, 0xAA17110A, 0xFF5E4A2D);
        graphics.drawString(mc.font, Component.translatable("screen.yichederrpg.quest_hud.more", remaining),
                x + 6, y + 4, MUTED_COLOR, false);
    }

    private static void drawBox(GuiGraphics graphics, int x, int y, int width, int height, int fill, int border) {
        graphics.fill(x, y, x + width, y + height, fill);
        graphics.fill(x, y, x + width, y + 1, border);
        graphics.fill(x, y + height - 1, x + width, y + height, border);
        graphics.fill(x, y, x + 1, y + height, border);
        graphics.fill(x + width - 1, y, x + width, y + height, border);
    }

    private static List<FormattedCharSequence> limitLines(List<FormattedCharSequence> lines, int maxLines) {
        if (maxLines <= 0 || lines.isEmpty()) {
            return List.of();
        }
        return lines.size() <= maxLines ? lines : lines.subList(0, maxLines);
    }

    private static List<String> questRequirementLines(Player player, Quest quest) {
        String typeId = quest.typeId();
        if ("yichederrpg:universal".equals(typeId)) {
            return universalRequirementLines(player, quest);
        }
        if ("yichederrpg:composite_collect".equals(typeId)) {
            return compositeRequirementLines(player, quest);
        }
        if ("yichederrpg:collect_item".equals(typeId)) {
            String itemId = quest.params().get("item");
            return List.of("\u9700\u6c42: " + itemName(itemId) + "  " + countItemsInInventory(player, itemId) + " / " + quest.targetAmount());
        }
        if ("yichederrpg:kill_specific_mob".equals(typeId) || "yichederrpg:kill_specific".equals(typeId)) {
            String entityId = quest.params().getOrDefault("entity", quest.params().get("kill_entity"));
            return List.of("\u64ca\u6557: " + entityName(entityId) + "  " + quest.currentProgress() + " / " + quest.targetAmount());
        }
        if ("yichederrpg:kill_and_submit".equals(typeId)) {
            String entityId = quest.params().get("kill_entity");
            String itemId = quest.params().get("submit_item");
            int submitAmount = parseInt(quest.params().get("submit_amount"), quest.targetAmount());
            return List.of(
                    "\u64ca\u6557: " + entityName(entityId) + "  " + quest.currentProgress() + " / " + parseInt(quest.params().get("kill_amount"), quest.targetAmount()),
                    "\u63d0\u4ea4: " + itemName(itemId) + "  " + countItemsInInventory(player, itemId) + " / " + submitAmount
            );
        }
        if ("yichederrpg:explore".equals(typeId) || "yichederrpg:explore_location".equals(typeId)) {
            return List.of("\u524d\u5f80: " + dimensionName(quest.params().get("dimension")));
        }
        if ("yichederrpg:dungeon_complete".equals(typeId)) {
            return List.of("\u5b8c\u6210\u6307\u5b9a\u526f\u672c  " + progressText(quest));
        }
        return List.of(quest.description().getString());
    }

    private static List<String> compositeRequirementLines(Player player, Quest quest) {
        try {
            int count = parseInt(quest.params().get("item_count"), 0);
            List<String> lines = new ArrayList<>();
            for (int i = 0; i < count; i++) {
                String itemId = quest.params().get("item_" + i);
                int target = parseInt(quest.params().get("amount_" + i), 0);
                lines.add(itemName(itemId) + "  " + countItemsInInventory(player, itemId) + " / " + target);
            }
            return lines.isEmpty() ? List.of(quest.description().getString()) : lines;
        } catch (Exception ignored) {
            return List.of(quest.description().getString());
        }
    }

    private static List<String> universalRequirementLines(Player player, Quest quest) {
        try {
            int count = parseInt(quest.params().get("obj_count"), 0);
            List<String> lines = new ArrayList<>();
            for (int i = 0; i < count; i++) {
                String type = quest.params().get("obj_" + i + "_type");
                String targetId = quest.params().get("obj_" + i + "_target");
                int amount = parseInt(quest.params().get("obj_" + i + "_amount"), 0);
                int progress = parseInt(quest.params().get("obj_" + i + "_progress"), 0);
                if ("kill".equals(type)) {
                    lines.add("\u64ca\u6557: " + entityName(targetId) + "  " + progress + " / " + amount);
                } else {
                    lines.add("\u8490\u96c6: " + itemName(targetId) + "  " + countItemsInInventory(player, targetId) + " / " + amount);
                }
            }
            return lines.isEmpty() ? List.of(quest.description().getString()) : lines;
        } catch (Exception ignored) {
            return List.of(quest.description().getString());
        }
    }

    private static String progressText(Quest quest) {
        if (quest.targetAmount() <= 0) {
            return quest.completed()
                    ? Component.translatable("screen.yichederrpg.quest_hud.completed").getString()
                    : Component.translatable("screen.yichederrpg.quest_hud.in_progress").getString();
        }
        return quest.currentProgress() + " / " + quest.targetAmount();
    }

    private static String itemName(String itemId) {
        Identifier id = safeLocation(itemId);
        if (id == null) {
            return itemId == null || itemId.isBlank() ? "\u672a\u77e5\u7269\u54c1" : itemId;
        }
        Item item = RpgRegistryBridge.itemOrAir(id);
        return item == Items.AIR ? itemId : item.getName(item.getDefaultInstance()).getString();
    }

    private static String entityName(String entityId) {
        Identifier id = safeLocation(entityId);
        if (id == null) {
            return entityId == null || entityId.isBlank() ? "\u672a\u77e5\u76ee\u6a19" : entityId;
        }
        return RpgRegistryBridge.entityType(id)
                .map(type -> type.getDescription().getString())
                .orElse(entityId);
    }

    private static String dimensionName(String dimensionId) {
        if (dimensionId == null || dimensionId.isBlank()) {
            return "\u672a\u77e5\u7dad\u5ea6";
        }
        return switch (dimensionId) {
            case "minecraft:overworld" -> "\u4e3b\u4e16\u754c";
            case "minecraft:the_nether" -> "\u5730\u7344";
            case "minecraft:the_end" -> "\u7d42\u754c";
            case "yichederrpg:rpg_hub" -> "RPG \u5927\u5ef3";
            default -> dimensionId;
        };
    }

    private static int countItemsInInventory(Player player, String itemId) {
        Identifier id = safeLocation(itemId);
        if (player == null || id == null) {
            return 0;
        }
        Item item = RpgRegistryBridge.itemOrAir(id);
        if (item == Items.AIR) {
            return 0;
        }

        int total = 0;
        for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
            if (player.getInventory().getItem(i).is(item)) {
                total += player.getInventory().getItem(i).getCount();
            }
        }
        return total;
    }

    private static Identifier safeLocation(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        try {
            return Identifier.parse(value);
        } catch (Exception ignored) {
            return null;
        }
    }

    private static int parseInt(String value, int fallback) {
        try {
            return value == null ? fallback : Integer.parseInt(value);
        } catch (NumberFormatException ignored) {
            return fallback;
        }
    }

}
