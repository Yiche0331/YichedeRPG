package com.yichede.yichederrpg.mixin;

import com.yichede.yichederrpg.accessory.InventorySpaceRingSlot;
import com.yichede.yichederrpg.accessory.SpaceRingMenuSlots;
import com.yichede.yichederrpg.accessory.SpaceRingSidebarState;
import com.yichede.yichederrpg.client.gui.GuiGraphics;
import com.yichede.yichederrpg.network.packet.SortSpaceRingPacket;
import com.yichede.yichederrpg.network.packet.StackSpaceRingPacket;
import com.yichede.yichederrpg.platform.RpgNetworkBridge;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.ArrayList;
import java.util.List;

@Mixin(AbstractContainerScreen.class)
public abstract class AbstractContainerScreenSpaceRingMixin<T extends AbstractContainerMenu> extends Screen {
    private static final int PANEL_BG = 0xFFE0D0A8;
    private static final int PANEL_INSET = 0xFFC7B58A;
    private static final int BORDER_DARK = 0xFF4A351A;
    private static final int BORDER_LIGHT = 0xFFF3E3BD;
    private static final int SLOT_DARK = 0xFF4A4A4A;
    private static final int SLOT_LIGHT = 0xFFEFEFEF;
    private static final int SLOT_MID = 0xFF8B8B8B;
    private static final int TEXT = 0xFF3A2A16;
    private static final int TAB_WIDTH = 14;
    private static final int TAB_HEIGHT = 24;
    private static final int PANEL_BUTTON_WIDTH = 34;
    private static final int PANEL_BUTTON_HEIGHT = 14;
    private static final int PANEL_BUTTON_GAP = 4;

    @Shadow
    @Final
    protected int imageWidth;
    @Shadow
    @Final
    protected int imageHeight;
    @Shadow
    protected int leftPos;
    @Shadow
    protected int topPos;
    @Shadow
    @Final
    protected T menu;

    @Shadow
    protected abstract boolean isHovering(int x, int y, int width, int height, double mouseX, double mouseY);

    protected AbstractContainerScreenSpaceRingMixin(Component title) {
        super(title);
    }

