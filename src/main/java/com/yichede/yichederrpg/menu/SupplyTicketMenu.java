package com.yichede.yichederrpg.menu;

import com.yichede.yichederrpg.registry.ModMenuTypes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;

public class SupplyTicketMenu extends AbstractContainerMenu {
    public SupplyTicketMenu(int id, net.minecraft.world.entity.player.Inventory playerInventory) {
        super(ModMenuTypes.SUPPLY_TICKET.get(), id);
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
