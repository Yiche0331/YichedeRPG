package com.yichede.yichederrpg.menu;

import com.yichede.yichederrpg.registry.ModMenuTypes;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;

public class MaiLotteryMenu extends AbstractContainerMenu {
    public MaiLotteryMenu(int id, Inventory playerInventory) {
        super(ModMenuTypes.MAI_LOTTERY.get(), id);
    }

    @Override
    public boolean stillValid(Player player) {
        return true;
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        return ItemStack.EMPTY;
    }
}
