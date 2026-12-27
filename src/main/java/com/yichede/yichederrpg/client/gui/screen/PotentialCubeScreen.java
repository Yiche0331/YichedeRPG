package com.yichede.yichederrpg.client.gui.screen;

import com.yichede.yichederrpg.menu.PotentialCubeMenu;
import com.yichede.yichederrpg.network.packet.RollPotentialPacket;
import com.yichede.yichederrpg.platform.RpgNetworkBridge;
import net.minecraft.client.Minecraft;
import com.yichede.yichederrpg.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import com.yichede.yichederrpg.client.gui.RpgContainerScreenBridge;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;

public class PotentialCubeScreen extends RpgContainerScreenBridge<PotentialCubeMenu> {
    private static final Component TITLE = Component.translatable("screen.yichederrpg.potential.title");
    private static final Component ROLL = Component.translatable("screen.yichederrpg.potential.roll");
    private static final int BG = 0xFFE2D0A8;
    private static final int PANEL = 0xFFC5B48F;
    private static final int BORDER_DARK = 0xFF2A1A0C;
    private static final int BORDER_LIGHT = 0xFFF2E6C8;
    private static final int TEXT_DARK = 0xFF302414;
    private static final int TEXT_MUTED = 0xFF6B5A3D;
    private static final int TEXT_GOLD = 0xFFA06412;

    private Button rollButton;

    public PotentialCubeScreen(PotentialCubeMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, TITLE, 238, 176);
    }

    @Override
    protected void init() {
        super.init();
        this.rollButton = Button.builder(ROLL, button -> rollPotential())
                .bounds(this.leftPos + 60, this.topPos + 62, 56, 18)
                .build();
        addRenderableWidget(this.rollButton);
    }

    @Override
    public void containerTick() {
        super.containerTick();
        this.rollButton.active = this.menu.canRoll();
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

        drawSlot(graphics, x + 33, y + 38);
        drawSlot(graphics, x + 85, y + 38);
        graphics.fill(x + 122, y + 24, x + 226, y + 80, PANEL);
        graphics.fill(x + 122, y + 24, x + 226, y + 25, BORDER_LIGHT);
        graphics.fill(x + 122, y + 24, x + 123, y + 80, BORDER_LIGHT);
        graphics.fill(x + 122, y + 79, x + 226, y + 80, 0x886B5A3D);
        graphics.fill(x + 225, y + 24, x + 226, y + 80, 0x886B5A3D);

        drawInventorySlots(graphics, x + 37, y + 87);
    }

    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        graphics.drawCenteredString(this.font, TITLE, this.imageWidth / 2, 7, TEXT_DARK);
        graphics.drawString(this.font, Component.translatable("screen.yichederrpg.potential.equipment"), 28, 25, TEXT_GOLD, false);
        graphics.drawString(this.font, Component.translatable("screen.yichederrpg.potential.cube"), 84, 25, TEXT_GOLD, false);
        graphics.drawString(this.font, Component.translatable("screen.yichederrpg.potential.preview"), 128, 27, TEXT_GOLD, false);

        ItemStack equipment = this.menu.getEquipmentStack();
        int lineY = 39;
        for (Component line : PotentialCubeMenu.getPreviewLines(equipment)) {
            graphics.drawString(this.font, this.font.plainSubstrByWidth(line.getString(), 92), 128, lineY, lineY == 39 ? TEXT_DARK : TEXT_MUTED, false);
            lineY += 10;
            if (lineY > 71) {
                break;
            }
        }
        graphics.drawString(this.font, this.playerInventoryTitle, 38, 77, TEXT_DARK, false);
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

    private void rollPotential() {
        if (Minecraft.getInstance().player == null || Minecraft.getInstance().getConnection() == null) {
            return;
        }
        RpgNetworkBridge.sendToServer(new RollPotentialPacket());
    }
}
