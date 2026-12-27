package com.yichede.yichederrpg.item;

import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

@SuppressWarnings({"null", "MissingNullability"})
public class NamedItem extends Item {
    private final String displayName;

    public NamedItem(String displayName, Properties properties) {
        super(properties);
        this.displayName = displayName;
    }

    @Override
    public Component getName(ItemStack stack) {
        return Component.literal(displayName);
    }
}
