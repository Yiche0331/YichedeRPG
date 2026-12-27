package com.yichede.yichederrpg.mixin;

import com.yichede.yichederrpg.item.SpaceRingAutoInsert;
import com.yichede.yichederrpg.item.StorageRingAutoInsert;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Inventory.class)
public abstract class InventoryAutoStorageMixin {
    @Shadow
    @Final
    public Player player;

    @Inject(method = "add(ILnet/minecraft/world/item/ItemStack;)Z", at = @At("HEAD"), cancellable = true)
    private void yichederrpg$insertIntoStorageRings(int slot, ItemStack stack, CallbackInfoReturnable<Boolean> cir) {
        if (StorageRingAutoInsert.tryInsert(player, stack) && stack.isEmpty()) {
            cir.setReturnValue(true);
        }
    }

    @Inject(method = "add(ILnet/minecraft/world/item/ItemStack;)Z", at = @At("RETURN"), cancellable = true)
    private void yichederrpg$insertIntoSpaceRingWhenFull(int slot, ItemStack stack, CallbackInfoReturnable<Boolean> cir) {
        if (!cir.getReturnValue() && SpaceRingAutoInsert.tryInsert(player, stack) && stack.isEmpty()) {
            cir.setReturnValue(true);
        }
    }
}
