package com.yichede.yichederrpg.client.model;

import com.yichede.yichederrpg.YiCheDeRPG;
import com.yichede.yichederrpg.item.FirstJobArmorItem;
import com.yichede.yichederrpg.registry.ModItems;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.Model;
import net.minecraft.client.resources.model.EquipmentClientInfo;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.extensions.common.IClientItemExtensions;
import net.neoforged.neoforge.client.extensions.common.RegisterClientExtensionsEvent;

import java.util.HashMap;
import java.util.Map;

/** Slot-specific geometry using the original armor UVs, colors and equipment layers. */
@EventBusSubscriber(modid = YiCheDeRPG.MOD_ID, value = Dist.CLIENT)
public final class NamedArmorModels {
    private static final Map<String, Model<?>> MODELS = new HashMap<>();
    private NamedArmorModels() {}

    @SubscribeEvent
    public static void register(RegisterClientExtensionsEvent event) {
        MODELS.clear();
        IClientItemExtensions extension = new IClientItemExtensions() {
            @Override
            @SuppressWarnings("rawtypes")
            public Model getGenericArmorModel(ItemStack stack, EquipmentClientInfo.LayerType layer, Model original) {
                // Baby armor uses a different skeleton in 26.2. Preserve its native geometry.
                if (!(original instanceof HumanoidModel<?>) || layer == EquipmentClientInfo.LayerType.HUMANOID_BABY) return original;
                var equippable = stack.get(DataComponents.EQUIPPABLE);
                if (equippable == null) return original;
                String name = stack.getItem() instanceof FirstJobArmorItem armor ? armor.series().id()
                        : stack.is(ModItems.MYRIAD_SOVEREIGN_HELMET.get()) || stack.is(ModItems.MYRIAD_SOVEREIGN_CHESTPLATE.get())
                        || stack.is(ModItems.MYRIAD_SOVEREIGN_LEGGINGS.get()) || stack.is(ModItems.MYRIAD_SOVEREIGN_BOOTS.get())
                        ? "myriad_sovereign" : "training";
                EquipmentSlot slot = equippable.slot();
                return MODELS.computeIfAbsent(name + ":" + slot, key -> bake(name, slot));
            }
        };
        for (var item : ModItems.firstJobArmorItems()) event.registerItem(extension, item.get());
        event.registerItem(extension, ModItems.MYRIAD_SOVEREIGN_HELMET.get(), ModItems.MYRIAD_SOVEREIGN_CHESTPLATE.get(),
                ModItems.MYRIAD_SOVEREIGN_LEGGINGS.get(), ModItems.MYRIAD_SOVEREIGN_BOOTS.get(),
                ModItems.FIRST_JOB_TRAINING_HELMET.get(), ModItems.FIRST_JOB_TRAINING_CHESTPLATE.get(),
                ModItems.FIRST_JOB_TRAINING_LEGGINGS.get(), ModItems.FIRST_JOB_TRAINING_BOOTS.get());
    }

    private static Model<?> bake(String name, EquipmentSlot slot) {
        return NamedArmorGeometry.bake(name, slot);
    }
}
