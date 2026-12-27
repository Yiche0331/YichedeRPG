package com.yichede.yichederrpg.mixin;

import com.yichede.yichederrpg.accessory.SpaceRingMenuMixinSupport;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.DispenserMenu;
import net.minecraft.world.inventory.HopperMenu;
import net.minecraft.world.inventory.ShulkerBoxMenu;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin({DispenserMenu.class, HopperMenu.class, ShulkerBoxMenu.class})
public abstract class SimpleContainerMenuSpaceRingMixin {
    @Inject(method = "<init>(ILnet/minecraft/world/entity/player/Inventory;Lnet/minecraft/world/Container;)V",
            at = @At("TAIL"))
    private void yichederrpg$addSpaceRingSlots(int containerId, Inventory inventory,
                                               Container container, CallbackInfo ci) {
        SpaceRingMenuMixinSupport.addDefaultSlots((AbstractContainerMenu) (Object) this, inventory);
    }

    @Inject(method = "quickMoveStack", at = @At("HEAD"), cancellable = true)
    private void yichederrpg$blockSpaceRingQuickMove(Player player, int index,
                                                     CallbackInfoReturnable<ItemStack> cir) {
        if (SpaceRingMenuMixinSupport.isSpaceRingSlot((AbstractContainerMenu) (Object) this, index)) {
            cir.setReturnValue(ItemStack.EMPTY);
        }
    }
}
