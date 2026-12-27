package com.yichede.yichederrpg.mixin;

import com.yichede.yichederrpg.accessory.InventorySpaceRingSlot;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.world.inventory.Slot;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(targets = "net.blay09.mods.inventoryessentials.InventoryEssentialsIgnores", remap = false)
public abstract class InventoryEssentialsSpaceRingIgnoreMixin {
    @Inject(method = "shouldIgnoreSlot", at = @At("HEAD"), cancellable = true, remap = false)
    private static void yichederrpg$ignoreSpaceRingSlots(AbstractContainerScreen<?> screen, Slot slot,
                                                         CallbackInfoReturnable<Boolean> cir) {
        if (slot instanceof InventorySpaceRingSlot) {
            cir.setReturnValue(true);
        }
    }
}
