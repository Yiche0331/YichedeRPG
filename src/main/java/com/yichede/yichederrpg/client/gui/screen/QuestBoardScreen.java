package com.yichede.yichederrpg.client.gui.screen;

import com.yichede.yichederrpg.api.quest.Quest;
import com.yichede.yichederrpg.api.quest.QuestMode;
import com.yichede.yichederrpg.api.quest.QuestReward;
import com.yichede.yichederrpg.experience.ExperienceBalance;
import com.yichede.yichederrpg.network.packet.quest.AcceptQuestPacket;
import com.yichede.yichederrpg.network.packet.quest.AbandonQuestPacket;
import com.yichede.yichederrpg.network.packet.quest.CompleteQuestPacket;
import com.yichede.yichederrpg.network.packet.quest.RequestQuestRefreshPacket;
import com.yichede.yichederrpg.platform.RpgNetworkBridge;
import com.yichede.yichederrpg.platform.RpgRegistryBridge;
import com.yichede.yichederrpg.quest.QuestConfig;
import com.yichede.yichederrpg.quest.SpiritVeinMainQuestManager;
import com.yichede.yichederrpg.quest.TutorialQuestManager;
import com.yichede.yichederrpg.quest.client.QuestClientData;
import net.minecraft.client.Minecraft;
import com.yichede.yichederrpg.client.gui.GuiGraphics;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Renderable;
import com.yichede.yichederrpg.client.gui.RpgScreenBridge;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;

import java.util.List;

public class QuestBoardScreen extends RpgScreenBridge {

    private static final int PANEL = 0xEE1F1A16;
    private static final int PANEL_INNER = 0xF0E4D0AA;
    private static final int PANEL_LINE = 0xFF5A3B1E;
    private static final int TEXT_DARK = 0xFF21170D;
    private static final int TEXT_MUTED = 0xFF5F5142;
    private static final int TEXT_GOLD = 0xFF8A5A10;
    private static final int TEXT_GREEN = 0xFF1E7A3A;
    private static final int TEXT_RED = 0xFF9C2E25;
    private static final int QUEST_ROW_HEIGHT = 16;
    private static final int LIST_WIDTH = 194;

    private Quest selectedQuest;
    private Button actionButton;
    private Button abandonButton;
    private int panelX;
    private int panelY;
    private int panelWidth;
    private int panelHeight;
    private int lastDataVersion = -1;
    private long lastRequestTime = 0L;
    private int listScrollOffset = 0;
    private int listMaxScroll = 0;

    public QuestBoardScreen() {
        super(Component.translatable("screen.yichederrpg.quest_board.title"));
    }

    @Override
    public void tick() {
        super.tick();

        int currentVersion = QuestClientData.getDataVersion();
        if (this.lastDataVersion != currentVersion) {
            this.lastDataVersion = currentVersion;
            rebuildWidgets();
        }

        long nextRefresh = QuestClientData.getLastRefreshTime() + QuestConfig.Time.REFRESH_INTERVAL_MILLIS;
        long now = System.currentTimeMillis();
        if (now >= nextRefresh && now - lastRequestTime > 2_000L) {
            lastRequestTime = now;
            RpgNetworkBridge.sendToServer(new RequestQuestRefreshPacket());
        }
    }

    @Override
    protected void init() {
        buildLayout();
        rebuildQuestButtons();
        this.lastDataVersion = QuestClientData.getDataVersion();
        updateActionButton();
    }

    @Override
    protected void rebuildWidgets() {
        String selectedId = selectedQuest != null ? selectedQuest.id() : null;
        this.clearWidgets();
        buildLayout();
        restoreSelection(selectedId);
        rebuildQuestButtons();
        updateActionButton();
    }

    private void buildLayout() {
        panelWidth = Math.max(360, Math.min(760, this.width - 24));
        panelHeight = Math.max(230, Math.min(420, this.height - 24));
        panelX = (this.width - panelWidth) / 2;
        panelY = (this.height - panelHeight) / 2;

        actionButton = this.addRenderableWidget(Button.builder(Component.translatable("screen.yichederrpg.quest_board.accept"), b -> performAction())
                .bounds(panelX + panelWidth - 130, panelY + panelHeight - 34, 100, 20).build());
        abandonButton = this.addRenderableWidget(Button.builder(Component.translatable("screen.yichederrpg.quest_board.abandon"), b -> performAbandon())
                .bounds(panelX + panelWidth - 240, panelY + panelHeight - 34, 100, 20).build());

        this.addRenderableWidget(Button.builder(Component.translatable("gui.yichederrpg.close"), b -> this.onClose())
                .bounds(panelX + 30, panelY + panelHeight - 34, 80, 20).build());
    }

