package com.yichede.yichederrpg.accessory;

import net.minecraft.resources.Identifier;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import com.yichede.yichederrpg.item.LightCharmItem;

import java.util.List;

public class AccessoryTags {

    private static final List<TagKey<Item>> RING_TAGS = List.of(
        ItemTags.create(Identifier.parse("yichederrpg:accessory_ring")),
        ItemTags.create(Identifier.parse("c:rings")),
        ItemTags.create(Identifier.parse("curios:ring")),
        ItemTags.create(Identifier.parse("trinkets:ring"))
    );

    private static final List<TagKey<Item>> NECKLACE_TAGS = List.of(
        ItemTags.create(Identifier.parse("yichederrpg:accessory_necklace")),
        ItemTags.create(Identifier.parse("c:necklaces")),
        ItemTags.create(Identifier.parse("curios:necklace")),
        ItemTags.create(Identifier.parse("trinkets:necklace")),
        ItemTags.create(Identifier.parse("trinkets:charm"))
    );

    public static boolean isLanternItem(ItemStack stack) {
        if (stack.isEmpty()) return false;
        return stack.getItem() instanceof LightCharmItem;
    }

    public static boolean isNecklaceItem(ItemStack stack) {
        if (stack.isEmpty()) return false;
        return matchesAnyTag(stack, NECKLACE_TAGS);
    }

    public static boolean isRingItem(ItemStack stack) {
        if (stack.isEmpty()) return false;
        return matchesAnyTag(stack, RING_TAGS);
    }

    private static boolean matchesAnyTag(ItemStack stack, List<TagKey<Item>> tags) {
        for (TagKey<Item> tag : tags) {
            if (stack.is(tag)) {
                return true;
            }
        }
        return false;
    }

}
