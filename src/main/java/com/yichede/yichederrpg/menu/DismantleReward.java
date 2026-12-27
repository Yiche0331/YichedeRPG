package com.yichede.yichederrpg.menu;

import com.yichede.yichederrpg.api.Rarity;
import com.yichede.yichederrpg.equipment.EquipmentLevelHelper;
import com.yichede.yichederrpg.registry.ModDataComponents;
import com.yichede.yichederrpg.platform.RpgItemDataBridge;
import com.yichede.yichederrpg.platform.RpgRegistryBridge;
import com.yichede.yichederrpg.registry.ModItems;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.ArrayList;
import java.util.List;

public record DismantleReward(List<ItemStack> guaranteedRewards, List<ChanceReward> chanceRewards, double failureChance) {

    public record ChanceReward(ItemStack stack, double chance) {
    }

    public static DismantleReward preview(ItemStack equipment) {
        int rarityIndex = RpgItemDataBridge.getOrDefault(equipment, ModDataComponents.RARITY, Rarity.COMMON.ordinal());
        Rarity rarity = Rarity.fromIndex(rarityIndex);
        int equipmentLevel = EquipmentLevelHelper.getTotalGrowthLevel(equipment);
        int refineLevel = RpgItemDataBridge.getOrDefault(equipment, ModDataComponents.REFINE_LEVEL, 0);
        int affixCount = RpgItemDataBridge.getOrDefault(equipment, ModDataComponents.AFFIXES, List.of()).size();

        int stoneCount = Math.clamp(1 + equipmentLevel / 40 + refineLevel / 8 + affixCount / 3, 1, 6);
        int repairCount = Math.clamp(1 + refineLevel / 10 + rarity.ordinal() / 3, 1, 4);
        double failureChance = Math.max(0.17, 0.25 - rarity.ordinal() * 0.02);

        List<ItemStack> rewards = new ArrayList<>();
        List<ChanceReward> chanceRewards = new ArrayList<>();
        addRefineStoneRewards(rewards, chanceRewards, equipmentLevel, stoneCount);
        rewards.add(new ItemStack(ModItems.REPAIR_STONE.get(), repairCount));

        Item material = materialFor(equipment);
        if (material != Items.AIR) {
            rewards.add(new ItemStack(material, 1));
        }

        return new DismantleReward(rewards, chanceRewards, failureChance);
    }

    private static void addRefineStoneRewards(List<ItemStack> rewards, List<ChanceReward> chanceRewards,
            int equipmentLevel, int stoneCount) {
        int band = equipmentLevel >= 90 ? 3 : equipmentLevel >= 60 ? 2 : equipmentLevel >= 30 ? 1 : 0;

        switch (band) {
            case 0 -> {
                addReward(rewards, refineStoneForTier(0), stoneCount);
            }
            case 1 -> {
                addReward(rewards, refineStoneForTier(1), stoneCount);
                addChanceReward(chanceRewards, refineStoneForTier(0), 1, 0.35);
            }
            case 2 -> {
                addReward(rewards, refineStoneForTier(2), stoneCount);
                addChanceReward(chanceRewards, refineStoneForTier(1), 1, 0.35);
            }
            default -> {
                addReward(rewards, refineStoneForTier(1), stoneCount);
                addChanceReward(chanceRewards, refineStoneForTier(2), 1, 0.18);
                addChanceReward(chanceRewards, refineStoneForTier(3), 1, 0.04);
            }
        }
    }

    private static Item refineStoneForTier(int tier) {
        return switch (tier) {
            case 0 -> ModItems.REFINE_STONE_NORMAL.get();
            case 1 -> ModItems.REFINE_STONE_ADVANCED.get();
            case 2 -> ModItems.REFINE_STONE_PREMIUM.get();
            default -> ModItems.REFINE_STONE_LEGENDARY.get();
        };
    }

    private static void addReward(List<ItemStack> rewards, Item item, int count) {
        if (count <= 0) {
            return;
        }
        rewards.add(new ItemStack(item, count));
    }

    private static void addChanceReward(List<ChanceReward> rewards, Item item, int count, double chance) {
        if (count <= 0 || chance <= 0.0) {
            return;
        }
        rewards.add(new ChanceReward(new ItemStack(item, count), chance));
    }

    private static Item materialFor(ItemStack equipment) {
        Identifier itemId = RpgRegistryBridge.itemId(equipment.getItem());
        String path = itemId == null ? "" : itemId.getPath();
        if (path.contains("netherite")) {
            return Items.NETHERITE_SCRAP;
        }
        if (path.contains("diamond")) {
            return Items.DIAMOND;
        }
        if (path.contains("golden") || path.contains("gold_")) {
            return Items.GOLD_INGOT;
        }
        if (path.contains("iron") || path.contains("chainmail")) {
            return Items.IRON_INGOT;
        }
        if (path.contains("leather")) {
            return Items.LEATHER;
        }
        if (path.contains("stone")) {
            return Items.COBBLESTONE;
        }
        if (path.contains("wooden")) {
            return Items.STICK;
        }
        return Items.AIR;
    }
}