    private void restoreSelection(String selectedId) {
        List<Quest> available = boardAvailableQuests();
        List<Quest> active = boardActiveQuests();
        selectedQuest = null;
        if (selectedId != null) {
            selectedQuest = active.stream().filter(q -> q.id().equals(selectedId)).findFirst()
                    .orElse(available.stream().filter(q -> q.id().equals(selectedId)).findFirst().orElse(null));
        }
        if (selectedQuest == null) {
            if (!active.isEmpty()) {
                selectedQuest = active.get(0);
            } else if (!available.isEmpty()) {
                selectedQuest = available.get(0);
            }
        }
    }

    private void rebuildQuestButtons() {
        restoreSelection(selectedQuest != null ? selectedQuest.id() : null);

        int listX = panelX + 18;
        updateListScrollBounds();
        int visibleTop = activeHeaderY();
        int visibleBottom = questListBottomY();
        int itemY = firstActiveRowY() - listScrollOffset;
        int activeRows = 0;
        for (Quest quest : boardActiveQuests()) {
            if (activeRows >= QuestConfig.MAX_ACTIVE_QUESTS) {
                break;
            }
            if (itemY + 12 >= visibleTop && itemY <= visibleBottom) {
                addQuestButton(quest, listX, itemY);
            }
            itemY += QUEST_ROW_HEIGHT;
            activeRows++;
        }

        itemY = firstAvailableRowY() - listScrollOffset;
        for (Quest quest : boardAvailableQuests()) {
            if (itemY + 12 >= visibleTop && itemY <= visibleBottom) {
                addQuestButton(quest, listX, itemY);
            }
            itemY += QUEST_ROW_HEIGHT;
        }
    }

    private void addQuestButton(Quest quest, int x, int y) {
        this.addRenderableWidget(new InvisibleButton(x - 4, y - 3, LIST_WIDTH, 15, b -> {
            selectedQuest = quest;
            updateActionButton();
        }));
    }

    private void updateActionButton() {
        if (actionButton == null) {
            return;
        }
        if (selectedQuest == null) {
            actionButton.setVisible(false);
            if (abandonButton != null) {
                abandonButton.setVisible(false);
            }
            return;
        }
        actionButton.setVisible(true);

        Quest activeQuest = getActiveQuest(selectedQuest.id());
        if (abandonButton != null) {
            abandonButton.setVisible(activeQuest != null);
            abandonButton.active = activeQuest != null;
        }
        if (activeQuest != null) {
            boolean manualSubmitQuest = "yichederrpg:collect_item".equals(activeQuest.typeId())
                    || "yichederrpg:composite_collect".equals(activeQuest.typeId())
                    || "yichederrpg:universal".equals(activeQuest.typeId());
            actionButton.setMessage(Component.translatable(manualSubmitQuest || activeQuest.completed() ? "screen.yichederrpg.quest_board.complete" : "screen.yichederrpg.quest_board.incomplete"));
            actionButton.active = manualSubmitQuest || activeQuest.completed();
        } else {
            int activeCount = boardActiveQuests().size();
            boolean full = activeCount >= QuestConfig.MAX_ACTIVE_QUESTS;
            actionButton.setMessage(Component.translatable(full ? "screen.yichederrpg.quest_board.full" : "screen.yichederrpg.quest_board.accept"));
            actionButton.active = !full;
        }
    }

    private void performAbandon() {
        if (selectedQuest == null) {
            return;
        }
        Quest activeQuest = getActiveQuest(selectedQuest.id());
        if (activeQuest != null) {
            RpgNetworkBridge.sendToServer(new AbandonQuestPacket(activeQuest.id()));
        }
    }

