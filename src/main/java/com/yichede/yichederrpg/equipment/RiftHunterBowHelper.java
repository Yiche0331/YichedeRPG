package com.yichede.yichederrpg.equipment;

import com.yichede.yichederrpg.api.RPGSystemAPI;
import com.yichede.yichederrpg.api.Rarity;
import com.yichede.yichederrpg.api.equipment.Affix;
import com.yichede.yichederrpg.api.equipment.AffixInstance;
import com.yichede.yichederrpg.api.equipment.EquipmentType;
import com.yichede.yichederrpg.api.equipment.IEquipmentAPI;
import com.yichede.yichederrpg.config.RPGConfig;
import com.yichede.yichederrpg.item.RiftHunterBowItem;
import com.yichede.yichederrpg.registry.ModDataComponents;
import com.yichede.yichederrpg.platform.RpgItemDataBridge;
import com.yichede.yichederrpg.registry.ModItems;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.Random;

public final class RiftHunterBowHelper {
    public static final String BOW_ID_TAG = "yichederrpg:rift_hunter_bow_id";
    public static final String PESTICIDE_AMMO_TAG = "yichederrpg:pesticide_ammo";
    public static final double FIXED_DRAW_SPEED_PERCENT = 35.0;

    private RiftHunterBowHelper() {
    }

    public static ItemStack createRandomBow(Random random, int equipmentLevel) {
        Variant[] variants = Variant.values();
        return createBow(variants[random.nextInt(variants.length)], random, EquipmentLevelHelper.clampLevel(equipmentLevel));
    }

    public static ItemStack createBow(Variant variant, Random random, int equipmentLevel) {
        ItemStack stack = new ItemStack(itemFor(variant));
        int clampedLevel = EquipmentLevelHelper.setLevel(stack, equipmentLevel);
        RpgItemDataBridge.set(stack, ModDataComponents.RARITY, Rarity.LEGENDARY.ordinal());
        RpgItemDataBridge.set(stack, ModDataComponents.IS_RPG_EQUIPMENT, true);
        EquipmentSetHelper.clearSet(stack);
        EquipmentProfileHelper.setProfile(stack, EquipmentProfile.SHOOTING_WEAPON);
        stack.set(DataComponents.CUSTOM_NAME, Component.translatable(variant.itemKey()).withStyle(ChatFormatting.GOLD));

        RPGSystemAPI.getEquipmentAPI().ifPresent(api -> {
            api.setRarity(stack, Rarity.LEGENDARY);
            addRandomLegendaryAffixes(api, stack, random, clampedLevel);
        });
        return stack;
    }

    public static ItemStack createBowBox(int equipmentLevel) {
        return new ItemStack(ModItems.RIFT_HUNTER_BOW_BOX.get());
    }

    public static Optional<Variant> getVariant(ItemStack stack) {
        if (stack.getItem() instanceof RiftHunterBowItem bowItem) {
            return Optional.of(bowItem.getVariant());
        }
        return Optional.empty();
    }

    public static Optional<Variant> getVariant(String id) {
        for (Variant variant : Variant.values()) {
            if (variant.id().equals(id)) {
                return Optional.of(variant);
            }
        }
        return Optional.empty();
    }

    private static Item itemFor(Variant variant) {
        return switch (variant) {
            case FROSTMOON_STRING -> ModItems.FROSTMOON_STRING_BOW.get();
            case THUNDERFEATHER -> ModItems.THUNDERFEATHER_BOW.get();
            case BLOODTHORN_NIGHT -> ModItems.BLOODTHORN_NIGHT_BOW.get();
            case VOID_DRAW -> ModItems.VOID_DRAW_BOW.get();
            case MIASMA_VINE -> ModItems.MIASMA_VINE_BOW.get();
            case DAWNSTAR_PIERCER -> ModItems.DAWNSTAR_PIERCER_BOW.get();
        };
    }

    private static void addRandomLegendaryAffixes(IEquipmentAPI api, ItemStack stack, Random random, int equipmentLevel) {
        api.clearAffixes(stack);
        EquipmentType type = api.getEquipmentType(stack);
        List<Affix> pool = new ArrayList<>(api.getAllAffixes().stream()
                .filter(affix -> affix.canApplyTo(stack, type, Rarity.LEGENDARY))
                .filter(affix -> equipmentLevel >= affix.getMinimumEquipLevel())
                .toList());
        Collections.shuffle(pool, random);

        int targetCount = 2 + random.nextInt(3);
        for (Affix affix : pool) {
            if (api.getAffixes(stack).size() >= targetCount) {
                break;
            }
            double bonusPercent = calculateBonusPercent(affix, equipmentLevel);
            api.addAffix(stack, AffixInstance.random(affix, equipmentLevel, bonusPercent));
        }
        api.setRarity(stack, Rarity.LEGENDARY);
    }

    private static double calculateBonusPercent(Affix affix, int equipmentLevel) {
        int baseLevel = Math.max(1, affix.getMinimumEquipLevel());
        int levelDelta = Math.max(0, equipmentLevel - baseLevel);
        return levelDelta * (RPGConfig.INSTANCE.bonusPercentPerEquipLevel.get() + affix.getExtraPercentPerLevel());
    }

    public enum Variant {
        FROSTMOON_STRING("frostmoon_string_bow"),
        THUNDERFEATHER("thunderfeather_bow"),
        BLOODTHORN_NIGHT("bloodthorn_night_bow"),
        VOID_DRAW("void_draw_bow"),
        MIASMA_VINE("miasma_vine_bow"),
        DAWNSTAR_PIERCER("dawnstar_piercer_bow");

        private final String id;

        Variant(String id) {
            this.id = id;
        }

        public String id() {
            return id;
        }

        public String itemKey() {
            return "item.yichederrpg." + id;
        }

        public String tooltipKey() {
            return "tooltip.yichederrpg.rift_hunter_bow." + id;
        }
    }
}
