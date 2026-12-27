package com.yichede.yichederrpg.client.gui.screen;

import com.yichede.yichederrpg.network.packet.SelectQuestManagerActionPacket;
import com.yichede.yichederrpg.platform.RpgNetworkBridge;
import com.yichede.yichederrpg.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Renderable;
import com.yichede.yichederrpg.client.gui.RpgScreenBridge;
import net.minecraft.network.chat.Component;

public class QuestManagerOptionsScreen extends RpgScreenBridge {
    private static final int PANEL = 0xEE1E1811;
    private static final int PANEL_INNER = 0xF0E7D3AE;
    private static final int TEXT_DARK = 0xFF21170D;
    private static final int TEXT_GOLD = 0xFF8A5A10;

    private int panelX;
    private int panelY;
    private int panelW;
    private int panelH;

    public QuestManagerOptionsScreen() {
        super(Component.translatable("screen.yichederrpg.quest_manager_options.title"));
    }

    @Override
    protected void init() {
        rebuildWidgets();
    }

    @Override
    protected void rebuildWidgets() {
        this.clearWidgets();
        computeLayout();
        int buttonW = 132;
        int buttonH = 22;
        int buttonX = panelX + panelW / 2 - buttonW / 2;
        int y = panelY + 58;
        this.addRenderableWidget(Button.builder(Component.translatable("screen.yichederrpg.quest_manager_options.daily"),
                        button -> select(SelectQuestManagerActionPacket.ACTION_DAILY))
                .bounds(buttonX, y, buttonW, buttonH)
                .build());
        this.addRenderableWidget(Button.builder(Component.translatable("screen.yichederrpg.quest_manager_options.handbook"),
                        button -> select(SelectQuestManagerActionPacket.ACTION_HANDBOOK))
                .bounds(buttonX, y + 30, buttonW, buttonH)
                .build());
        this.addRenderableWidget(Button.builder(Component.literal("倒影修復"),
                        button -> select(SelectQuestManagerActionPacket.ACTION_HUB_REPAIR))
                .bounds(buttonX, y + 60, buttonW, buttonH)
                .build());
        this.addRenderableWidget(Button.builder(Component.translatable("screen.yichederrpg.quest_manager_options.guard_recruit"),
                        button -> select(SelectQuestManagerActionPacket.ACTION_HUB_GUARD_RECRUIT))
                .bounds(buttonX, y + 90, buttonW, buttonH)
                .build());
        this.addRenderableWidget(Button.builder(Component.translatable("gui.yichederrpg.close"), button -> onClose())
                .bounds(buttonX, y + 128, buttonW, buttonH)
                .build());
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTicks) {
        this.renderTransparentBackground(graphics);
        drawPanel(graphics, panelX, panelY, panelW, panelH);
        graphics.drawCenteredString(this.font, this.title, this.width / 2, panelY + 16, TEXT_DARK);
        graphics.drawCenteredString(this.font,
                Component.translatable("screen.yichederrpg.quest_manager_options.subtitle"),
                this.width / 2, panelY + 34, TEXT_GOLD);
        renderWidgets(graphics, mouseX, mouseY, partialTicks);
    }

    private void computeLayout() {
        panelW = Math.max(260, Math.min(340, this.width - 32));
        panelH = 220;
        panelX = (this.width - panelW) / 2;
        panelY = (this.height - panelH) / 2;
    }

    private void select(String action) {
        RpgNetworkBridge.sendToServer(new SelectQuestManagerActionPacket(action));
        onClose();
    }

    private void drawPanel(GuiGraphics graphics, int x, int y, int w, int h) {
        graphics.fill(x, y, x + w, y + h, PANEL);
        graphics.fill(x + 2, y + 2, x + w - 2, y + h - 2, PANEL_INNER);
        graphics.fill(x + 2, y + 2, x + w - 2, y + 4, 0x80FFFFFF);
        graphics.fill(x + 2, y + h - 4, x + w - 2, y + h - 2, 0x55000000);
    }

    protected void renderWidgets(GuiGraphics graphics, int mouseX, int mouseY, float partialTicks) {
        super.renderWidgets(graphics, mouseX, mouseY, partialTicks);
    }
}
