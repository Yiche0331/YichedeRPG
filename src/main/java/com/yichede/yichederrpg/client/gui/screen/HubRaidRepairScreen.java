package com.yichede.yichederrpg.client.gui.screen;

import com.yichede.yichederrpg.client.gui.GuiGraphics;
import com.yichede.yichederrpg.client.gui.RpgScreenBridge;
import com.yichede.yichederrpg.network.packet.OpenHubRaidRepairScreenPacket;
import com.yichede.yichederrpg.network.packet.SubmitHubRaidRepairPacket;
import com.yichede.yichederrpg.platform.RpgNetworkBridge;
import net.minecraft.client.gui.components.Button;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;

import java.util.List;

public class HubRaidRepairScreen extends RpgScreenBridge {
    private static final int PANEL = 0xEE121A1D;
    private static final int PANEL_INNER = 0xF0223135;
    private static final int PANEL_LINE = 0xFF79D9E8;
    private static final int TEXT_MAIN = 0xFFE9FFFF;
    private static final int TEXT_MUTED = 0xFF9FB7BB;
    private static final int TEXT_GOLD = 0xFFFFD780;
    private static final int TEXT_GREEN = 0xFF6EE58F;
    private static final int TEXT_RED = 0xFFFF8A8A;

    private final OpenHubRaidRepairScreenPacket packet;
    private int panelX;
    private int panelY;
    private int panelW;
    private int panelH;

    public HubRaidRepairScreen(OpenHubRaidRepairScreenPacket packet) {
        super(Component.literal("倒影修復工程"));
        this.packet = packet;
    }

    @Override
    protected void init() {
        rebuildWidgets();
    }

    @Override
    protected void rebuildWidgets() {
        clearWidgets();
        computeLayout();
        int buttonW = 112;
        int bottomY = panelY + panelH - 30;
        Button submit = Button.builder(Component.literal("提交材料"), button -> submit())
                .bounds(panelX + panelW / 2 - buttonW - 8, bottomY, buttonW, 20)
                .build();
        submit.active = packet.canSubmit();
        addRenderableWidget(submit);
        addRenderableWidget(Button.builder(Component.literal("關閉"), button -> onClose())
                .bounds(panelX + panelW / 2 + 8, bottomY, buttonW, 20)
                .build());
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTicks) {
        renderTransparentBackground(graphics);
        drawPanel(graphics, panelX, panelY, panelW, panelH);
        drawCentered(graphics, this.title, this.width / 2, panelY + 12, TEXT_MAIN);
        drawCentered(graphics, Component.literal(summaryLine()), this.width / 2, panelY + 28,
                packet.active() ? TEXT_GOLD : packet.completed() ? TEXT_GREEN : TEXT_MUTED);
        drawStatus(graphics);
        drawEntries(graphics);
        renderWidgets(graphics, mouseX, mouseY, partialTicks);
    }

    private String summaryLine() {
        if (packet.active()) {
            return "進入戰場玩家 " + packet.participantCount() + " 人，破損 " + packet.damagedBlocks() + " 處";
        }
        if (packet.completed()) {
            return "工程已完成";
        }
        if (packet.expired()) {
            return "工程已關閉";
        }
        return "沒有開放中的工程";
    }

    private void drawStatus(GuiGraphics graphics) {
        List<FormattedCharSequence> lines = this.font.split(Component.literal(packet.status()), panelW - 36);
        int y = panelY + 48;
        for (FormattedCharSequence line : lines.stream().limit(2).toList()) {
            graphics.drawString(this.font, line, panelX + 18, y, TEXT_MUTED, false);
            y += 10;
        }
    }

    private void drawEntries(GuiGraphics graphics) {
        int y = panelY + 76;
        for (OpenHubRaidRepairScreenPacket.Entry entry : packet.entries()) {
            drawEntry(graphics, entry, panelX + 18, y, panelW - 36);
            y += 30;
        }
    }

    private void drawEntry(GuiGraphics graphics, OpenHubRaidRepairScreenPacket.Entry entry, int x, int y, int w) {
        int required = Math.max(0, entry.required());
        int submitted = Math.max(0, Math.min(required, entry.submitted()));
        boolean complete = required > 0 && submitted >= required;
        int labelColor = complete ? TEXT_GREEN : required > 0 ? TEXT_MAIN : TEXT_MUTED;
        graphics.drawString(this.font, Component.literal(entry.label()), x, y, labelColor, false);
        String progress = required <= 0 ? "未開放" : submitted + " / " + required;
        graphics.drawString(this.font, progress, x + w - this.font.width(progress), y, complete ? TEXT_GREEN : TEXT_GOLD, false);

        int barY = y + 12;
        graphics.fill(x, barY, x + w, barY + 7, 0xFF0C1518);
        graphics.fill(x + 1, barY + 1, x + w - 1, barY + 6, 0xFF263A40);
        if (required > 0) {
            int fill = Math.max(0, Math.min(w - 2, (w - 2) * submitted / required));
            graphics.fill(x + 1, barY + 1, x + 1 + fill, barY + 6, complete ? 0xFF5BE58C : 0xFFFFC95A);
        }
        graphics.drawString(this.font, Component.literal(entry.acceptedHint()), x, y + 21, TEXT_MUTED, false);
    }

    private void submit() {
        RpgNetworkBridge.sendToServer(new SubmitHubRaidRepairPacket());
    }

    private void computeLayout() {
        panelW = Math.max(330, Math.min(430, this.width - 32));
        panelH = 254;
        panelX = (this.width - panelW) / 2;
        panelY = (this.height - panelH) / 2;
    }

    private void drawPanel(GuiGraphics graphics, int x, int y, int w, int h) {
        graphics.fill(x, y, x + w, y + h, PANEL);
        graphics.fill(x + 2, y + 2, x + w - 2, y + h - 2, PANEL_INNER);
        graphics.fill(x + 2, y + 2, x + w - 2, y + 4, 0x80FFFFFF);
        graphics.fill(x + 2, y + h - 4, x + w - 2, y + h - 2, 0x88000000);
        graphics.hLine(x + 8, x + w - 9, y + 42, PANEL_LINE);
    }

    private void drawCentered(GuiGraphics graphics, Component text, int centerX, int y, int color) {
        FormattedCharSequence visual = text.getVisualOrderText();
        graphics.drawString(this.font, visual, centerX - this.font.width(visual) / 2, y, color, false);
    }

    protected void renderWidgets(GuiGraphics graphics, int mouseX, int mouseY, float partialTicks) {
        super.renderWidgets(graphics, mouseX, mouseY, partialTicks);
    }
}
