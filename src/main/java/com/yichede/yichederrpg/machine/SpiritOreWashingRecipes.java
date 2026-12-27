package com.yichede.yichederrpg.machine;

import com.yichede.yichederrpg.item.SpiritStoneItem;
import com.yichede.yichederrpg.registry.ModBlocks;
import com.yichede.yichederrpg.registry.ModItems;
import com.yichede.yichederrpg.spiritvein.SpiritVeinTier;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public final class SpiritOreWashingRecipes {
    public static final int MODE_WATER = 0;
    public static final int MODE_SPIRIT_YIELD = 1;
    public static final int MODE_SPIRIT_PURITY = 2;
    private static final TagKey<Item> COAL_ORES = oreTag("coal");
    private static final TagKey<Item> COPPER_ORES = oreTag("copper");
    private static final TagKey<Item> IRON_ORES = oreTag("iron");
    private static final TagKey<Item> GOLD_ORES = oreTag("gold");
    private static final TagKey<Item> REDSTONE_ORES = oreTag("redstone");
    private static final TagKey<Item> LAPIS_ORES = oreTag("lapis");
    private static final TagKey<Item> DIAMOND_ORES = oreTag("diamond");
    private static final TagKey<Item> EMERALD_ORES = oreTag("emerald");
    private static final TagKey<Item> QUARTZ_ORES = oreTag("quartz");
    private static final TagKey<Item> NETHER_GOLD_ORES = oreTag("nether_gold");
    private static final TagKey<Item> ANCIENT_DEBRIS_ORES = oreTag("ancient_debris");

    private SpiritOreWashingRecipes() {
    }

    public static Optional<Recipe> find(ItemStack input) {
        if (input.is(ModBlocks.SPIRIT_STONE_ORE.asItem()) || input.is(ModBlocks.DEEPSLATE_SPIRIT_STONE_ORE.asItem())) {
            return Optional.of(new Recipe(Kind.SPIRIT, 240, 1));
        }
        if (input.is(Items.ANCIENT_DEBRIS) || input.is(ANCIENT_DEBRIS_ORES)) return Optional.of(new Recipe(Kind.ANCIENT_DEBRIS, 600, 1));
        if (input.is(Items.COAL_ORE) || input.is(Items.DEEPSLATE_COAL_ORE) || input.is(COAL_ORES)) return ordinary(Items.COAL, 1);
        if (input.is(Items.COPPER_ORE) || input.is(Items.DEEPSLATE_COPPER_ORE) || input.is(COPPER_ORES)) return ordinary(Items.RAW_COPPER, 2);
        if (input.is(Items.IRON_ORE) || input.is(Items.DEEPSLATE_IRON_ORE) || input.is(IRON_ORES)) return ordinary(Items.RAW_IRON, 1);
        if (input.is(Items.NETHER_GOLD_ORE) || input.is(NETHER_GOLD_ORES)) return ordinary(Items.GOLD_NUGGET, 2);
        if (input.is(Items.GOLD_ORE) || input.is(Items.DEEPSLATE_GOLD_ORE) || input.is(GOLD_ORES)) return ordinary(Items.RAW_GOLD, 1);
        if (input.is(Items.REDSTONE_ORE) || input.is(Items.DEEPSLATE_REDSTONE_ORE) || input.is(REDSTONE_ORES)) return ordinary(Items.REDSTONE, 4);
        if (input.is(Items.LAPIS_ORE) || input.is(Items.DEEPSLATE_LAPIS_ORE) || input.is(LAPIS_ORES)) return ordinary(Items.LAPIS_LAZULI, 4);
        if (input.is(Items.DIAMOND_ORE) || input.is(Items.DEEPSLATE_DIAMOND_ORE) || input.is(DIAMOND_ORES)) return ordinary(Items.DIAMOND, 1);
        if (input.is(Items.EMERALD_ORE) || input.is(Items.DEEPSLATE_EMERALD_ORE) || input.is(EMERALD_ORES)) return ordinary(Items.EMERALD, 1);
        if (input.is(Items.NETHER_QUARTZ_ORE) || input.is(QUARTZ_ORES)) return ordinary(Items.QUARTZ, 1);
        return Optional.empty();
    }

    private static TagKey<Item> oreTag(String material) {
        return ItemTags.create(Identifier.fromNamespaceAndPath("c", "ores/" + material));
    }

    private static Optional<Recipe> ordinary(net.minecraft.world.item.Item output, int count) {
        return Optional.of(new Recipe(Kind.ORDINARY, 200, count, output));
    }

    public record Recipe(Kind kind, int baseTicks, int baseCount, net.minecraft.world.item.Item output) {
        Recipe(Kind kind, int baseTicks, int baseCount) {
            this(kind, baseTicks, baseCount, Items.AIR);
        }

        public int ticks(int mode) {
            if (kind == Kind.ANCIENT_DEBRIS) {
                return mode == MODE_SPIRIT_PURITY ? 900 : 600;
            }
            return mode == MODE_SPIRIT_PURITY ? baseTicks + 100 : baseTicks;
        }

        public int fluidCost(int mode) {
            if (kind == Kind.ANCIENT_DEBRIS) {
                return mode == MODE_SPIRIT_PURITY ? 6000 : mode == MODE_SPIRIT_YIELD ? 4000 : Integer.MAX_VALUE;
            }
            return mode == MODE_SPIRIT_PURITY ? 1500 : 1000;
        }

        public boolean supportsMode(int mode) {
            return kind != Kind.ANCIENT_DEBRIS || mode != MODE_WATER;
        }

        public List<ItemStack> roll(RandomSource random, int mode) {
            List<ItemStack> result = new ArrayList<>();
            if (kind == Kind.SPIRIT) {
                result.add(new ItemStack(SpiritStoneItem.itemForTier(rollTier(random, mode)).get()));
                result.add(new ItemStack(ModItems.STONE_DUST.get(), 1 + random.nextInt(2)));
                return result;
            }
            if (kind == Kind.ANCIENT_DEBRIS) {
                int scrap = 2;
                double bonusChance = mode == MODE_SPIRIT_PURITY ? 0.70D : 0.40D;
                if (random.nextDouble() < bonusChance) scrap++;
                result.add(new ItemStack(Items.NETHERITE_SCRAP, scrap));
                if (mode == MODE_SPIRIT_PURITY) result.add(new ItemStack(Items.GOLD_NUGGET, 2 + random.nextInt(3)));
                return result;
            }

            int count = baseCount;
            if (mode == MODE_SPIRIT_YIELD) count++;
            if (mode == MODE_SPIRIT_PURITY) count += 1 + random.nextInt(2);
            result.add(new ItemStack(output, count));
            result.add(new ItemStack(ModItems.STONE_DUST.get(), 1 + random.nextInt(3)));
            return result;
        }

        private SpiritVeinTier rollTier(RandomSource random, int mode) {
            double roll = random.nextDouble();
            if (mode == MODE_SPIRIT_PURITY) {
                if (roll < 0.02D) return SpiritVeinTier.HEAVENLY;
                if (roll < 0.08D) return SpiritVeinTier.PEAK;
                if (roll < 0.18D) return SpiritVeinTier.HIGH;
                if (roll < 0.50D) return SpiritVeinTier.MID;
                return SpiritVeinTier.LOW;
            }
            if (roll < 0.01D) return SpiritVeinTier.HEAVENLY;
            if (roll < 0.04D) return SpiritVeinTier.PEAK;
            if (roll < 0.09D) return SpiritVeinTier.HIGH;
            if (roll < 0.39D) return SpiritVeinTier.MID;
            return SpiritVeinTier.LOW;
        }
    }

    public enum Kind {
        SPIRIT,
        ORDINARY,
        ANCIENT_DEBRIS
    }
}
