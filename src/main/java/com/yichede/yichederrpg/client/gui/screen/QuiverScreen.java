package com.yichede.yichederrpg.client.gui.screen;

import com.yichede.yichederrpg.client.gui.GuiGraphics;
import com.yichede.yichederrpg.client.gui.RpgContainerScreenBridge;
import com.yichede.yichederrpg.menu.QuiverMenu;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

public class QuiverScreen extends RpgContainerScreenBridge<QuiverMenu> {
    private static final int BG = 0xFF3B2A1C;
    private static final int PANEL = 0xFF6B4B2D;
    private static final int SLOT_DARK = 0xFF20150E;
    private static final int SLOT_LIGHT = 0xFFB68A57;
    private static final int SLOT_FILL = 0xFF4E3523;
    private static final int TEXT = 0xFFFFE2B8;

    public QuiverScreen(QuiverMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title, 176, 158);
        this.inventoryLabelY = 64;
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTicks) {
        super.render(graphics, mouseX, mouseY, partialTicks);
        this.renderTooltip(graphics, mouseX, mouseY);
    }

    @Override
    protected void renderBg(GuiGraphics graphics, float partialTicks, int mouseX, int mouseY) {
        int x = leftPos;
        int y = topPos;
        graphics.fill(x, y, x + imageWidth, y + imageHeight, BG);
        graphics.fill(x, y, x + imageWidth, y + 1, SLOT_LIGHT);
        graphics.fill(x, y, x + 1, y + imageHeight, SLOT_LIGHT);
        graphics.fill(x + imageWidth - 1, y, x + imageWidth, y + imageHeight, SLOT_DARK);
        graphics.fill(x, y + imageHeight - 1, x + imageWidth, y + imageHeight, SLOT_DARK);

        drawPanel(graphics, x + 5, y + 15, 166, 40);
        drawPanel(graphics, x + 5, y + 73, 166, 76);
        drawSlots(graphics, x + 8, y + 18, 9, QuiverMenu.QUIVER_ROWS);
        drawSlots(graphics, x + 8, y + 76, 9, 3);
        drawSlots(graphics, x + 8, y + 134, 9, 1);
    }

    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        graphics.drawCenteredString(this.font, this.title, this.imageWidth / 2, 5, TEXT);
        graphics.drawString(this.font, this.playerInventoryTitle, 8, this.inventoryLabelY, TEXT, false);
    }

    private void drawPanel(GuiGraphics graphics, int x, int y, int width, int height) {
        graphics.fill(x, y, x + width, y + height, PANEL);
        graphics.fill(x, y, x + width, y + 1, SLOT_LIGHT);
        graphics.fill(x, y, x + 1, y + height, SLOT_LIGHT);
        graphics.fill(x + width - 1, y, x + width, y + height, SLOT_DARK);
        graphics.fill(x, y + height - 1, x + width, y + height, SLOT_DARK);
    }

    private void drawSlots(GuiGraphics graphics, int startX, int startY, int cols, int rows) {
        for (int row = 0; row < rows; row++) {
            for (int col = 0; col < cols; col++) {
                int x = startX + col * 18;
                int y = startY + row * 18;
                graphics.fill(x - 1, y - 1, x + 17, y + 17, SLOT_DARK);
                graphics.fill(x, y, x + 16, y + 16, SLOT_LIGHT);
                graphics.fill(x + 1, y + 1, x + 15, y + 15, SLOT_FILL);
            }
        }
    }
}
