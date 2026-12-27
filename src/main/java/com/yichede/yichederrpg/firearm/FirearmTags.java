package com.yichede.yichederrpg.firearm;

import com.yichede.yichederrpg.YiCheDeRPG;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;

public final class FirearmTags {
    public static final TagKey<Item> FIREARMS = ItemTags.create(id("firearms"));
    public static final TagKey<Item> FIREARM_AMMO = ItemTags.create(id("firearm_ammo"));

    private FirearmTags() {
    }

    private static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath(YiCheDeRPG.MOD_ID, path);
    }
}