    private void performAction() {
        if (selectedQuest == null) {
            return;
        }

        Quest activeQuest = getActiveQuest(selectedQuest.id());
        if (activeQuest != null) {
            RpgNetworkBridge.sendToServer(new CompleteQuestPacket(activeQuest.id()));
        } else if (boardActiveQuests().size() < QuestConfig.MAX_ACTIVE_QUESTS) {
            RpgNetworkBridge.sendToServer(new AcceptQuestPacket(selectedQuest.id()));
            this.onClose();
        }
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTicks) {
        this.renderTransparentBackground(graphics);
        drawPanel(graphics, panelX, panelY, panelWidth, panelHeight);

        graphics.drawCenteredString(this.font, Component.translatable("screen.yichederrpg.quest_board.title"), panelX + panelWidth / 2, panelY + 12, TEXT_DARK);
        renderRefreshTimer(graphics);
        renderQuestList(graphics);
        renderQuestDetails(graphics);
        renderWidgets(graphics, mouseX, mouseY, partialTicks);
    }

    private void renderRefreshTimer(GuiGraphics graphics) {
        long nextRefresh = QuestClientData.getLastRefreshTime() + QuestConfig.Time.REFRESH_INTERVAL_MILLIS;
        long timeLeft = Math.max(0, nextRefresh - System.currentTimeMillis());
        long totalSeconds = timeLeft / 1000;
        long hours = totalSeconds / 3600;
        long minutes = (totalSeconds / 60) % 60;
        long seconds = totalSeconds % 60;
        graphics.drawString(this.font, String.format("刷新: %02d:%02d:%02d", hours, minutes, seconds),
                panelX + panelWidth - 118, panelY + 13, TEXT_MUTED, false);
    }

    private void renderQuestList(GuiGraphics graphics) {
        int listX = panelX + 18;
        updateListScrollBounds();
        int visibleTop = activeHeaderY();
        int visibleBottom = questListBottomY();
        int itemY = firstActiveRowY() - listScrollOffset;
        List<Quest> active = boardActiveQuests();
        graphics.enableScissor(panelX + 10, visibleTop - 4, panelX + 222, visibleBottom + 2);

        graphics.drawString(this.font, Component.translatable("screen.yichederrpg.quest_board.active_count", Math.min(active.size(), QuestConfig.MAX_ACTIVE_QUESTS), QuestConfig.MAX_ACTIVE_QUESTS),
                listX, activeHeaderY(), TEXT_GOLD, false);
        if (active.isEmpty()) {
            graphics.drawString(this.font, Component.translatable("screen.yichederrpg.quest_board.no_active"), listX + 8, itemY, TEXT_MUTED, false);
        } else {
            int shown = 0;
            for (Quest quest : active) {
                if (shown >= QuestConfig.MAX_ACTIVE_QUESTS) {
                    break;
                }
                drawQuestListItem(graphics, quest, listX, itemY, true);
                itemY += QUEST_ROW_HEIGHT;
                shown++;
            }
        }

        itemY = availableHeaderY() - listScrollOffset;
        graphics.drawString(this.font, Component.translatable("screen.yichederrpg.quest_board.available"), listX, itemY, TEXT_GOLD, false);
        itemY = firstAvailableRowY() - listScrollOffset;
        List<Quest> available = boardAvailableQuests();
        if (available.isEmpty()) {
            graphics.drawString(this.font, Component.translatable("screen.yichederrpg.quest_board.no_available"), listX + 8, itemY, TEXT_MUTED, false);
            graphics.disableScissor();
            drawListScrollbar(graphics, panelX + 216, visibleTop, visibleBottom - visibleTop);
            return;
        }
        for (Quest quest : available) {
            if (itemY + 12 >= visibleTop && itemY <= visibleBottom) {
                drawQuestListItem(graphics, quest, listX, itemY, false);
            }
            itemY += QUEST_ROW_HEIGHT;
        }
        graphics.disableScissor();
        drawListScrollbar(graphics, panelX + 216, visibleTop, visibleBottom - visibleTop);
    }

    private int activeHeaderY() {
        return panelY + 42;
    }

    private int firstActiveRowY() {
        return panelY + 62;
    }

    private int availableHeaderY() {
        return firstActiveRowY() + QuestConfig.MAX_ACTIVE_QUESTS * QUEST_ROW_HEIGHT + 22;
    }

    private int firstAvailableRowY() {
        return availableHeaderY() + 20;
    }

    private int questListBottomY() {
        return panelY + panelHeight - 60;
    }

