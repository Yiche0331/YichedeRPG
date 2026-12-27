package com.yichede.yichederrpg.storage;

import com.yichede.yichederrpg.firearm.registry.FirearmItems;
import com.yichede.yichederrpg.registry.ModItems;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.alchemy.Potions;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.function.Predicate;
import java.util.function.Supplier;

public final class PsynergyCompressionRecipes {
    private static final List<Recipe> RECIPES = List.of(
            template("qiankun_imprint_template", ModItems.QIANKUN_IMPRINT_TEMPLATE, 100,
                    i(Items.CLAY_BALL, 4), i(Items.PAPER, 2), i(ModItems.SPIRIT_STONE_POWDER, 4), i(Items.LAPIS_LAZULI, 2)),
            template("qiankun_spirit_imprint_template", ModItems.QIANKUN_SPIRIT_IMPRINT_TEMPLATE, 120,
                    i(Items.CLAY_BALL, 4), i(Items.PAPER, 2), i(ModItems.SPIRIT_STONE_POWDER, 8), i(Items.AMETHYST_SHARD, 4)),
            template("qiankun_mystic_imprint_template", ModItems.QIANKUN_MYSTIC_IMPRINT_TEMPLATE, 140,
                    i(Items.CLAY_BALL, 4), i(Items.PAPER, 2), i(ModItems.SPIRIT_STONE_POWDER, 12), i(Items.DIAMOND, 1)),
            template("xumi_core_template", ModItems.XUMI_CORE_TEMPLATE, 160,
                    i(Items.CLAY_BALL, 6), i(Items.PAPER, 2), i(ModItems.SPIRIT_STONE_POWDER, 16), i(Items.ENDER_PEARL, 2)),
            template("xumi_spirit_core_template", ModItems.XUMI_SPIRIT_CORE_TEMPLATE, 180,
                    i(Items.CLAY_BALL, 6), i(Items.PAPER, 2), i(ModItems.SPIRIT_STONE_POWDER, 24), i(Items.ENDER_EYE, 1)),
            template("xumi_mystic_core_template", ModItems.XUMI_MYSTIC_CORE_TEMPLATE, 200,
                    i(Items.CLAY_BALL, 8), i(Items.PAPER, 2), i(ModItems.SPIRIT_STONE_POWDER, 32),
                    i(Items.ENDER_EYE, 2), i(Items.AMETHYST_SHARD, 8)),
            template("jiezi_true_core_template", ModItems.JIEZI_TRUE_CORE_TEMPLATE, 240,
                    i(Items.CLAY_BALL, 8), i(Items.PAPER, 2), i(ModItems.SPIRIT_STONE_POWDER, 48),
                    i(Items.ENDER_EYE, 4), i(Items.NETHERITE_INGOT, 1)),
            template("psynergy_teleport_core_template", ModItems.PSYNERGY_TELEPORT_CORE_TEMPLATE, 180,
                    i(Items.CLAY_BALL, 6), i(Items.PAPER, 2), i(ModItems.SPIRIT_STONE_POWDER, 16),
                    i(Items.AMETHYST_SHARD, 4), i(Items.ENDER_PEARL, 1)),

            direct("amethyst_shard", Items.AMETHYST_SHARD, 4, 220,
                    i(ModItems.STONE_DUST, 16), i(Items.QUARTZ, 2), i(Items.LAPIS_LAZULI, 2),
                    i(Items.REDSTONE, 2), i(ModItems.SPIRIT_STONE_POWDER, 4)),
            direct("gunpowder", Items.GUNPOWDER, 6, 160,
                    i(ModItems.SULFUR_POWDER, 2), i(Items.CHARCOAL, 2), i(Items.REDSTONE, 2),
                    i(ModItems.STONE_DUST, 4)),
            direct("copper_plate", ModItems.COPPER_PLATE, 2, 80,
                    i(Items.COPPER_INGOT, 1)),
            direct("psynergy_copper_plate", ModItems.PSYNERGY_COPPER_PLATE, 1, 120,
                    i(ModItems.COPPER_PLATE, 1), i(ModItems.SPIRIT_STONE_POWDER, 2)),
            direct("high_purity_spirit_bullet", FirearmItems.HIGH_PURITY_SPIRIT_BULLET, 4, 160,
                    i(ModItems.PSYNERGY_COPPER_PLATE, 4), i(ModItems.HIGH_PURITY_SPIRIT_STONE_POWDER, 2),
                    i(Items.IRON_INGOT, 1)),
            direct("cinnabar_ink", ModItems.CINNABAR_INK, 4, 140,
                    i(ModItems.CINNABAR_POWDER, 2), i(ModItems.INK_BOTTLE, 1),
                    i(ModItems.SPIRIT_STONE_POWDER, 2), waterBottle(1)),
            direct("explosive_spirit_bullet", FirearmItems.EXPLOSIVE_SPIRIT_BULLET, 8, 180,
                    i(Items.POTENT_SULFUR, 1), i(ModItems.PSYNERGY_COPPER_PLATE, 4),
                    i(ModItems.HIGH_PURITY_SPIRIT_STONE_POWDER, 4), i(Items.IRON_INGOT, 1)),

            upgrade("qiankun_imprint", ModItems.QIANKUN_IMPRINT_TEMPLATE, ModItems.QIANKUN_IMPRINT, 140,
                    i(ModItems.SPACE_STONE, 2), i(ModItems.SPIRIT_STONE_POWDER, 8), i(Items.LAPIS_LAZULI, 8), i(Items.IRON_INGOT, 8)),
            upgrade("qiankun_spirit_imprint", ModItems.QIANKUN_SPIRIT_IMPRINT_TEMPLATE, ModItems.QIANKUN_SPIRIT_IMPRINT, 160,
                    i(ModItems.SPACE_STONE, 4), i(ModItems.SPIRIT_STONE_POWDER, 16), i(Items.AMETHYST_SHARD, 8),
                    i(Items.GOLD_INGOT, 8), i(Items.REDSTONE, 16)),
            upgrade("qiankun_mystic_imprint", ModItems.QIANKUN_MYSTIC_IMPRINT_TEMPLATE, ModItems.QIANKUN_MYSTIC_IMPRINT, 180,
                    i(ModItems.SPACE_STONE, 8), i(ModItems.SPIRIT_STONE_POWDER, 24), i(Items.DIAMOND, 4),
                    i(Items.ENDER_PEARL, 4), i(Items.EXPERIENCE_BOTTLE, 8)),
            upgrade("xumi_core", ModItems.XUMI_CORE_TEMPLATE, ModItems.XUMI_CORE, 220,
                    i(ModItems.SPACE_STONE, 12), i(ModItems.SPIRIT_STONE_POWDER, 32), i(Items.ENDER_EYE, 2),
                    i(Items.BLAZE_POWDER, 16), i(Items.DIAMOND, 4)),
            upgrade("xumi_spirit_core", ModItems.XUMI_SPIRIT_CORE_TEMPLATE, ModItems.XUMI_SPIRIT_CORE, 260,
                    i(ModItems.SPACE_STONE, 20), i(ModItems.HIGH_PURITY_SPIRIT_STONE_POWDER, 8), i(Items.ENDER_EYE, 4),
                    i(Items.NETHERITE_SCRAP, 4), i(Items.AMETHYST_SHARD, 32)),
            upgrade("xumi_mystic_core", ModItems.XUMI_MYSTIC_CORE_TEMPLATE, ModItems.XUMI_MYSTIC_CORE, 300,
                    i(ModItems.SPACE_STONE, 32), i(ModItems.HIGH_PURITY_SPIRIT_STONE_POWDER, 16), i(Items.NETHERITE_INGOT, 1),
                    i(Items.ENDER_EYE, 8), i(Items.BLAZE_ROD, 8), i(Items.DIAMOND, 8)),
            upgrade("jiezi_true_core", ModItems.JIEZI_TRUE_CORE_TEMPLATE, ModItems.JIEZI_TRUE_CORE, 360,
                    i(ModItems.SPACE_STONE, 48), i(ModItems.HIGH_PURITY_SPIRIT_STONE_POWDER, 32), i(Items.NETHERITE_INGOT, 2),
                    i(Items.ENDER_EYE, 16), i(Items.DRAGON_BREATH, 8), i(Items.DIAMOND, 16)),
            upgrade("psynergy_teleport_core", ModItems.PSYNERGY_TELEPORT_CORE_TEMPLATE, ModItems.PSYNERGY_TELEPORT_CORE, 220,
                    i(ModItems.SPACE_STONE, 2), i(Items.DIAMOND, 4),
                    i(ModItems.SPIRIT_STONE_POWDER, 2), i(Items.ENDER_PEARL, 1))
    );

