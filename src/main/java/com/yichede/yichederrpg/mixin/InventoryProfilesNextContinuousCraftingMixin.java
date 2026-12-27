package com.yichede.yichederrpg.mixin;

import com.yichede.yichederrpg.accessory.InventorySpaceRingSlot;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.ArrayList;
import java.util.List;

@Mixin(targets = "org.anti_ad.mc.ipnext.event.ContinuousCraftingHandler$Monitor", remap = false)
public abstract class InventoryProfilesNextContinuousCraftingMixin {
    @Mutable
    @Final
    @Shadow(remap = false)
    private List<Integer> playerSlotIndices;

    @Inject(method = "<init>", at = @At("TAIL"), remap = false)
    private void yichederrpg$includeSpaceRingSlotsForCrafting(AbstractContainerMenu menu, CallbackInfo ci) {
        List<Integer> extendedIndices = null;
        for (Slot slot : menu.slots) {
            if (!(slot instanceof InventorySpaceRingSlot)) {
                continue;
            }
            if (extendedIndices == null) {
                extendedIndices = new ArrayList<>(this.playerSlotIndices);
            }
            extendedIndices.add(slot.index);
        }
        if (extendedIndices != null) {
            this.playerSlotIndices = extendedIndices;
        }
    }
}
