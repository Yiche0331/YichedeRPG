package com.yichede.yichederrpg.registry;

import com.yichede.yichederrpg.YiCheDeRPG;
import com.yichede.yichederrpg.equipment.EquipmentSetHelper;
import com.yichede.yichederrpg.equipment.FirstJobArmorSeries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.equipment.ArmorMaterial;
import net.minecraft.world.item.equipment.ArmorType;
import net.minecraft.world.item.equipment.EquipmentAsset;
import net.minecraft.world.item.equipment.EquipmentAssets;

import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.Map;

public class ModArmorMaterials {
    private static final ArmorMaterial WORLD_BOSS_MATERIAL = new ArmorMaterial(
            40,
            defense(4, 9, 7, 4, 12),
            18,
            SoundEvents.ARMOR_EQUIP_NETHERITE,
            4.0F,
            0.12F,
            ItemTags.REPAIRS_NETHERITE_ARMOR,
            ResourceKey.create(EquipmentAssets.ROOT_ID,
                    Identifier.fromNamespaceAndPath(YiCheDeRPG.MOD_ID, "world_boss_myriad"))
    );

    private static final Map<FirstJobArmorSeries, ArmorMaterial> FIRST_JOB_MATERIALS =
            registerFirstJobMaterials();

    public static ArmorMaterial firstJobMaterial(FirstJobArmorSeries series) {
        return FIRST_JOB_MATERIALS.get(series);
    }

    public static ArmorMaterial worldBossMaterial() {
        return WORLD_BOSS_MATERIAL;
    }

    private static Map<FirstJobArmorSeries, ArmorMaterial> registerFirstJobMaterials() {
        Map<FirstJobArmorSeries, ArmorMaterial> materials = new LinkedHashMap<>();
        for (FirstJobArmorSeries series : FirstJobArmorSeries.values()) {
            materials.put(series, createFirstJobMaterial(series));
        }
        return Map.copyOf(materials);
    }

    private static ArmorMaterial createFirstJobMaterial(FirstJobArmorSeries series) {
        MaterialProfile profile = profile(series.setMaterial());
        return new ArmorMaterial(
                profile.durability(),
                profile.defense(),
                profile.enchantmentValue(),
                profile.equipSound(),
                profile.toughness(),
                profile.knockbackResistance(),
                profile.repairIngredient(),
                equipmentAsset(series)
        );
    }

    private static MaterialProfile profile(EquipmentSetHelper.SetMaterial material) {
        return switch (material) {
            case DIAMOND -> new MaterialProfile(33, defense(3, 8, 6, 3, 11), 10,
                    SoundEvents.ARMOR_EQUIP_DIAMOND, ItemTags.REPAIRS_DIAMOND_ARMOR, 2.0F, 0.0F);
            case NETHERITE -> new MaterialProfile(37, defense(3, 8, 6, 3, 11), 15,
                    SoundEvents.ARMOR_EQUIP_NETHERITE, ItemTags.REPAIRS_NETHERITE_ARMOR, 3.0F, 0.1F);
            case GOLDEN -> new MaterialProfile(7, defense(2, 5, 3, 1, 7), 25,
                    SoundEvents.ARMOR_EQUIP_GOLD, ItemTags.REPAIRS_GOLD_ARMOR, 0.0F, 0.0F);
            case LEATHER -> new MaterialProfile(5, defense(1, 3, 2, 1, 3), 15,
                    SoundEvents.ARMOR_EQUIP_LEATHER, ItemTags.REPAIRS_LEATHER_ARMOR, 0.0F, 0.0F);
            case CHAINMAIL -> new MaterialProfile(15, defense(2, 5, 4, 1, 4), 12,
                    SoundEvents.ARMOR_EQUIP_CHAIN, ItemTags.REPAIRS_CHAIN_ARMOR, 0.0F, 0.0F);
            default -> new MaterialProfile(15, defense(2, 6, 5, 2, 5), 9,
                    SoundEvents.ARMOR_EQUIP_IRON, ItemTags.REPAIRS_IRON_ARMOR, 0.0F, 0.0F);
        };
    }

    private static ResourceKey<EquipmentAsset> equipmentAsset(FirstJobArmorSeries series) {
        return ResourceKey.create(EquipmentAssets.ROOT_ID,
                Identifier.fromNamespaceAndPath(YiCheDeRPG.MOD_ID, series.itemIdPrefix()));
    }

    private static EnumMap<ArmorType, Integer> defense(int helmet, int chestplate, int leggings, int boots, int body) {
        EnumMap<ArmorType, Integer> values = new EnumMap<>(ArmorType.class);
        values.put(ArmorType.HELMET, helmet);
        values.put(ArmorType.CHESTPLATE, chestplate);
        values.put(ArmorType.LEGGINGS, leggings);
        values.put(ArmorType.BOOTS, boots);
        values.put(ArmorType.BODY, body);
        return values;
    }

    private record MaterialProfile(
            int durability,
            EnumMap<ArmorType, Integer> defense,
            int enchantmentValue,
            net.minecraft.core.Holder<SoundEvent> equipSound,
            TagKey<Item> repairIngredient,
            float toughness,
            float knockbackResistance
    ) {
    }
}
