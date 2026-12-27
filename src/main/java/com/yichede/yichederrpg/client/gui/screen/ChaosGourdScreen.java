package com.yichede.yichederrpg.client.gui.screen;

import com.yichede.yichederrpg.menu.ChaosGourdMenu;
import com.yichede.yichederrpg.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import com.yichede.yichederrpg.client.gui.RpgContainerScreenBridge;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

@SuppressWarnings({"null", "MissingNullability"})
public class ChaosGourdScreen extends RpgContainerScreenBridge<ChaosGourdMenu> {
    private static final int BG = 0xFFE5D6B0;
    private static final int PANEL = 0xFFBFAE86;
    private static final int PANEL_SOFT = 0xFFD8C89C;
    private static final int PANEL_DARK = 0xFF6B5A3B;
    private static final int SLOT_BG = 0xFFCDBB8F;
    private static final int TEXT = 0xFF3F3524;
    private static final int TEXT_MUTED = 0xFF6F6045;
    private static final int TEXT_GOLD = 0xFF87550D;
    private static final int TEXT_AQUA = 0xFF19868C;
    private static final int INPUT_X = 17;
    private static final int INPUT_Y = 55;
    private static final int PLAYER_INVENTORY_X = 17;
    private static final int PLAYER_INVENTORY_Y = 136;
    private static final int HOTBAR_Y = 194;

    private Button convertButton;

    public ChaosGourdScreen(ChaosGourdMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title, 196, 218);
        this.inventoryLabelY = 126;
    }

    @Override
    protected void init() {
        super.init();
        convertButton = Button.builder(Component.translatable("screen.yichederrpg.chaos_gourd.convert"),
                        button -> sendConvert())
                .bounds(leftPos + 134, topPos + 24, 44, 16)
                .build();
        addRenderableWidget(convertButton);
    }

    @Override
    protected void containerTick() {
        super.containerTick();
        if (convertButton != null) {
            convertButton.active = menu.canConvert();
        }
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        renderBackground(graphics, mouseX, mouseY, partialTick);
        super.render(graphics, mouseX, mouseY, partialTick);
        renderTooltip(graphics, mouseX, mouseY);
    }

    @Override
    protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        int x = leftPos;
        int y = topPos;
        graphics.fill(x, y, x + imageWidth, y + imageHeight, BG);
        graphics.fill(x, y, x + imageWidth, y + 1, 0xFFF6EBCB);
        graphics.fill(x, y + imageHeight - 1, x + imageWidth, y + imageHeight, PANEL_DARK);
        graphics.fill(x, y, x + 1, y + imageHeight, 0xFFF6EBCB);
        graphics.fill(x + imageWidth - 1, y, x + imageWidth, y + imageHeight, PANEL_DARK);

        drawPanel(graphics, x + 10, y + 20, 176, 28);
        drawPanel(graphics, x + 10, y + 51, 176, 62);
        drawPanel(graphics, x + 10, y + 132, 176, 78);
        drawBar(graphics, x + 18, y + 34, 104, 8, menu.nutrientWidth(102));

        drawSlots(graphics, x + INPUT_X - 1, y + INPUT_Y - 1, 9, 3);
        drawSlots(graphics, x + PLAYER_INVENTORY_X - 1, y + PLAYER_INVENTORY_Y - 1, 9, 3);
        drawSlots(graphics, x + PLAYER_INVENTORY_X - 1, y + HOTBAR_Y - 1, 9, 1);
    }

    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        graphics.drawCenteredString(font, title, imageWidth / 2, 7, TEXT);
        graphics.drawString(font, Component.translatable("screen.yichederrpg.chaos_gourd.nutrients",
                compactNumber(menu.nutrients()), compactNumber(menu.capacity())), 18, 24, TEXT_AQUA, false);
        graphics.drawString(font, Component.translatable("screen.yichederrpg.chaos_gourd.input"),
                17, 43, TEXT_GOLD, false);
        graphics.drawString(font, playerInventoryTitle, PLAYER_INVENTORY_X, inventoryLabelY, TEXT, false);
    }

    private void sendConvert() {
        if (minecraft != null && minecraft.gameMode != null) {
            minecraft.gameMode.handleInventoryButtonClick(menu.containerId, ChaosGourdMenu.BUTTON_CONVERT);
        }
    }

    private void drawPanel(GuiGraphics graphics, int x, int y, int width, int height) {
        graphics.fill(x, y, x + width, y + height, PANEL);
        graphics.fill(x + 1, y + 1, x + width - 1, y + 12, PANEL_SOFT);
        graphics.fill(x, y, x + width, y + 1, 0xFFE8DBB9);
        graphics.fill(x, y + height - 1, x + width, y + height, PANEL_DARK);
        graphics.fill(x, y, x + 1, y + height, 0xFFE8DBB9);
        graphics.fill(x + width - 1, y, x + width, y + height, PANEL_DARK);
    }

    private void drawBar(GuiGraphics graphics, int x, int y, int width, int height, int filled) {
        graphics.fill(x, y, x + width, y + height, 0xFF3E321F);
        graphics.fill(x + 1, y + 1, x + width - 1, y + height - 1, 0xFF1C1A15);
        graphics.fill(x + 1, y + 1, x + 1 + filled, y + height - 1, 0xFF55C8C2);
    }

    private void drawSlots(GuiGraphics graphics, int x, int y, int cols, int rows) {
        for (int row = 0; row < rows; row++) {
            for (int col = 0; col < cols; col++) {
                drawSlot(graphics, x + col * 18, y + row * 18);
            }
        }
    }

    private void drawSlot(GuiGraphics graphics, int x, int y) {
        graphics.fill(x, y, x + 18, y + 18, PANEL_DARK);
        graphics.fill(x + 1, y + 1, x + 17, y + 17, SLOT_BG);
    }

    private static String compactNumber(int value) {
        if (value >= 1_000_000) {
            return compactNumber(value, 1_000_000, "M");
        }
        if (value >= 1_000) {
            return compactNumber(value, 1_000, "K");
        }
        return Integer.toString(value);
    }

    private static String compactNumber(int value, int unit, String suffix) {
        int whole = value / unit;
        int decimal = value * 10 / unit % 10;
        if (decimal == 0 || whole >= 10) {
            return whole + suffix;
        }
        return whole + "." + decimal + suffix;
    }
}
