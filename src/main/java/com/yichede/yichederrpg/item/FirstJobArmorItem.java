package com.yichede.yichederrpg.item;

import com.yichede.yichederrpg.equipment.EquipmentSetHelper;
import com.yichede.yichederrpg.equipment.FirstJobArmorSeries;
import com.yichede.yichederrpg.job.PlayerClass;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.equipment.ArmorMaterial;
import net.minecraft.world.item.equipment.ArmorType;

@SuppressWarnings({"null", "MissingNullability"})
public class FirstJobArmorItem extends Item {
    private final FirstJobArmorSeries series;
    private final ArmorType armorType;

    public FirstJobArmorItem(ArmorMaterial material, FirstJobArmorSeries series, ArmorType armorType, int durability, Properties properties) {
        super(properties.humanoidArmor(material, armorType).durability(durability));
        this.series = series;
        this.armorType = armorType;
    }

    @Override
    public Component getName(ItemStack stack) {
        return Component.translatable("item.yichederrpg.first_job_armor",
                Component.translatable(series.translationKey()),
                Component.translatable(series.partTranslationKey(armorType)));
    }

    public FirstJobArmorSeries series() {
        return series;
    }

    public ArmorType armorType() {
        return armorType;
    }

    public PlayerClass requiredClass() {
        return series.playerClass();
    }

    public EquipmentSetHelper.SetMaterial setMaterial() {
        return series.setMaterial();
    }
}
