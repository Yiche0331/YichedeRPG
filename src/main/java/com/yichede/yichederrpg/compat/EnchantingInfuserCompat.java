package com.yichede.yichederrpg.compat;

import it.unimi.dsi.fastutil.objects.Object2IntMap;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.ItemEnchantments;

import java.util.ArrayList;
import java.util.List;

public final class EnchantingInfuserCompat {

    private EnchantingInfuserCompat() {
    }

    public static MaterialCost costForLevel(int level) {
        return costFor(level, level);
    }

    public static MaterialCost costFor(int materialTier, int addedLevels) {
        int safeAddedLevels = Math.max(1, addedLevels);
        int multiplier = multiplier(materialTier);
        return discount(new MaterialCost(3 * multiplier, 2 * multiplier, multiplier, safeAddedLevels * 5));
    }

    public static MaterialCost costForLevel(int level, boolean singleLevelEnchantment) {
        int materialTier = singleLevelEnchantment ? Math.max(3, level) : level;
        return costFor(materialTier, level);
    }

    public static CostBasis costBasis(ItemEnchantments selected, ItemEnchantments original) {
        int addedLevels = 0;
        boolean hasSingleLevelAdded = false;
        for (Object2IntMap.Entry<Holder<Enchantment>> entry : selected.entrySet()) {
            int selectedLevel = entry.getIntValue();
            int originalLevel = original.getLevel(entry.getKey());
            if (selectedLevel > originalLevel) {
                addedLevels += selectedLevel - originalLevel;
                if (entry.getKey().value().getMaxLevel() == 1) {
                    hasSingleLevelAdded = true;
                }
            }
        }
        int safeAddedLevels = Math.max(1, addedLevels);
        int materialTier = hasSingleLevelAdded ? Math.max(3, safeAddedLevels) : safeAddedLevels;
        return new CostBasis(materialTier, safeAddedLevels, addedLevels > 0, hasSingleLevelAdded);
    }

    public static MaterialCost costFor(CostBasis basis) {
        return costFor(basis.materialTier(), basis.addedLevels());
    }

    public static MaterialCost costForLevelLegacy(int level) {
        int multiplier = multiplier(level);
        int addedLevels = Math.max(1, level);
        return discount(new MaterialCost(3 * multiplier, 2 * multiplier, multiplier, addedLevels * 5));
    }

    public static boolean hasMaterials(Player player, MaterialCost cost) {
        return count(player, Items.IRON_INGOT) >= cost.iron()
                && count(player, Items.GOLD_INGOT) >= cost.gold()
                && count(player, Items.DIAMOND) >= cost.diamond()
                && count(player, Items.LAPIS_LAZULI) >= cost.lapis();
    }

    public static void consumeMaterials(Player player, MaterialCost cost) {
        take(player, Items.IRON_INGOT, cost.iron());
        take(player, Items.GOLD_INGOT, cost.gold());
        take(player, Items.DIAMOND, cost.diamond());
        take(player, Items.LAPIS_LAZULI, cost.lapis());
    }

    public static Component describeCost(MaterialCost cost) {
        return Component.literal("鐵錠 x" + cost.iron()
                + "、金錠 x" + cost.gold()
                + "、鑽石 x" + cost.diamond()
                + "、青金石 x" + cost.lapis());
    }

    public static List<Component> describeOwned(Player player, MaterialCost cost) {
        List<Component> lines = new ArrayList<>();
        lines.add(ownedLine(Items.IRON_INGOT, cost.iron(), count(player, Items.IRON_INGOT)));
        lines.add(ownedLine(Items.GOLD_INGOT, cost.gold(), count(player, Items.GOLD_INGOT)));
        lines.add(ownedLine(Items.DIAMOND, cost.diamond(), count(player, Items.DIAMOND)));
        lines.add(ownedLine(Items.LAPIS_LAZULI, cost.lapis(), count(player, Items.LAPIS_LAZULI)));
        return lines;
    }

    private static Component ownedLine(Item item, int required, int owned) {
        return Component.empty()
                .append(Component.translatable(item.getDescriptionId()))
                .append(Component.literal(" x" + required + "（持有：" + owned + "）"));
    }

    private static int multiplier(int level) {
        int safeLevel = Math.max(1, Math.min(level, 10));
        return 1 << (safeLevel - 1);
    }

    private static MaterialCost discount(MaterialCost cost) {
        return new MaterialCost(
                discounted(cost.iron()),
                discounted(cost.gold()),
                discounted(cost.diamond()),
                discounted(cost.lapis())
        );
    }

    private static int discounted(int amount) {
        return Math.max(1, (int) Math.ceil(amount * 0.3D));
    }

    private static int count(Player player, Item item) {
        int count = 0;
        for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
            ItemStack stack = player.getInventory().getItem(i);
            if (!stack.isEmpty() && stack.is(item)) {
                count += stack.getCount();
            }
        }
        return count;
    }

    private static void take(Player player, Item item, int amount) {
        int remaining = amount;
        for (int i = 0; i < player.getInventory().getContainerSize() && remaining > 0; i++) {
            ItemStack stack = player.getInventory().getItem(i);
            if (!stack.isEmpty() && stack.is(item)) {
                int taken = Math.min(stack.getCount(), remaining);
                stack.shrink(taken);
                remaining -= taken;
            }
        }
    }

    public record MaterialCost(int iron, int gold, int diamond, int lapis) {
    }

    public record CostBasis(int materialTier, int addedLevels, boolean hasAnyChange, boolean hasSingleLevelAdded) {
    }
}
