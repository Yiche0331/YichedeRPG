package com.yichede.yichederrpg.mixin;

import com.yichede.yichederrpg.accessory.AccessoryContainer;
import com.yichede.yichederrpg.accessory.InventoryAccessorySlot;
import com.yichede.yichederrpg.client.gui.GuiGraphics;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.inventory.Slot;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(InventoryScreen.class)
public abstract class InventoryScreenAccessoryMixin extends AbstractContainerScreen<InventoryMenu> {

    private static final int SLOT_DARK = 0xFF4A4A4A;
    private static final int SLOT_LIGHT = 0xFFEFEFEF;
    private static final int SLOT_MID = 0xFF8B8B8B;
    private static final int ICON = 0x99505050;

    private InventoryScreenAccessoryMixin(InventoryMenu menu, Inventory playerInventory, Component title) {
        super(menu, playerInventory, title);
    }

    @Inject(method = "extractBackground", at = @At("TAIL"))
    private void yichederrpg$renderAccessorySlots(GuiGraphicsExtractor graphics, CallbackInfo ci) {
        GuiGraphics guiGraphics = new GuiGraphics(graphics);
        for (Slot slot : this.menu.slots) {
            if (slot instanceof InventoryAccessorySlot accessorySlot) {
                int x = this.leftPos + slot.x;
                int y = this.topPos + slot.y;
                drawSlotBackground(guiGraphics, x - 1, y - 1);
                if (slot.getItem().isEmpty()) {
                    drawAccessoryIcon(guiGraphics, accessorySlot.getAccessorySlot(), x, y);
                }
            }
        }
    }

    @Inject(method = "extractRenderState", at = @At("TAIL"))
    private void yichederrpg$renderAccessorySlotTooltip(GuiGraphicsExtractor graphics, CallbackInfo ci) {
        if (!this.menu.getCarried().isEmpty()) {
            return;
        }

        int mouseX = graphics.mouseX();
        int mouseY = graphics.mouseY();
        GuiGraphics guiGraphics = new GuiGraphics(graphics);
        for (Slot slot : this.menu.slots) {
            if (slot instanceof InventoryAccessorySlot accessorySlot
                    && slot.getItem().isEmpty()
                    && this.isHovering(slot.x, slot.y, 16, 16, mouseX, mouseY)) {
                guiGraphics.renderTooltip(this.font, Component.translatable(tooltipKey(accessorySlot.getAccessorySlot())), mouseX, mouseY);
                return;
            }
        }
    }

    private static void drawSlotBackground(GuiGraphics graphics, int x, int y) {
        graphics.fill(x, y, x + 18, y + 18, SLOT_DARK);
        graphics.fill(x + 1, y + 1, x + 18, y + 18, SLOT_LIGHT);
        graphics.fill(x + 1, y + 1, x + 17, y + 17, SLOT_MID);
        graphics.fill(x + 2, y + 2, x + 16, y + 16, 0xFFB8B8B8);
    }

    private static void drawAccessoryIcon(GuiGraphics graphics, int slot, int x, int y) {
        switch (slot) {
            case AccessoryContainer.SLOT_LANTERN -> drawLanternIcon(graphics, x, y);
            case AccessoryContainer.SLOT_NECKLACE -> drawNecklaceIcon(graphics, x, y);
            case AccessoryContainer.SLOT_RING -> drawRingIcon(graphics, x, y);
            default -> {
            }
        }
    }

    private static void drawLanternIcon(GuiGraphics graphics, int x, int y) {
        graphics.fill(x + 6, y + 2, x + 10, y + 3, ICON);
        graphics.fill(x + 5, y + 3, x + 6, y + 5, ICON);
        graphics.fill(x + 10, y + 3, x + 11, y + 5, ICON);
        graphics.fill(x + 5, y + 5, x + 11, y + 6, ICON);
        graphics.fill(x + 4, y + 6, x + 5, y + 13, ICON);
        graphics.fill(x + 11, y + 6, x + 12, y + 13, ICON);
        graphics.fill(x + 5, y + 12, x + 11, y + 13, ICON);
        graphics.fill(x + 6, y + 7, x + 10, y + 11, 0x55707070);
    }

    private static void drawNecklaceIcon(GuiGraphics graphics, int x, int y) {
        dot(graphics, x + 4, y + 4);
        dot(graphics, x + 5, y + 6);
        dot(graphics, x + 6, y + 8);
        dot(graphics, x + 7, y + 10);
        dot(graphics, x + 10, y + 4);
        dot(graphics, x + 9, y + 6);
        dot(graphics, x + 8, y + 8);
        graphics.fill(x + 7, y + 11, x + 10, y + 14, ICON);
        graphics.fill(x + 8, y + 14, x + 9, y + 15, ICON);
    }

    private static void drawRingIcon(GuiGraphics graphics, int x, int y) {
        graphics.fill(x + 6, y + 4, x + 10, y + 5, ICON);
        graphics.fill(x + 4, y + 6, x + 5, y + 10, ICON);
        graphics.fill(x + 11, y + 6, x + 12, y + 10, ICON);
        graphics.fill(x + 6, y + 12, x + 10, y + 13, ICON);
        dot(graphics, x + 5, y + 5);
        dot(graphics, x + 10, y + 5);
        dot(graphics, x + 5, y + 11);
        dot(graphics, x + 10, y + 11);
    }

    private static void dot(GuiGraphics graphics, int x, int y) {
        graphics.fill(x, y, x + 2, y + 2, ICON);
    }

    private static String tooltipKey(int slot) {
        return switch (slot) {
            case AccessoryContainer.SLOT_LANTERN -> "screen.yichederrpg.accessory.slot.lantern";
            case AccessoryContainer.SLOT_NECKLACE -> "screen.yichederrpg.accessory.slot.necklace";
            case AccessoryContainer.SLOT_RING -> "screen.yichederrpg.accessory.slot.ring";
            default -> "container.yichederrpg.accessory";
        };
    }
}
