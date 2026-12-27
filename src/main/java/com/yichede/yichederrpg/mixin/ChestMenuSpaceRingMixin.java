package com.yichede.yichederrpg.mixin;

import com.yichede.yichederrpg.accessory.InventorySpaceRingSlot;
import com.yichede.yichederrpg.accessory.SpaceRingMenuSlots;
import com.yichede.yichederrpg.menu.LootChestMenu;
import com.yichede.yichederrpg.network.packet.SyncAccessoriesPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ChestMenu.class)
public abstract class ChestMenuSpaceRingMixin {

    @Inject(method = "<init>(Lnet/minecraft/world/inventory/MenuType;ILnet/minecraft/world/entity/player/Inventory;Lnet/minecraft/world/Container;I)V",
            at = @At("TAIL"))
    private void yichederrpg$addSpaceRingSlots(MenuType<?> type, int containerId, Inventory inventory,
                                               Container container, int rows, CallbackInfo ci) {
        if (inventory.player instanceof ServerPlayer serverPlayer) {
            SyncAccessoriesPacket.sync(serverPlayer);
        }
        if ((Object) this instanceof LootChestMenu) {
            return;
        }
        AbstractContainerMenuAccessor accessor = (AbstractContainerMenuAccessor) this;
        for (Slot slot : SpaceRingMenuSlots.create(inventory.player, 184, 18)) {
            accessor.yichederrpg$addSlot(slot);
        }
    }

    @Inject(method = "quickMoveStack", at = @At("HEAD"), cancellable = true)
    private void yichederrpg$blockSpaceRingQuickMove(Player player, int index, CallbackInfoReturnable<ItemStack> cir) {
        if ((Object) this instanceof LootChestMenu) {
            return;
        }

        AbstractContainerMenu menu = (AbstractContainerMenu) (Object) this;
        if (index < 0 || index >= menu.slots.size()) {
            return;
        }
        if (menu.slots.get(index) instanceof InventorySpaceRingSlot) {
            cir.setReturnValue(ItemStack.EMPTY);
        }
    }
}
