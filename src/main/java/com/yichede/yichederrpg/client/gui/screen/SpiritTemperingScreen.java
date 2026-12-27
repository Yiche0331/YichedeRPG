package com.yichede.yichederrpg.client.gui.screen;

import com.yichede.yichederrpg.menu.SpiritTemperingMenu;
import com.yichede.yichederrpg.menu.SpiritWorkshopAccess;
import com.yichede.yichederrpg.network.packet.StartSpiritTemperingPacket;
import com.yichede.yichederrpg.platform.RpgNetworkBridge;
import net.minecraft.client.Minecraft;
import com.yichede.yichederrpg.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import com.yichede.yichederrpg.client.gui.RpgContainerScreenBridge;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

public class SpiritTemperingScreen extends RpgContainerScreenBridge<SpiritTemperingMenu> {
    private static final Component TITLE = Component.translatable("screen.yichederrpg.spirit_tempering.title");
    private static final Component START = Component.translatable("screen.yichederrpg.spirit_tempering.start");
    private static final int BG = 0xFFE2D0A8;
    private static final int PANEL = 0xFFC5B48F;
    private static final int PANEL_SOFT = 0xFFD8C69A;
    private static final int BORDER_DARK = 0xFF2A1A0C;
    private static final int BORDER_LIGHT = 0xFFF2E6C8;
    private static final int SLOT_BG = 0xFFD7C49D;
    private static final int SLOT_INNER = 0xFFB8AA8D;
    private static final int TEXT_DARK = 0xFF302414;
    private static final int TEXT_MUTED = 0xFF6B5A3D;
    private static final int TEXT_GOLD = 0xFFA06412;
    private static final int TEXT_GREEN = 0xFF267C36;
    private static final int TEXT_RED = 0xFF9A2F25;

    private Button temperButton;

    public SpiritTemperingScreen(SpiritTemperingMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, TITLE, 244, 218);
    }

    @Override
    protected void init() {
        super.init();
        addRenderableWidget(Button.builder(Component.translatable("screen.yichederrpg.workshop.forging"), b -> {
            if (minecraft != null && minecraft.gameMode != null)
                minecraft.gameMode.handleInventoryButtonClick(menu.containerId, SpiritWorkshopAccess.FORGING);
        }).bounds(leftPos + 18, topPos + 194, 100, 18)
                .tooltip(Tooltip.create(Component.translatable("screen.yichederrpg.workshop.return_items"))).build());
        Button temperingTab = Button.builder(Component.translatable("screen.yichederrpg.workshop.tempering"), b -> {})
                .bounds(leftPos + 126, topPos + 194, 100, 18).build();
        temperingTab.active = false;
        addRenderableWidget(temperingTab);
        this.temperButton = Button.builder(START, button -> startTempering())
                .bounds(this.leftPos + 48, this.topPos + 86, 46, 15)
                .build();
        addRenderableWidget(this.temperButton);
        this.temperButton.active = this.menu.canTemper();
    }

    @Override
    public void containerTick() {
        super.containerTick();
        this.temperButton.active = this.menu.canTemper();
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTicks) {
        super.render(graphics, mouseX, mouseY, partialTicks);
        this.renderTooltip(graphics, mouseX, mouseY);
    }

    @Override
    protected void renderBg(GuiGraphics graphics, float partialTicks, int mouseX, int mouseY) {
        int x = this.leftPos;
        int y = this.topPos;
        graphics.fill(x, y, x + this.imageWidth, y + this.imageHeight, BG);
        graphics.fill(x, y, x + this.imageWidth, y + 1, BORDER_LIGHT);
        graphics.fill(x, y, x + 1, y + this.imageHeight, BORDER_LIGHT);
        graphics.fill(x, y + this.imageHeight - 1, x + this.imageWidth, y + this.imageHeight, BORDER_DARK);
        graphics.fill(x + this.imageWidth - 1, y, x + this.imageWidth, y + this.imageHeight, BORDER_DARK);

        drawPanel(graphics, x + 14, y + 24, 96, 58);
        drawPanel(graphics, x + 122, y + 24, 108, 78);
        drawSlot(graphics, x + 33, y + 47);
        drawSlot(graphics, x + 77, y + 47);
        drawInventorySlots(graphics, x + 39, y + 111);
    }

    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        drawCentered(graphics, TITLE, this.imageWidth / 2, 7, TEXT_DARK);
        graphics.drawString(this.font, Component.translatable("screen.yichederrpg.spirit_tempering.weapon"),
                28, 32, TEXT_GOLD, false);
        graphics.drawString(this.font, Component.translatable("screen.yichederrpg.spirit_tempering.material"),
                72, 32, TEXT_GOLD, false);
        graphics.drawString(this.font, Component.translatable("screen.yichederrpg.spirit_tempering.preview"),
                128, 31, TEXT_GOLD, false);

        graphics.drawString(this.font, truncate(this.menu.costText(), 88), 20, 72, TEXT_MUTED, false);

        int lineY = 43;
        for (Component line : this.menu.previewLines()) {
            graphics.drawString(this.font, truncate(line, 96), 128, lineY, lineY == 43 ? TEXT_DARK : TEXT_MUTED, false);
            lineY += 10;
            if (lineY > 91) {
                break;
            }
        }

        Component status = this.menu.statusText();
        graphics.drawString(this.font, truncate(status, 96), 128, 91, this.menu.canTemper() ? TEXT_GREEN : TEXT_RED, false);
        graphics.drawString(this.font, this.playerInventoryTitle, 40, 101, TEXT_DARK, false);
    }

    private Component truncate(Component component, int width) {
        String text = component.getString();
        if (this.font.width(text) <= width) {
            return component;
        }
        return Component.literal(this.font.plainSubstrByWidth(text, width - this.font.width("...")) + "...");
    }

    private void drawPanel(GuiGraphics graphics, int x, int y, int width, int height) {
        graphics.fill(x, y, x + width, y + height, PANEL);
        graphics.fill(x + 1, y + 1, x + width - 1, y + 13, PANEL_SOFT);
        graphics.fill(x, y, x + width, y + 1, BORDER_LIGHT);
        graphics.fill(x, y, x + 1, y + height, BORDER_LIGHT);
        graphics.fill(x, y + height - 1, x + width, y + height, 0x886B5A3D);
        graphics.fill(x + width - 1, y, x + width, y + height, 0x886B5A3D);
    }

    private void drawSlot(GuiGraphics graphics, int x, int y) {
        graphics.fill(x, y, x + 18, y + 18, 0xFF4A4030);
        graphics.fill(x + 1, y + 1, x + 17, y + 17, SLOT_BG);
        graphics.fill(x + 2, y + 2, x + 16, y + 16, SLOT_INNER);
    }

    private void drawInventorySlots(GuiGraphics graphics, int x, int y) {
        for (int row = 0; row < 4; row++) {
            for (int column = 0; column < 9; column++) {
                int slotX = x + column * 18;
                int slotY = y + row * 18 + (row == 3 ? 4 : 0);
                drawSlot(graphics, slotX, slotY);
            }
        }
    }

    private void drawCentered(GuiGraphics graphics, Component text, int centerX, int y, int color) {
        graphics.drawString(this.font, text, centerX - this.font.width(text) / 2, y, color, false);
    }

    private void startTempering() {
        if (Minecraft.getInstance().player == null || Minecraft.getInstance().getConnection() == null) {
            return;
        }
        RpgNetworkBridge.sendToServer(new StartSpiritTemperingPacket(menu.containerId));
    }
}