    private PsynergyCompressionRecipes() {
    }

    public static Optional<Recipe> find(ItemStack template, List<ItemStack> materialStacks) {
        return RECIPES.stream().filter(recipe -> recipe.matches(template, materialStacks)).findFirst();
    }

    public static List<Recipe> all() {
        return RECIPES;
    }

    public static Optional<Recipe> forTemplate(ItemStack templateStack) {
        if (templateStack.isEmpty()) {
            return Optional.empty();
        }
        return RECIPES.stream()
                .filter(Recipe::requiresTemplate)
                .filter(recipe -> recipe.template() != null && templateStack.is(recipe.template().get()))
                .findFirst();
    }

    private static Recipe template(String id, Supplier<? extends Item> output, int ticks, IngredientStack... ingredients) {
        return new Recipe(id, null, output, 1, ticks, List.of(ingredients));
    }

    private static Recipe direct(String id, Item output, int outputCount, int ticks, IngredientStack... ingredients) {
        return new Recipe(id, null, () -> output, outputCount, ticks, List.of(ingredients));
    }

    private static Recipe direct(String id, Supplier<? extends Item> output, int outputCount, int ticks,
            IngredientStack... ingredients) {
        return new Recipe(id, null, output, outputCount, ticks, List.of(ingredients));
    }

