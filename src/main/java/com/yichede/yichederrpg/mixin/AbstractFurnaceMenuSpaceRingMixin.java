package com.yichede.yichederrpg.mixin;

import com.yichede.yichederrpg.accessory.InventorySpaceRingSlot;
import com.yichede.yichederrpg.accessory.SpaceRingMenuSlots;
import com.yichede.yichederrpg.network.packet.SyncAccessoriesPacket;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.AbstractFurnaceMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.RecipeBookType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipePropertySet;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(AbstractFurnaceMenu.class)
public abstract class AbstractFurnaceMenuSpaceRingMixin {
    @Inject(
            method = "<init>(Lnet/minecraft/world/inventory/MenuType;Lnet/minecraft/resources/ResourceKey;Lnet/minecraft/world/inventory/RecipeBookType;ILnet/minecraft/world/entity/player/Inventory;Lnet/minecraft/world/Container;Lnet/minecraft/world/inventory/ContainerData;)V",
            at = @At("TAIL")
    )
    private void yichederrpg$addSpaceRingSlots(MenuType<?> menuType,
                                               ResourceKey<RecipePropertySet> acceptedInputs,
                                               RecipeBookType recipeBookType,
                                               int containerId,
                                               Inventory inventory,
                                               Container container,
                                               ContainerData data,
                                               CallbackInfo ci) {
        if (inventory.player instanceof ServerPlayer serverPlayer) {
            SyncAccessoriesPacket.sync(serverPlayer);
        }

        AbstractContainerMenuAccessor accessor = (AbstractContainerMenuAccessor) this;
        for (Slot slot : SpaceRingMenuSlots.create(inventory.player,
                SpaceRingMenuSlots.DEFAULT_START_X, SpaceRingMenuSlots.DEFAULT_START_Y)) {
            accessor.yichederrpg$addSlot(slot);
        }
    }

    @Inject(method = "quickMoveStack", at = @At("HEAD"), cancellable = true)
    private void yichederrpg$blockSpaceRingQuickMove(Player player, int index,
                                                     CallbackInfoReturnable<ItemStack> cir) {
        AbstractContainerMenu menu = (AbstractContainerMenu) (Object) this;
        if (index < 0 || index >= menu.slots.size()) {
            return;
        }
        if (menu.slots.get(index) instanceof InventorySpaceRingSlot) {
            cir.setReturnValue(ItemStack.EMPTY);
        }
    }
}
