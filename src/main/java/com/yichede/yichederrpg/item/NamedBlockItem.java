package com.yichede.yichederrpg.item;

import net.minecraft.network.chat.Component;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;

@SuppressWarnings({"null", "MissingNullability"})
public class NamedBlockItem extends BlockItem {
    private final String displayName;

    public NamedBlockItem(Block block, String displayName, Properties properties) {
        super(block, properties);
        this.displayName = displayName;
    }

    @Override
    public Component getName(ItemStack stack) {
        return Component.literal(displayName);
    }
}
