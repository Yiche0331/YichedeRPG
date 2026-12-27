package com.yichede.yichederrpg.client.gui.screen;

import com.yichede.yichederrpg.menu.DismantleMasterMenu;
import com.yichede.yichederrpg.network.packet.StartDismantlePacket;
import com.yichede.yichederrpg.platform.RpgNetworkBridge;
import net.minecraft.client.Minecraft;
import com.yichede.yichederrpg.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import com.yichede.yichederrpg.client.gui.RpgContainerScreenBridge;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

public class DismantleMasterScreen extends RpgContainerScreenBridge<DismantleMasterMenu> {

    private static final Component TITLE = Component.translatable("screen.yichederrpg.dismantle.title");
    private static final Component DISMANTLE_LABEL = Component.translatable("screen.yichederrpg.dismantle.start");
    private static final int BG = 0xFFE2D0A8;
    private static final int PANEL = 0xFFC5B48F;
    private static final int BORDER_DARK = 0xFF2A1A0C;
    private static final int BORDER_LIGHT = 0xFFF2E6C8;
    private static final int TEXT_DARK = 0xFF302414;
    private static final int TEXT_MUTED = 0xFF6B5A3D;
    private static final int TEXT_GOLD = 0xFFA06412;

    private Button dismantleButton;

    public DismantleMasterScreen(DismantleMasterMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, TITLE, 244, 192);
    }

    @Override
    protected void init() {
        super.init();
        this.dismantleButton = Button.builder(DISMANTLE_LABEL, button -> startDismantle())
                .bounds(this.leftPos + 52, this.topPos + 86, 48, 13)
                .build();
        addRenderableWidget(this.dismantleButton);
    }

    @Override
    public void containerTick() {
        super.containerTick();
        this.dismantleButton.active = this.menu.hasAnyValidDismantleTarget();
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

        drawDismantleSlots(graphics, x + 21, y + 30);
        graphics.fill(x + 124, y + 23, x + 230, y + 104, PANEL);
        graphics.fill(x + 124, y + 23, x + 230, y + 24, BORDER_LIGHT);
        graphics.fill(x + 124, y + 23, x + 125, y + 104, BORDER_LIGHT);
        graphics.fill(x + 124, y + 103, x + 230, y + 104, 0x886B5A3D);
        graphics.fill(x + 229, y + 23, x + 230, y + 104, 0x886B5A3D);

        drawInventorySlots(graphics, x + 40, y + 111);
    }

    private void drawSlot(GuiGraphics graphics, int x, int y) {
        graphics.fill(x, y, x + 18, y + 18, 0xFF4A4030);
        graphics.fill(x + 1, y + 1, x + 17, y + 17, 0xFFD7C49D);
        graphics.fill(x + 2, y + 2, x + 16, y + 16, 0xFFB8AA8D);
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

    private void drawDismantleSlots(GuiGraphics graphics, int x, int y) {
        for (int row = 0; row < DismantleMasterMenu.GRID_ROWS; row++) {
            for (int column = 0; column < DismantleMasterMenu.GRID_COLUMNS; column++) {
                drawSlot(graphics, x + column * 18, y + row * 18);
            }
        }
    }

    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        graphics.drawCenteredString(this.font, TITLE, this.imageWidth / 2, 7, TEXT_DARK);
        graphics.drawString(this.font, Component.translatable("screen.yichederrpg.dismantle.equipment"), 22, 20, TEXT_GOLD, false);

        int lineY = 29;
        for (Component line : DismantleMasterMenu.getBatchPreviewLines(this.menu.getDismantleStacks())) {
            graphics.drawString(this.font, this.font.plainSubstrByWidth(line.getString(), 94), 130, lineY, lineY == 29 ? TEXT_DARK : TEXT_MUTED, false);
            lineY += 10;
            if (lineY > 96) {
                break;
            }
        }
        graphics.drawString(this.font, this.playerInventoryTitle, 41, 101, TEXT_DARK, false);
    }

    private void startDismantle() {
        if (Minecraft.getInstance().player == null || Minecraft.getInstance().getConnection() == null) {
            return;
        }
        RpgNetworkBridge.sendToServer(new StartDismantlePacket());
    }
}
