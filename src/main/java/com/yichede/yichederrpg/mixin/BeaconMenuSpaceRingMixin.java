package com.yichede.yichederrpg.mixin;

import com.yichede.yichederrpg.accessory.SpaceRingMenuMixinSupport;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.BeaconMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(BeaconMenu.class)
public abstract class BeaconMenuSpaceRingMixin {
    @Inject(method = "<init>(ILnet/minecraft/world/Container;Lnet/minecraft/world/inventory/ContainerData;Lnet/minecraft/world/inventory/ContainerLevelAccess;)V",
            at = @At("TAIL"))
    private void yichederrpg$addSpaceRingSlots(int containerId, Container inventory,
                                               ContainerData data, ContainerLevelAccess access, CallbackInfo ci) {
        SpaceRingMenuMixinSupport.addSlots((AbstractContainerMenu) (Object) this, inventory, 238, 137);
    }

    @Inject(method = "quickMoveStack", at = @At("HEAD"), cancellable = true)
    private void yichederrpg$blockSpaceRingQuickMove(Player player, int index,
                                                     CallbackInfoReturnable<ItemStack> cir) {
        if (SpaceRingMenuMixinSupport.isSpaceRingSlot((AbstractContainerMenu) (Object) this, index)) {
            cir.setReturnValue(ItemStack.EMPTY);
        }
    }
}
