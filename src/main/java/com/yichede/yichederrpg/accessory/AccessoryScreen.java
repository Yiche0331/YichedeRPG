package com.yichede.yichederrpg.accessory;

import com.yichede.yichederrpg.client.gui.GuiGraphics;
import com.yichede.yichederrpg.client.gui.RpgContainerScreenBridge;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

public class AccessoryScreen extends RpgContainerScreenBridge<AccessoryMenu> {

    public AccessoryScreen(AccessoryMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, Component.translatable("container.yichederrpg.accessory"), 176, 133);
    }

    @Override
    protected void init() {
        super.init();
        this.inventoryLabelY = this.imageHeight - 94;
    }

    @Override
    public void render(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTicks) {
        super.render(guiGraphics, mouseX, mouseY, partialTicks);
        this.renderTooltip(guiGraphics, mouseX, mouseY);
    }

    @Override
    protected void renderBg(GuiGraphics guiGraphics, float partialTicks, int mouseX, int mouseY) {
        int x = this.leftPos;
        int y = this.topPos;

        guiGraphics.fill(x, y, x + imageWidth, y + imageHeight, 0xFFC6C6C6);
        guiGraphics.fill(x, y, x + imageWidth, y + 1, 0xFFFFFFFF);
        guiGraphics.fill(x, y, x + 1, y + imageHeight, 0xFFFFFFFF);
        guiGraphics.fill(x + imageWidth - 1, y, x + imageWidth, y + imageHeight, 0xFF555555);
        guiGraphics.fill(x, y + imageHeight - 1, x + imageWidth, y + imageHeight, 0xFF555555);

        int slotGap = 22;
        int slotStartX = (this.imageWidth - (16 + (AccessoryContainer.SLOT_COUNT - 1) * slotGap)) / 2;
        int slotY = 20;
        for (int i = 0; i < AccessoryContainer.SLOT_COUNT; i++) {
            int slotX = slotStartX + i * slotGap;
            drawSlotBackground(guiGraphics, x + slotX - 1, y + slotY - 1);
        }

        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                drawSlotBackground(guiGraphics, x + 7 + col * 18, y + 50 + row * 18);
            }
        }
        for (int col = 0; col < 9; col++) {
            drawSlotBackground(guiGraphics, x + 7 + col * 18, y + 108);
        }
    }

    private void drawSlotBackground(GuiGraphics guiGraphics, int x, int y) {
        guiGraphics.fill(x, y, x + 18, y + 18, 0xFF8B8B8B);
        guiGraphics.fill(x + 1, y + 1, x + 18, y + 18, 0xFFFFFFFF);
        guiGraphics.fill(x + 1, y + 1, x + 17, y + 17, 0xFF8B8B8B);
    }

    @Override
    protected void renderLabels(GuiGraphics guiGraphics, int mouseX, int mouseY) {
        guiGraphics.drawString(this.font, Component.translatable("container.yichederrpg.accessory"), 8, 6, 0x404040, false);

        int slotGap = 22;
        int slotStartX = (this.imageWidth - (16 + (AccessoryContainer.SLOT_COUNT - 1) * slotGap)) / 2;
        int slotY = 20;
        for (int i = 0; i < AccessoryContainer.SLOT_COUNT; i++) {
            String slotName = AccessoryContainer.SLOT_NAMES[i];
            int slotX = slotStartX + i * slotGap;
            int labelX = slotX + 8 - (this.font.width(slotName) / 2);
            guiGraphics.drawString(this.font, slotName, labelX, slotY - 10, 0xFF3A2A1A, true);
        }

        guiGraphics.drawString(this.font, Component.translatable("screen.yichederrpg.accessory.slot_hint"), 8, 38, 0xFF404040, false);
        guiGraphics.drawString(this.font, this.playerInventoryTitle, this.inventoryLabelX, this.inventoryLabelY, 0x404040, false);
    }
}
