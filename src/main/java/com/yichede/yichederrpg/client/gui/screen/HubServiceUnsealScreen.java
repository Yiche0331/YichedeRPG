package com.yichede.yichederrpg.client.gui.screen;

import com.yichede.yichederrpg.client.gui.GuiGraphics;
import com.yichede.yichederrpg.client.gui.RpgScreenBridge;
import com.yichede.yichederrpg.network.packet.OpenHubServiceUnsealScreenPacket;
import net.minecraft.client.gui.components.Button;
import net.minecraft.network.chat.Component;

/** Read-only hub service status. The former material-submission UI is retired. */
public class HubServiceUnsealScreen extends RpgScreenBridge {
    private final OpenHubServiceUnsealScreenPacket packet;
    private int panelX, panelY, panelW, panelH;

    public HubServiceUnsealScreen(OpenHubServiceUnsealScreenPacket packet) {
        super(Component.literal("空島服務狀態"));
        this.packet = packet;
    }

    @Override
    protected void init() { rebuildWidgets(); }

    @Override
    protected void rebuildWidgets() {
        clearWidgets();
        panelW = Math.max(160, Math.min(420, this.width - 24));
        panelH = Math.max(120, Math.min(190, this.height - 24));
        panelX = (this.width - panelW) / 2;
        panelY = (this.height - panelH) / 2;
        addRenderableWidget(Button.builder(Component.literal("關閉"), button -> onClose())
                .bounds(panelX + (panelW - 72) / 2, panelY + panelH - 28, 72, 20).build());
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTicks) {
        renderTransparentBackground(graphics);
        graphics.fill(panelX, panelY, panelX + panelW, panelY + panelH, 0xEE101722);
        graphics.fill(panelX, panelY, panelX + panelW, panelY + 1, 0xFF78F2FF);
        graphics.drawString(this.font, this.title, panelX + 14, panelY + 12, 0xFFEAFBFF, false);
        int y = panelY + 40;
        for (var line : this.font.split(Component.literal(packet.status()), panelW - 28)) {
            if (y + 10 > panelY + panelH - 36) break;
            graphics.drawString(this.font, line, panelX + 14, y, 0xFFA8BEC9, false);
            y += 12;
        }
        renderWidgets(graphics, mouseX, mouseY, partialTicks);
    }
}
