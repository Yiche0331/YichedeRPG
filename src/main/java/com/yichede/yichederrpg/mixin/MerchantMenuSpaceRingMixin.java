package com.yichede.yichederrpg.mixin;

import com.yichede.yichederrpg.accessory.SpaceRingMenuMixinSupport;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.MerchantMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.trading.Merchant;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(MerchantMenu.class)
public abstract class MerchantMenuSpaceRingMixin {
    @Inject(method = "<init>(ILnet/minecraft/world/entity/player/Inventory;Lnet/minecraft/world/item/trading/Merchant;)V",
            at = @At("TAIL"))
    private void yichederrpg$addSpaceRingSlots(int containerId, Inventory inventory,
                                               Merchant merchant, CallbackInfo ci) {
        SpaceRingMenuMixinSupport.addSlots((AbstractContainerMenu) (Object) this, inventory, 284, 84);
    }

    @Inject(method = "quickMoveStack", at = @At("HEAD"), cancellable = true)
    private void yichederrpg$blockSpaceRingQuickMove(Player player, int index,
                                                     CallbackInfoReturnable<ItemStack> cir) {
        if (SpaceRingMenuMixinSupport.isSpaceRingSlot((AbstractContainerMenu) (Object) this, index)) {
            cir.setReturnValue(ItemStack.EMPTY);
        }
    }
}