    @Inject(
            method = "extractContents",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/client/gui/screens/Screen;extractRenderState(Lnet/minecraft/client/gui/GuiGraphicsExtractor;)V",
                    shift = At.Shift.AFTER
            )
    )
    private void yichederrpg$renderSpaceRingSidebar(GuiGraphicsExtractor graphics, CallbackInfo ci) {
        GuiGraphics guiGraphics = new GuiGraphics(graphics);
        List<InventorySpaceRingSlot> slots = spaceRingSlots();
        if (slots.isEmpty()) {
            return;
        }

        InventorySpaceRingSlot first = slots.getFirst();
        int panelX = panelX(first);
        int panelY = panelY(first);
        if (!SpaceRingSidebarState.isExpanded()) {
            drawToggleTab(guiGraphics, tabX(panelX), tabY(panelX, panelY));
            return;
        }

        drawPanel(guiGraphics, panelX, panelY);
        guiGraphics.drawString(this.font, Component.translatable("screen.yichederrpg.space_ring.title"),
                panelX + 8, panelY + 7, TEXT, false);
        drawPanelButton(guiGraphics, stackButtonX(panelX), panelButtonY(panelY),
                Component.translatable("screen.yichederrpg.space_ring.stack"));
        drawPanelButton(guiGraphics, sortButtonX(panelX), panelButtonY(panelY),
                Component.translatable("screen.yichederrpg.space_ring.sort"));
        for (InventorySpaceRingSlot slot : slots) {
            int x = this.leftPos + slot.x;
            int y = this.topPos + slot.y;
            drawSlotBackground(guiGraphics, x - 1, y - 1);
            if (!slot.isUnlocked()) {
                drawLockedOverlay(guiGraphics, x, y);
            }
        }
        drawToggleTab(guiGraphics, tabX(panelX), tabY(panelX, panelY));
    }

    // Recipe-book screens call extractContents directly when the inventory is visible.
    @Inject(method = "extractContents", at = @At("TAIL"))
    private void yichederrpg$renderSpaceRingTooltip(GuiGraphicsExtractor graphics, CallbackInfo ci) {
        if (!SpaceRingSidebarState.isExpanded() || !this.menu.getCarried().isEmpty()) {
            return;
        }
        int mouseX = graphics.mouseX();
        int mouseY = graphics.mouseY();
        GuiGraphics guiGraphics = new GuiGraphics(graphics);
        List<InventorySpaceRingSlot> slots = spaceRingSlots();
        if (!slots.isEmpty()) {
            InventorySpaceRingSlot first = slots.getFirst();
            int panelX = panelX(first);
            int panelY = panelY(first);
            if (isInside(mouseX, mouseY, stackButtonX(panelX), panelButtonY(panelY), PANEL_BUTTON_WIDTH, PANEL_BUTTON_HEIGHT)) {
                guiGraphics.renderTooltip(this.font,
                        Component.translatable("screen.yichederrpg.space_ring.stack_tooltip"), mouseX, mouseY);
                return;
            }
            if (isInside(mouseX, mouseY, sortButtonX(panelX), panelButtonY(panelY), PANEL_BUTTON_WIDTH, PANEL_BUTTON_HEIGHT)) {
                guiGraphics.renderTooltip(this.font,
                        Component.translatable("screen.yichederrpg.space_ring.sort_tooltip"), mouseX, mouseY);
                return;
            }
        }
        for (InventorySpaceRingSlot slot : slots) {
            if (slot.getItem().isEmpty() && this.isHovering(slot.x, slot.y, 16, 16, mouseX, mouseY)) {
                String key = slot.isUnlocked()
                        ? "screen.yichederrpg.space_ring.slot"
                        : "screen.yichederrpg.space_ring.locked";
                guiGraphics.renderTooltip(this.font, Component.translatable(key), mouseX, mouseY);
                return;
            }
        }
    }

    @Inject(method = "mouseClicked", at = @At("HEAD"), cancellable = true)
    private void yichederrpg$handleSpaceRingSidebarClick(MouseButtonEvent event, boolean doubleClick,
                                                         CallbackInfoReturnable<Boolean> cir) {
        double mouseX = event.x();
        double mouseY = event.y();
        if (!event.isLeftMouse()) {
            return;
        }
        List<InventorySpaceRingSlot> slots = spaceRingSlots();
        if (slots.isEmpty()) {
            return;
        }

        InventorySpaceRingSlot first = slots.getFirst();
        int panelX = panelX(first);
        int panelY = panelY(first);
        if (isInside(mouseX, mouseY, tabX(panelX), tabY(panelX, panelY), TAB_WIDTH, TAB_HEIGHT)) {
            SpaceRingSidebarState.toggle();
            cir.setReturnValue(true);
            return;
        }

        if (SpaceRingSidebarState.isExpanded()
                && isInside(mouseX, mouseY, stackButtonX(panelX), panelButtonY(panelY), PANEL_BUTTON_WIDTH, PANEL_BUTTON_HEIGHT)) {
            RpgNetworkBridge.sendToServer(new StackSpaceRingPacket());
            cir.setReturnValue(true);
            return;
        }

        if (SpaceRingSidebarState.isExpanded()
                && isInside(mouseX, mouseY, sortButtonX(panelX), panelButtonY(panelY), PANEL_BUTTON_WIDTH, PANEL_BUTTON_HEIGHT)) {
            RpgNetworkBridge.sendToServer(new SortSpaceRingPacket());
            cir.setReturnValue(true);
            return;
        }

        if (SpaceRingSidebarState.isExpanded()
                && isInside(mouseX, mouseY, panelX, panelY, SpaceRingMenuSlots.PANEL_WIDTH, SpaceRingMenuSlots.PANEL_HEIGHT)
                && !isOverSpaceRingSlot(mouseX, mouseY, slots)) {
            cir.setReturnValue(true);
        }
    }

    private List<InventorySpaceRingSlot> spaceRingSlots() {
        List<InventorySpaceRingSlot> result = new ArrayList<>();
        for (Slot slot : this.menu.slots) {
            if (slot instanceof InventorySpaceRingSlot spaceSlot && spaceSlot.hasRing()) {
                result.add(spaceSlot);
            }
        }
        return result;
    }

    private int panelX(InventorySpaceRingSlot first) {
        return this.leftPos + first.x - 6;
    }

    private int panelY(InventorySpaceRingSlot first) {
        return this.topPos + first.y - 22;
    }

    private int tabX(int panelX) {
        if (SpaceRingSidebarState.isExpanded()) {
            return panelX + SpaceRingMenuSlots.PANEL_WIDTH + 2;
        }
        return this.leftPos + this.imageWidth + 6;
    }

    private int tabY(int panelX, int panelY) {
        if (SpaceRingSidebarState.isExpanded()) {
            return panelY + 4;
        }
        return this.topPos + this.imageHeight - TAB_HEIGHT - 4;
    }

    private int sortButtonX(int panelX) {
        return panelX + SpaceRingMenuSlots.PANEL_WIDTH - PANEL_BUTTON_WIDTH - 7;
    }

    private int stackButtonX(int panelX) {
        return sortButtonX(panelX) - PANEL_BUTTON_WIDTH - PANEL_BUTTON_GAP;
    }

    private int panelButtonY(int panelY) {
        return panelY + 5;
    }

    private void drawToggleTab(GuiGraphics graphics, int x, int y) {
        graphics.fill(x, y, x + TAB_WIDTH, y + TAB_HEIGHT, BORDER_DARK);
        graphics.fill(x + 1, y + 1, x + TAB_WIDTH, y + TAB_HEIGHT - 1, PANEL_BG);
        graphics.drawString(this.font, SpaceRingSidebarState.isExpanded() ? "<" : ">",
                x + 4, y + 8, TEXT, false);
    }

    private void drawPanelButton(GuiGraphics graphics, int x, int y, Component label) {
        graphics.fill(x, y, x + PANEL_BUTTON_WIDTH, y + PANEL_BUTTON_HEIGHT, BORDER_DARK);
        graphics.fill(x + 1, y + 1, x + PANEL_BUTTON_WIDTH - 1, y + PANEL_BUTTON_HEIGHT - 1, PANEL_BG);
        int labelX = x + (PANEL_BUTTON_WIDTH - this.font.width(label)) / 2;
        graphics.drawString(this.font, label, labelX, y + 3, TEXT, false);
    }

    private void drawPanel(GuiGraphics graphics, int x, int y) {
        graphics.fill(x, y, x + SpaceRingMenuSlots.PANEL_WIDTH, y + SpaceRingMenuSlots.PANEL_HEIGHT, PANEL_BG);
        graphics.fill(x, y, x + SpaceRingMenuSlots.PANEL_WIDTH, y + 1, BORDER_LIGHT);
        graphics.fill(x, y, x + 1, y + SpaceRingMenuSlots.PANEL_HEIGHT, BORDER_LIGHT);
        graphics.fill(x, y + SpaceRingMenuSlots.PANEL_HEIGHT - 1,
                x + SpaceRingMenuSlots.PANEL_WIDTH, y + SpaceRingMenuSlots.PANEL_HEIGHT, BORDER_DARK);
        graphics.fill(x + SpaceRingMenuSlots.PANEL_WIDTH - 1, y,
                x + SpaceRingMenuSlots.PANEL_WIDTH, y + SpaceRingMenuSlots.PANEL_HEIGHT, BORDER_DARK);
        graphics.fill(x + 5, y + 22, x + SpaceRingMenuSlots.PANEL_WIDTH - 5,
                y + SpaceRingMenuSlots.PANEL_HEIGHT - 6, PANEL_INSET);
    }

    private static void drawSlotBackground(GuiGraphics graphics, int x, int y) {
        graphics.fill(x, y, x + 18, y + 18, SLOT_DARK);
        graphics.fill(x + 1, y + 1, x + 18, y + 18, SLOT_LIGHT);
        graphics.fill(x + 1, y + 1, x + 17, y + 17, SLOT_MID);
        graphics.fill(x + 2, y + 2, x + 16, y + 16, 0xFFB8B8B8);
    }

    private static void drawLockedOverlay(GuiGraphics graphics, int x, int y) {
        graphics.fill(x + 1, y + 1, x + 15, y + 15, 0xAA202020);
        graphics.fill(x + 5, y + 6, x + 11, y + 12, 0xCC707070);
        graphics.fill(x + 6, y + 4, x + 10, y + 5, 0xCC707070);
        graphics.fill(x + 5, y + 5, x + 6, y + 8, 0xCC707070);
        graphics.fill(x + 10, y + 5, x + 11, y + 8, 0xCC707070);
    }

    private boolean isOverSpaceRingSlot(double mouseX, double mouseY, List<InventorySpaceRingSlot> slots) {
        double localX = mouseX - this.leftPos;
        double localY = mouseY - this.topPos;
        for (InventorySpaceRingSlot slot : slots) {
            if (localX >= slot.x - 1 && localX < slot.x + 17
                    && localY >= slot.y - 1 && localY < slot.y + 17) {
                return true;
            }
        }
        return false;
    }

    private static boolean isInside(double mouseX, double mouseY, int x, int y, int width, int height) {
        return mouseX >= x && mouseX < x + width && mouseY >= y && mouseY < y + height;
    }
}
