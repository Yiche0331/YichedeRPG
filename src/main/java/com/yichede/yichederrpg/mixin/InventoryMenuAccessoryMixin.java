package com.yichede.yichederrpg.mixin;

import com.yichede.yichederrpg.accessory.AccessoryContainer;
import com.yichede.yichederrpg.accessory.InventoryAccessorySlot;
import com.yichede.yichederrpg.accessory.InventorySpaceRingSlot;
import com.yichede.yichederrpg.accessory.PlayerAccessoryInventory;
import com.yichede.yichederrpg.accessory.SpaceRingMenuSlots;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(InventoryMenu.class)
public abstract class InventoryMenuAccessoryMixin {

    @Inject(method = "<init>", at = @At("TAIL"))
    private void yichederrpg$addAccessorySlots(Inventory playerInventory, boolean active, Player owner, CallbackInfo ci) {
        PlayerAccessoryInventory accessoryInventory = new PlayerAccessoryInventory(owner);
        AbstractContainerMenuAccessor accessor = (AbstractContainerMenuAccessor) this;
        accessor.yichederrpg$addSlot(new InventoryAccessorySlot(accessoryInventory, AccessoryContainer.SLOT_LANTERN));
        accessor.yichederrpg$addSlot(new InventoryAccessorySlot(accessoryInventory, AccessoryContainer.SLOT_NECKLACE));
        accessor.yichederrpg$addSlot(new InventoryAccessorySlot(accessoryInventory, AccessoryContainer.SLOT_RING));

        for (Slot slot : SpaceRingMenuSlots.create(owner,
                SpaceRingMenuSlots.DEFAULT_START_X, SpaceRingMenuSlots.DEFAULT_START_Y)) {
            accessor.yichederrpg$addSlot(slot);
        }
    }

    @Inject(method = "quickMoveStack", at = @At("HEAD"), cancellable = true)
    private void yichederrpg$quickMoveIntoAccessorySlot(Player player, int index, CallbackInfoReturnable<ItemStack> cir) {
        AbstractContainerMenu menu = (AbstractContainerMenu) (Object) this;
        if (index < 0 || index >= menu.slots.size()) {
            return;
        }
        Slot sourceSlot = menu.slots.get(index);
        if (!sourceSlot.hasItem()) {
            return;
        }

        if (sourceSlot instanceof InventorySpaceRingSlot) {
            ItemStack sourceStack = sourceSlot.getItem();
            ItemStack original = sourceStack.copy();
            if (!((AbstractContainerMenuAccessor) this).yichederrpg$moveItemStackTo(
                    sourceStack, InventoryMenu.INV_SLOT_START, InventoryMenu.USE_ROW_SLOT_END, false)) {
                return;
            }

            if (sourceStack.isEmpty()) {
                sourceSlot.setByPlayer(ItemStack.EMPTY, original);
            } else {
                sourceSlot.setChanged();
            }
            sourceSlot.onTake(player, sourceStack);
            cir.setReturnValue(original);
            return;
        }

        if (index < InventoryMenu.INV_SLOT_START || index >= InventoryMenu.USE_ROW_SLOT_END) {
            return;
        }

        if (sourceSlot instanceof InventoryAccessorySlot) {
            return;
        }

        ItemStack sourceStack = sourceSlot.getItem();
        if (!canFitAnyAccessorySlot(menu, sourceStack) && !canFitAnySpaceRingSlot(menu, sourceStack)) {
            return;
        }

        ItemStack original = sourceStack.copy();
        if (!moveToFirstValidAccessorySlot(menu, sourceStack) && !moveToSpaceRingSlot(menu, sourceStack)) {
            return;
        }

        if (sourceStack.isEmpty()) {
            sourceSlot.setByPlayer(ItemStack.EMPTY, original);
        } else {
            sourceSlot.setChanged();
        }

        if (sourceStack.getCount() == original.getCount()) {
            cir.setReturnValue(ItemStack.EMPTY);
            return;
        }

        sourceSlot.onTake(player, sourceStack);
        cir.setReturnValue(original);
    }

    private static boolean canFitAnyAccessorySlot(AbstractContainerMenu menu, ItemStack stack) {
        for (Slot slot : menu.slots) {
            if (slot instanceof InventoryAccessorySlot && slot.getItem().isEmpty() && slot.mayPlace(stack)) {
                return true;
            }
        }
        return false;
    }

    private static boolean canFitAnySpaceRingSlot(AbstractContainerMenu menu, ItemStack stack) {
        for (Slot slot : menu.slots) {
            if (slot instanceof InventorySpaceRingSlot && slot.mayPlace(stack)) {
                if (slot.getItem().isEmpty() || ItemStack.isSameItemSameComponents(slot.getItem(), stack)) {
                    return true;
                }
            }
        }
        return false;
    }

    private boolean moveToFirstValidAccessorySlot(AbstractContainerMenu menu, ItemStack stack) {
        AbstractContainerMenuAccessor accessor = (AbstractContainerMenuAccessor) this;
        for (Slot slot : menu.slots) {
            if (slot instanceof InventoryAccessorySlot && slot.getItem().isEmpty() && slot.mayPlace(stack)) {
                return accessor.yichederrpg$moveItemStackTo(stack, slot.index, slot.index + 1, false);
            }
        }
        return false;
    }

    private static boolean moveToSpaceRingSlot(AbstractContainerMenu menu, ItemStack stack) {
        boolean moved = false;
        for (Slot slot : menu.slots) {
            if (!(slot instanceof InventorySpaceRingSlot) || !slot.hasItem() || !slot.mayPlace(stack)) {
                continue;
            }
            ItemStack existing = slot.getItem();
            if (!ItemStack.isSameItemSameComponents(existing, stack)) {
                continue;
            }
            int limit = Math.min(slot.getMaxStackSize(stack), existing.getMaxStackSize());
            int room = limit - existing.getCount();
            if (room <= 0) {
                continue;
            }
            int movedCount = Math.min(room, stack.getCount());
            existing.grow(movedCount);
            stack.shrink(movedCount);
            slot.setChanged();
            moved = true;
            if (stack.isEmpty()) {
                return true;
            }
        }

        for (Slot slot : menu.slots) {
            if (!(slot instanceof InventorySpaceRingSlot) || slot.hasItem() || !slot.mayPlace(stack)) {
                continue;
            }
            int movedCount = Math.min(slot.getMaxStackSize(stack), stack.getCount());
            slot.set(stack.copyWithCount(movedCount));
            stack.shrink(movedCount);
            slot.setChanged();
            moved = true;
            if (stack.isEmpty()) {
                return true;
            }
        }
        return moved;
    }
}
