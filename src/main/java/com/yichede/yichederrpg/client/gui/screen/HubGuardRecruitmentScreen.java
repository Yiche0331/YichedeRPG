package com.yichede.yichederrpg.client.gui.screen;

import com.yichede.yichederrpg.client.gui.GuiGraphics;
import com.yichede.yichederrpg.client.gui.RpgScreenBridge;
import com.yichede.yichederrpg.network.packet.OpenHubGuardRecruitmentScreenPacket;
import com.yichede.yichederrpg.network.packet.SubmitHubGuardRecruitmentPacket;
import com.yichede.yichederrpg.platform.RpgNetworkBridge;
import net.minecraft.client.gui.components.Button;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;

import java.util.List;

public final class HubGuardRecruitmentScreen extends RpgScreenBridge {
    private static final int PANEL = 0xEE151A20;
    private static final int PANEL_INNER = 0xF0222D38;
    private static final int LINE = 0xFF62D8E8;
    private static final int TEXT = 0xFFE9FFFF;
    private static final int MUTED = 0xFFA7BCC5;
    private static final int GOLD = 0xFFFFD36A;
    private static final int GREEN = 0xFF70E99B;
    private static final int RED = 0xFFFF8585;

    private final OpenHubGuardRecruitmentScreenPacket packet;
    private int panelX;
    private int panelY;
    private int panelW;
    private int panelH;

    public HubGuardRecruitmentScreen(OpenHubGuardRecruitmentScreenPacket packet) {
        super(Component.literal("\u516c\u6703\u59d4\u8a17\uff1a\u62db\u52df\u5b88\u885b"));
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
        int buttonY = panelY + panelH - 31;
        int buttonW = 126;
        Button submit = Button.builder(Component.literal("\u78ba\u8a8d\u7e73\u4ea4\u4e26\u62db\u52df"), button -> submit())
                .bounds(panelX + panelW / 2 - buttonW - 8, buttonY, buttonW, 20)
                .build();
        submit.active = packet.active() && packet.canSubmit();
        addRenderableWidget(submit);
        addRenderableWidget(Button.builder(Component.literal("\u53d6\u6d88"), button -> onClose())
                .bounds(panelX + panelW / 2 + 8, buttonY, buttonW, 20)
                .build());
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTicks) {
        renderTransparentBackground(graphics);
        drawPanel(graphics);
        drawCentered(graphics, this.title, this.width / 2, panelY + 13, TEXT);
        if (!packet.active()) {
            drawCentered(graphics, Component.literal("\u76ee\u524d\u5b88\u885b\u968a\u7de8\u5236\u5b8c\u6574\uff0c\u6c92\u6709\u62db\u52df\u59d4\u8a17\u3002"),
                    this.width / 2, panelY + 65, GREEN);
            renderWidgets(graphics, mouseX, mouseY, partialTicks);
            return;
        }

        graphics.drawString(this.font,
                Component.literal("\u4efb\u52d9\u76ee\u6a19\uff1a\u62db\u52df 1 \u540d" + packet.roleName()),
                panelX + 18, panelY + 36, GOLD, false);
        graphics.drawString(this.font,
                Component.literal("\u8a72\u8077\u4f4d\u7a7a\u7f3a " + packet.rolePending() + " \u540d\uff0c\u5168\u968a\u5171 "
                        + packet.totalPending() + " \u540d\u7a7a\u7f3a"),
                panelX + 18, panelY + 50, MUTED, false);

        drawRequirement(graphics, "\u9435\u9320", packet.ironOwned(), packet.ironRequired(), panelY + 75);
        drawRequirement(graphics, "\u9eb5\u5305", packet.breadOwned(), packet.breadRequired(), panelY + 95);
        drawRequirement(graphics, "\u9748\u77f3\u7c89", packet.powderOwned(), packet.powderRequired(), panelY + 115);
        drawRequirement(graphics, packet.weaponLabel(), packet.weaponOwned(), 1, panelY + 135);

        graphics.drawString(this.font,
                Component.literal("\u4efb\u52d9\u734e\u52f5\uff1a" + packet.experienceReward() + " \u7d93\u9a57"),
                panelX + 18, panelY + 160, GREEN, false);
        drawWrapped(graphics, Component.literal("\u5c1a\u5f85\u62db\u52df\uff1a" + packet.pendingSummary()),
                panelX + 18, panelY + 178, panelW - 36, MUTED, 2);
        graphics.drawString(this.font,
                Component.literal(packet.canSubmit()
                        ? "\u6750\u6599\u5df2\u5099\u9f4a\uff0c\u6309\u4e0b\u78ba\u8a8d\u5f8c\u624d\u6703\u6263\u9664\u3002"
                        : "\u6750\u6599\u4e0d\u8db3\uff0c\u4e0d\u6703\u6263\u9664\u4efb\u4f55\u7269\u54c1\u3002"),
                panelX + 18, panelY + 207, packet.canSubmit() ? GREEN : RED, false);
        renderWidgets(graphics, mouseX, mouseY, partialTicks);
    }

    private void drawRequirement(GuiGraphics graphics, String label, int owned, int required, int y) {
        boolean enough = owned >= required;
        graphics.drawString(this.font, Component.literal(label), panelX + 28, y, TEXT, false);
        String progress = owned + " / " + required;
        graphics.drawString(this.font, progress, panelX + panelW - 28 - this.font.width(progress), y,
                enough ? GREEN : RED, false);
    }

    private void submit() {
        if (packet.active() && packet.canSubmit()) {
            RpgNetworkBridge.sendToServer(new SubmitHubGuardRecruitmentPacket(packet.roleId()));
        }
    }

    private void computeLayout() {
        panelW = Math.max(350, Math.min(430, this.width - 32));
        panelH = 268;
        panelX = (this.width - panelW) / 2;
        panelY = (this.height - panelH) / 2;
    }

    private void drawPanel(GuiGraphics graphics) {
        graphics.fill(panelX, panelY, panelX + panelW, panelY + panelH, PANEL);
        graphics.fill(panelX + 2, panelY + 2, panelX + panelW - 2, panelY + panelH - 2, PANEL_INNER);
        graphics.hLine(panelX + 10, panelX + panelW - 11, panelY + 29, LINE);
        graphics.hLine(panelX + 18, panelX + panelW - 19, panelY + 68, 0xFF3A5963);
    }

    private void drawCentered(GuiGraphics graphics, Component text, int centerX, int y, int color) {
        FormattedCharSequence visual = text.getVisualOrderText();
        graphics.drawString(this.font, visual, centerX - this.font.width(visual) / 2, y, color, false);
    }

    private void drawWrapped(GuiGraphics graphics, Component text, int x, int y, int width, int color, int maxLines) {
        List<FormattedCharSequence> lines = this.font.split(text, width);
        for (int i = 0; i < Math.min(maxLines, lines.size()); i++) {
            graphics.drawString(this.font, lines.get(i), x, y + i * 10, color, false);
        }
    }

    protected void renderWidgets(GuiGraphics graphics, int mouseX, int mouseY, float partialTicks) {
        super.renderWidgets(graphics, mouseX, mouseY, partialTicks);
    }
}