    private void updateListScrollBounds() {
        int contentBottom = firstAvailableRowY() + boardAvailableQuests().size() * QUEST_ROW_HEIGHT;
        int contentHeight = contentBottom - activeHeaderY();
        int viewHeight = Math.max(1, questListBottomY() - activeHeaderY());
        listMaxScroll = Math.max(0, contentHeight - viewHeight);
        listScrollOffset = Math.max(0, Math.min(listScrollOffset, listMaxScroll));
    }

    private void drawListScrollbar(GuiGraphics graphics, int x, int y, int height) {
        if (listMaxScroll <= 0) {
            return;
        }
        graphics.fill(x, y, x + 4, y + height, 0x33000000);
        int thumbHeight = Math.max(18, height * height / (height + listMaxScroll));
        int thumbTravel = Math.max(1, height - thumbHeight);
        int thumbY = y + listScrollOffset * thumbTravel / listMaxScroll;
        graphics.fill(x, thumbY, x + 4, thumbY + thumbHeight, 0xAA5A3B1E);
    }

    private void drawQuestListItem(GuiGraphics graphics, Quest quest, int x, int y, boolean active) {
        boolean selected = selectedQuest != null && selectedQuest.id().equals(quest.id());
        if (selected) {
            graphics.fill(x - 4, y - 3, x + LIST_WIDTH, y + 12, 0x4421688A);
        }
        int color = active ? TEXT_GREEN : TEXT_DARK;
        graphics.drawString(this.font, (selected ? "> " : "- ") + truncate(quest.displayName().getString(), 18), x, y, color, false);
    }

    private void renderQuestDetails(GuiGraphics graphics) {
        int detailX = panelX + 230;
        int detailY = panelY + 44;
        int detailW = panelWidth - 255;

        graphics.fill(detailX - 10, detailY - 8, panelX + panelWidth - 20, panelY + panelHeight - 46, 0x22000000);

        if (selectedQuest == null) {
            graphics.drawString(this.font, Component.translatable("screen.yichederrpg.quest_board.select_quest"), detailX, detailY, TEXT_RED, false);
            return;
        }

        Quest quest = getActiveQuest(selectedQuest.id());
        if (quest == null) {
            quest = selectedQuest;
        }

        graphics.drawString(this.font, quest.displayName().getString(), detailX, detailY, TEXT_DARK, false);
        detailY += 16;
        graphics.drawString(this.font, questModeText(quest), detailX, detailY, TEXT_MUTED, false);
        detailY += 16;

        graphics.drawString(this.font, Component.translatable("screen.yichederrpg.quest_board.objective"), detailX, detailY, TEXT_GOLD, false);
        detailY += 13;
        detailY = renderRequirements(graphics, quest, detailX, detailY, detailW);

        detailY += 6;
        graphics.drawString(this.font, Component.translatable("screen.yichederrpg.quest_board.content"), detailX, detailY, TEXT_GOLD, false);
        detailY += 13;
        for (FormattedCharSequence line : this.font.split(quest.description(), detailW)) {
            graphics.drawString(this.font, line, detailX, detailY, TEXT_DARK, false);
            detailY += 10;
            if (detailY > panelY + panelHeight - 96) {
                break;
            }
        }

        detailY += 8;
        graphics.drawString(this.font, Component.translatable("screen.yichederrpg.quest_board.rewards"), detailX, detailY, TEXT_GOLD, false);
        detailY += 13;
        for (QuestReward reward : quest.rewards()) {
            graphics.drawString(this.font, "- " + rewardText(reward), detailX + 5, detailY, TEXT_DARK, false);
            detailY += 11;
            if (detailY > panelY + panelHeight - 52) {
                break;
            }
        }
    }

    private int renderRequirements(GuiGraphics graphics, Quest quest, int x, int y, int width) {
        String typeId = quest.typeId();
        if ("yichederrpg:universal".equals(typeId)) {
            return renderUniversalRequirements(graphics, quest, x, y);
        }
        if ("yichederrpg:composite_collect".equals(typeId)) {
            return renderCompositeRequirements(graphics, quest, x, y);
        }
        if ("yichederrpg:collect_item".equals(typeId)) {
            int held = countItemsInInventory(Minecraft.getInstance().player, quest.params().get("item"));
            drawProgressLine(graphics, "收集物品", held, quest.targetAmount(), x, y);
            return y + 12;
        }

        drawProgressLine(graphics, readableQuestType(typeId), quest.currentProgress(), quest.targetAmount(), x, y);
        return y + 12;
    }

