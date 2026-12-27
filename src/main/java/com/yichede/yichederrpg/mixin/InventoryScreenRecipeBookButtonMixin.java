package com.yichede.yichederrpg.mixin;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.ImageButton;
import net.minecraft.client.gui.components.Renderable;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.InventoryMenu;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(InventoryScreen.class)
public abstract class InventoryScreenRecipeBookButtonMixin extends AbstractContainerScreen<InventoryMenu> {

    private static final int VANILLA_RECIPE_BOOK_X = 104;
    private static final int LEGACY_RIGHT_SHIFT_X = 24;
    private static final int RECIPE_BOOK_SHIFT_X = 0;
    private static final int RECIPE_BOOK_Y_FROM_CENTER = -22;

    private InventoryScreenRecipeBookButtonMixin(InventoryMenu menu, Inventory playerInventory, Component title) {
        super(menu, playerInventory, title);
    }

    // AbstractRecipeBookScreen now initializes the button at the vanilla position.
    @Inject(method = "extractRenderState", at = @At("HEAD"))
    private void yichederrpg$keepRecipeBookButtonMoved(GuiGraphicsExtractor graphics, CallbackInfo ci) {
        int vanillaX = this.leftPos + VANILLA_RECIPE_BOOK_X;
        int movedX = vanillaX + RECIPE_BOOK_SHIFT_X;
        int legacyMovedX = vanillaX + LEGACY_RIGHT_SHIFT_X;
        int buttonY = this.height / 2 + RECIPE_BOOK_Y_FROM_CENTER;

        for (Renderable renderable : this.renderables) {
            if (renderable instanceof ImageButton button
                    && button.getWidth() == 20
                    && button.getHeight() == 18
                    && button.getY() == buttonY
                    && (button.getX() == vanillaX || button.getX() == movedX || button.getX() == legacyMovedX)) {
                button.setPosition(movedX, buttonY);
                return;
            }
        }
    }
}