    private static Recipe upgrade(String id, Supplier<? extends Item> template, Supplier<? extends Item> output, int ticks,
            IngredientStack... ingredients) {
        return new Recipe(id, template, output, 1, ticks, List.of(ingredients));
    }

    private static IngredientStack i(Item item, int count) {
        return new IngredientStack(() -> item, count);
    }

    private static IngredientStack i(Supplier<? extends Item> item, int count) {
        return new IngredientStack(item, count);
    }

    private static IngredientStack waterBottle(int count) {
        return new IngredientStack(
                () -> Items.POTION,
                count,
                stack -> stack.is(Items.POTION)
                        && stack.getOrDefault(DataComponents.POTION_CONTENTS, PotionContents.EMPTY).is(Potions.WATER),
                () -> PotionContents.createItemStack(Items.POTION, Potions.WATER)
        );
    }

    public record IngredientStack(Supplier<? extends Item> item, int count,
                                  @Nullable Predicate<ItemStack> matcher,
                                  @Nullable Supplier<ItemStack> displayStack) {
        public IngredientStack(Supplier<? extends Item> item, int count) {
            this(item, count, null, null);
        }

        public boolean matches(ItemStack stack) {
            return !stack.isEmpty() && (matcher == null ? stack.is(item.get()) : matcher.test(stack));
        }

        public ItemStack visibleStack() {
            ItemStack stack = displayStack == null ? new ItemStack(item.get()) : displayStack.get();
            stack.setCount(count);
            return stack;
        }
    }

    public record Recipe(String id, @Nullable Supplier<? extends Item> template, Supplier<? extends Item> output,
            int outputCount, int ticks, List<IngredientStack> ingredients) {
        public boolean requiresTemplate() {
            return template != null;
        }

        public ItemStack outputStack() {
            return new ItemStack(output.get(), outputCount);
        }

        public boolean matches(ItemStack templateStack, List<ItemStack> materialStacks) {
            if (requiresTemplate()) {
                if (templateStack.isEmpty() || !templateStack.is(template.get())) {
                    return false;
                }
            } else if (!templateStack.isEmpty()) {
                return false;
            }

            for (ItemStack stack : materialStacks) {
                if (stack.isEmpty()) {
                    continue;
                }
                boolean accepted = ingredients.stream().anyMatch(ingredient -> ingredient.matches(stack));
                if (!accepted) {
                    return false;
                }
            }

            for (IngredientStack ingredient : ingredients) {
                int available = 0;
                for (ItemStack stack : materialStacks) {
                    if (ingredient.matches(stack)) {
                        available += stack.getCount();
                    }
                }
                if (available < ingredient.count()) {
                    return false;
                }
            }
            return true;
        }

        public void consumeMaterials(List<ItemStack> materialStacks) {
            for (IngredientStack ingredient : ingredients) {
                int remaining = ingredient.count();
                for (ItemStack stack : materialStacks) {
                    if (remaining <= 0) {
                        break;
                    }
                    if (!ingredient.matches(stack)) {
                        continue;
                    }
                    int removed = Math.min(remaining, stack.getCount());
                    stack.shrink(removed);
                    remaining -= removed;
                }
            }
        }

        public List<ItemStack> visibleIngredients() {
            List<ItemStack> stacks = new ArrayList<>();
            for (IngredientStack ingredient : ingredients) {
                stacks.add(ingredient.visibleStack());
            }
            return stacks;
        }
    }
}