    private int renderCompositeRequirements(GuiGraphics graphics, Quest quest, int x, int y) {
        try {
            int count = Integer.parseInt(quest.params().getOrDefault("item_count", "0"));
            for (int i = 0; i < count; i++) {
                String itemId = quest.params().get("item_" + i);
                int target = Integer.parseInt(quest.params().getOrDefault("amount_" + i, "0"));
                int held = countItemsInInventory(Minecraft.getInstance().player, itemId);
                drawProgressLine(graphics, itemName(itemId), held, target, x, y);
                y += 12;
            }
        } catch (Exception ignored) {
            graphics.drawString(this.font, Component.translatable("screen.yichederrpg.quest_board.load_failed"), x, y, TEXT_RED, false);
            y += 12;
        }
        return y;
    }

    private int renderUniversalRequirements(GuiGraphics graphics, Quest quest, int x, int y) {
        try {
            int count = Integer.parseInt(quest.params().getOrDefault("obj_count", "0"));
            for (int i = 0; i < count; i++) {
                String type = quest.params().get("obj_" + i + "_type");
                String targetId = quest.params().get("obj_" + i + "_target");
                int amount = Integer.parseInt(quest.params().getOrDefault("obj_" + i + "_amount", "0"));
                int progress = Integer.parseInt(quest.params().getOrDefault("obj_" + i + "_progress", "0"));
                String label;
                if ("kill".equals(type)) {
                    label = "擊殺 " + entityName(targetId);
                } else {
                    label = "收集 " + itemName(targetId);
                    progress = countItemsInInventory(Minecraft.getInstance().player, targetId);
                }
                drawProgressLine(graphics, label, progress, amount, x, y);
                y += 12;
            }
        } catch (Exception ignored) {
            graphics.drawString(this.font, Component.translatable("screen.yichederrpg.quest_board.load_failed"), x, y, TEXT_RED, false);
            y += 12;
        }
        return y;
    }

    private void drawProgressLine(GuiGraphics graphics, String label, int current, int target, int x, int y) {
        int color = current >= target ? TEXT_GREEN : TEXT_RED;
        graphics.drawString(this.font, label + ": ", x, y, TEXT_DARK, false);
        graphics.drawString(this.font, current + " / " + target, x + 96, y, color, false);
    }

    private Quest getActiveQuest(String id) {
        return boardActiveQuests().stream()
                .filter(q -> q.id().equals(id))
                .findFirst()
                .orElse(null);
    }

    private static List<Quest> boardActiveQuests() {
        return QuestClientData.getActiveQuests().stream()
                .filter(QuestBoardScreen::isQuestBoardQuest)
                .toList();
    }

    private static List<Quest> boardAvailableQuests() {
        return QuestClientData.getAvailableQuests().stream()
                .filter(QuestBoardScreen::isQuestBoardQuest)
                .toList();
    }

    private static boolean isQuestBoardQuest(Quest quest) {
        return !TutorialQuestManager.isTutorialQuest(quest)
                && !SpiritVeinMainQuestManager.isMainQuest(quest);
    }

    private String questModeText(Quest quest) {
        String mode = quest.mode() == QuestMode.PARTY ? "組隊" : "單人";
        String dungeon = quest.isDungeon() ? " / 副本" : "";
        return mode + dungeon + " / 難度: " + readableDifficulty(quest.difficulty().getSerializedName());
    }

    private String readableDifficulty(String id) {
        return switch (id) {
            case "easy" -> "簡單";
            case "hard" -> "困難";
            default -> "普通";
        };
    }

    private String readableQuestType(String typeId) {
        if (typeId == null) {
            return "任務目標";
        }
        return switch (typeId) {
            case "yichederrpg:kill_mob", "yichederrpg:kill_specific_mob" -> "擊殺目標";
            case "yichederrpg:dungeon_complete" -> "完成副本";
            case "yichederrpg:explore_location" -> "探索地點";
            default -> "任務目標";
        };
    }

