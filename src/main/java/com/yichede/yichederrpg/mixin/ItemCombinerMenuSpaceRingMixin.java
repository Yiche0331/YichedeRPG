package com.yichede.yichederrpg.mixin;

import com.yichede.yichederrpg.accessory.SpaceRingMenuMixinSupport;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.ItemCombinerMenu;
import net.minecraft.world.inventory.ItemCombinerMenuSlotDefinition;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ItemCombinerMenu.class)
public abstract class ItemCombinerMenuSpaceRingMixin {
    @Inject(
            method = "<init>(Lnet/minecraft/world/inventory/MenuType;ILnet/minecraft/world/entity/player/Inventory;Lnet/minecraft/world/inventory/ContainerLevelAccess;Lnet/minecraft/world/inventory/ItemCombinerMenuSlotDefinition;)V",
            at = @At("TAIL")
    )
    private void yichederrpg$addSpaceRingSlots(MenuType<?> menuType,
                                               int containerId,
                                               Inventory inventory,
                                               ContainerLevelAccess access,
                                               ItemCombinerMenuSlotDefinition slotDefinition,
                                               CallbackInfo ci) {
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
