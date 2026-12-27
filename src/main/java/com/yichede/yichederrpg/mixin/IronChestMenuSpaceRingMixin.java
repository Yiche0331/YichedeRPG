package com.yichede.yichederrpg.mixin;

import com.yichede.yichederrpg.accessory.InventorySpaceRingSlot;
import com.yichede.yichederrpg.accessory.SpaceRingMenuSlots;
import com.yichede.yichederrpg.network.packet.SyncAccessoriesPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.lang.reflect.Field;

@Mixin(targets = "com.progwml6.ironchest.common.inventory.IronChestMenu", remap = false)
public abstract class IronChestMenuSpaceRingMixin {
    private static final int FALLBACK_PANEL_START_X = 256;
    private static final int PANEL_GAP = 8;

    @Unique
    private static Field yichederrpg$ironChestXSizeField;

    @Unique
    private static Field yichederrpg$ironChestSizeField;

    @Inject(
            method = "<init>(Lnet/minecraft/world/inventory/MenuType;ILnet/minecraft/world/entity/player/Inventory;Lnet/minecraft/world/Container;Lcom/progwml6/ironchest/common/block/IronChestsTypes;)V",
            at = @At("TAIL")
    )
    private void yichederrpg$addSpaceRingSlots(MenuType<?> type,
                                               int containerId,
                                               Inventory inventory,
                                               Container container,
                                               @Coerce Object chestType,
                                               CallbackInfo ci) {
        if (inventory.player instanceof ServerPlayer serverPlayer) {
            SyncAccessoriesPacket.sync(serverPlayer);
        }

        AbstractContainerMenuAccessor accessor = (AbstractContainerMenuAccessor) this;
        int startX = yichederrpg$spaceRingStartX(chestType);
        for (Slot slot : SpaceRingMenuSlots.create(inventory.player, startX, 18)) {
            accessor.yichederrpg$addSlot(slot);
        }
    }

    @Inject(method = "quickMoveStack", at = @At("HEAD"), cancellable = true)
    private void yichederrpg$quickMoveWithoutSpaceRing(Player player, int index,
                                                       CallbackInfoReturnable<ItemStack> cir) {
        AbstractContainerMenu menu = (AbstractContainerMenu) (Object) this;
        if (index < 0 || index >= menu.slots.size()) {
            cir.setReturnValue(ItemStack.EMPTY);
            return;
        }

        int spaceRingStart = yichederrpg$firstSpaceRingSlot(menu);
        if (spaceRingStart < 0) {
            return;
        }

        Slot slot = menu.slots.get(index);
        if (slot instanceof InventorySpaceRingSlot || !slot.hasItem()) {
            cir.setReturnValue(ItemStack.EMPTY);
            return;
        }

        int chestSize = yichederrpg$chestSlotCount();
        if (chestSize <= 0 || chestSize >= spaceRingStart) {
            return;
        }

        ItemStack stack = slot.getItem();
        ItemStack original = stack.copy();
        AbstractContainerMenuAccessor accessor = (AbstractContainerMenuAccessor) this;
        boolean moved = index < chestSize
                ? accessor.yichederrpg$moveItemStackTo(stack, chestSize, spaceRingStart, true)
                : accessor.yichederrpg$moveItemStackTo(stack, 0, chestSize, false);

        if (!moved) {
            cir.setReturnValue(ItemStack.EMPTY);
            return;
        }
        if (stack.isEmpty()) {
            slot.setByPlayer(ItemStack.EMPTY);
        } else {
            slot.setChanged();
        }
        if (stack.getCount() == original.getCount()) {
            cir.setReturnValue(ItemStack.EMPTY);
            return;
        }

        slot.onTake(player, stack);
        cir.setReturnValue(original);
    }

    @Unique
    private static int yichederrpg$spaceRingStartX(Object chestType) {
        int xSize = yichederrpg$intField(chestType, "xSize", true);
        if (xSize <= 0) {
            return FALLBACK_PANEL_START_X;
        }
        return xSize + PANEL_GAP;
    }

    @Unique
    private int yichederrpg$chestSlotCount() {
        try {
            Field chestTypeField = this.getClass().getDeclaredField("chestType");
            chestTypeField.setAccessible(true);
            Object chestType = chestTypeField.get(this);
            return yichederrpg$intField(chestType, "size", false);
        } catch (ReflectiveOperationException ignored) {
            return -1;
        }
    }

    @Unique
    private static int yichederrpg$intField(Object owner, String fieldName, boolean xSizeField) {
        if (owner == null) {
            return -1;
        }
        try {
            Field field = xSizeField ? yichederrpg$ironChestXSizeField : yichederrpg$ironChestSizeField;
            if (field == null) {
                field = owner.getClass().getField(fieldName);
                field.setAccessible(true);
                if (xSizeField) {
                    yichederrpg$ironChestXSizeField = field;
                } else {
                    yichederrpg$ironChestSizeField = field;
                }
            }
            return field.getInt(owner);
        } catch (ReflectiveOperationException ignored) {
            return -1;
        }
    }

    @Unique
    private static int yichederrpg$firstSpaceRingSlot(AbstractContainerMenu menu) {
        for (int i = 0; i < menu.slots.size(); i++) {
            if (menu.slots.get(i) instanceof InventorySpaceRingSlot) {
                return i;
            }
        }
        return -1;
    }
}
