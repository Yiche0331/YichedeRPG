package com.yichede.yichederrpg.accessory;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.NonNullList;
import net.minecraft.world.item.ItemStack;

public class AccessoryContainer {

    public static final int SLOT_LANTERN = 0;
    public static final int SLOT_NECKLACE = 1;
    public static final int SLOT_RING = 2;
    public static final int SLOT_COUNT = 3;
    public static final String[] SLOT_NAMES = {"lantern", "necklace", "ring"};

    public static final MapCodec<AccessoryContainer> CODEC = RecordCodecBuilder.mapCodec(instance ->
            instance.group(
                    ItemStack.OPTIONAL_CODEC.fieldOf("lantern").forGetter(c -> c.items.get(SLOT_LANTERN)),
                    ItemStack.OPTIONAL_CODEC.fieldOf("necklace").forGetter(c -> c.items.get(SLOT_NECKLACE)),
                    ItemStack.OPTIONAL_CODEC.fieldOf("ring").forGetter(c -> c.items.get(SLOT_RING))
            ).apply(instance, (lantern, necklace, ring) -> {
                AccessoryContainer container = new AccessoryContainer();
                container.items.set(SLOT_LANTERN, lantern);
                container.items.set(SLOT_NECKLACE, necklace);
                container.items.set(SLOT_RING, ring);
                return container;
            })
    );

    private final NonNullList<ItemStack> items;

    public AccessoryContainer() {
        this.items = NonNullList.withSize(SLOT_COUNT, ItemStack.EMPTY);
    }

    public ItemStack getItem(int slot) {
        if (slot < 0 || slot >= SLOT_COUNT) {
            return ItemStack.EMPTY;
        }
        return items.get(slot);
    }

    public void setItem(int slot, ItemStack stack) {
        if (slot >= 0 && slot < SLOT_COUNT) {
            items.set(slot, stack);
        }
    }

    public static boolean isValidForSlot(int slot, ItemStack stack) {
        if (stack.isEmpty()) {
            return true;
        }
        return switch (slot) {
            case SLOT_LANTERN -> AccessoryTags.isLanternItem(stack);
            case SLOT_NECKLACE -> AccessoryTags.isNecklaceItem(stack);
            case SLOT_RING -> AccessoryTags.isRingItem(stack);
            default -> false;
        };
    }

    public NonNullList<ItemStack> getItems() {
        return items;
    }
}
