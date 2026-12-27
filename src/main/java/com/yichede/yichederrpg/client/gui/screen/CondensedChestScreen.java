package com.yichede.yichederrpg.client.gui.screen;

import com.yichede.yichederrpg.accessory.InventorySpaceRingSlot;
import com.yichede.yichederrpg.client.gui.GuiGraphics;
import com.yichede.yichederrpg.client.gui.RpgContainerScreenBridge;
import com.yichede.yichederrpg.storage.CondensedChestMenu;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;

public class CondensedChestScreen extends RpgContainerScreenBridge<CondensedChestMenu> {
    private static final Identifier VANILLA_SLOT = Identifier.withDefaultNamespace("container/slot");
    private static final int BACKGROUND = 0xFFC6C6C6;
    private static final int BORDER_LIGHT = 0xFFFFFFFF;
    private static final int BORDER_MID = 0xFF8B8B8B;
    private static final int BORDER_DARK = 0xFF373737;
    private static final int TEXT = 0xFF404040;

    public CondensedChestScreen(CondensedChestMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title, menu.imageWidth(), menu.imageHeight());
        this.inventoryLabelX = menu.playerInventoryX();
        this.inventoryLabelY = menu.playerInventoryY() - 11;
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTicks) {
        super.render(graphics, mouseX, mouseY, partialTicks);
        this.renderTooltip(graphics, mouseX, mouseY);
    }

    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        graphics.drawString(this.font, this.title, this.titleLabelX, this.titleLabelY, TEXT, false);
        graphics.drawString(this.font, this.playerInventoryTitle,
                this.inventoryLabelX, this.inventoryLabelY, TEXT, false);
    }

    @Override
    protected void renderBg(GuiGraphics graphics, float partialTicks, int mouseX, int mouseY) {
        int x = this.leftPos;
        int y = this.topPos;
        drawVanillaPanel(graphics, x, y, this.imageWidth, this.imageHeight);
        for (Slot slot : this.menu.slots) {
            if (slot instanceof InventorySpaceRingSlot || !slot.isActive()) {
                continue;
            }
            drawVanillaSlot(graphics, x + slot.x - 1, y + slot.y - 1);
        }
    }

    private void drawVanillaPanel(GuiGraphics graphics, int x, int y, int width, int height) {
        graphics.fill(x, y, x + width, y + height, BACKGROUND);
        graphics.fill(x, y, x + width, y + 2, BORDER_LIGHT);
        graphics.fill(x, y, x + 2, y + height, BORDER_LIGHT);
        graphics.fill(x, y + height - 2, x + width, y + height, BORDER_DARK);
        graphics.fill(x + width - 2, y, x + width, y + height, BORDER_DARK);
        graphics.fill(x + 2, y + 2, x + width - 2, y + 3, BORDER_MID);
    }

    private void drawVanillaSlot(GuiGraphics graphics, int x, int y) {
        graphics.blitSprite(VANILLA_SLOT, x, y, 18, 18);
    }
}