    private String rewardText(QuestReward reward) {
        return switch (reward.type()) {
            case EXPERIENCE -> previewExperienceReward(reward.amount()) + " 經驗";
            case SKILL_POINT -> reward.amount() + " 技能點";
            case ATTRIBUTE_POINT -> reward.amount() + " 屬性點";
            case ITEM -> reward.amount() + " x " + reward.itemStack().getHoverName().getString();
        };
    }

    private int previewExperienceReward(int amount) {
        return amount;
    }

    private ExperienceBalance.QuestRewardKind previewRewardKindFor(Quest quest) {
        if ("boss".equals(quest.params().get("quest_kind")) || quest.id().startsWith("boss_")) {
            return ExperienceBalance.QuestRewardKind.BOSS;
        }
        if ("yichederrpg:universal".equals(quest.typeId())) {
            int objectiveCount = parseInt(quest.params().get("obj_count"), 1);
            return objectiveCount > 1
                    ? ExperienceBalance.QuestRewardKind.LONG_COMMISSION
                    : ExperienceBalance.QuestRewardKind.STANDARD;
        }
        return ExperienceBalance.QuestRewardKind.STANDARD;
    }

    private int parseInt(String value, int fallback) {
        if (value == null) {
            return fallback;
        }
        try {
            return Integer.parseInt(value);
        } catch (NumberFormatException ignored) {
            return fallback;
        }
    }

    private String itemName(String itemId) {
        if (itemId == null) {
            return "未知物品";
        }
        Identifier rl = Identifier.parse(itemId);
        Item item = RpgRegistryBridge.itemOrAir(rl);
        if (item == Items.AIR) {
            return itemId;
        }
        return item.getName(item.getDefaultInstance()).getString();
    }

    private String entityName(String entityId) {
        if (entityId == null) {
            return "未知目標";
        }
        return RpgRegistryBridge.entityType(Identifier.parse(entityId))
                .map(type -> type.getDescription().getString())
                .orElse(entityId);
    }

    private int countItemsInInventory(net.minecraft.world.entity.player.Player player, String itemId) {
        if (itemId == null || player == null) {
            return 0;
        }
        Identifier rl = Identifier.parse(itemId);
        Item targetItem = RpgRegistryBridge.itemOrAir(rl);
        if (targetItem == Items.AIR) {
            return 0;
        }

        int total = 0;
        for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
            net.minecraft.world.item.ItemStack stack = player.getInventory().getItem(i);
            if (stack.is(targetItem)) {
                total += stack.getCount();
            }
        }
        return total;
    }

    private String truncate(String value, int maxChars) {
        if (value.length() <= maxChars) {
            return value;
        }
        return value.substring(0, Math.max(0, maxChars - 1)) + "...";
    }

    protected void renderWidgets(GuiGraphics graphics, int mouseX, int mouseY, float partialTicks) {
        super.renderWidgets(graphics, mouseX, mouseY, partialTicks);
    }

    private void drawPanel(GuiGraphics graphics, int x, int y, int w, int h) {
        graphics.fill(x, y, x + w, y + h, PANEL);
        graphics.fill(x + 2, y + 2, x + w - 2, y + h - 2, PANEL_INNER);
        graphics.fill(x + 2, y + 2, x + w - 2, y + 4, 0x80FFFFFF);
        graphics.fill(x + 2, y + h - 4, x + w - 2, y + h - 2, 0x55000000);
        graphics.fill(x, y, x + w, y + 1, PANEL_LINE);
        graphics.fill(x, y + h - 1, x + w, y + h, PANEL_LINE);
        graphics.fill(x, y, x + 1, y + h, PANEL_LINE);
        graphics.fill(x + w - 1, y, x + w, y + h, PANEL_LINE);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        if (listMaxScroll > 0 && mouseX >= panelX && mouseX <= panelX + 230 && mouseY >= activeHeaderY() && mouseY <= questListBottomY()) {
            listScrollOffset = Math.max(0, Math.min(listMaxScroll, listScrollOffset - (int) Math.round(scrollY * 18.0)));
            rebuildWidgets();
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    private static class InvisibleButton extends Button {
        InvisibleButton(int x, int y, int width, int height, OnPress onPress) {
            super(x, y, width, height, Component.empty(), onPress, DEFAULT_NARRATION);
        }

        @Override
        protected void extractContents(GuiGraphicsExtractor graphics) {
        }
    }
}
