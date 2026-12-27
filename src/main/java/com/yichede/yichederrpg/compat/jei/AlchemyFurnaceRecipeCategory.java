package com.yichede.yichederrpg.compat.jei;

import com.yichede.yichederrpg.YiCheDeRPG;
import com.yichede.yichederrpg.registry.ModItems;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.drawable.IDrawable;
import mezz.jei.api.gui.ingredient.IRecipeSlotsView;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.RecipeIngredientRole;
import mezz.jei.api.recipe.category.AbstractRecipeCategory;
import mezz.jei.api.recipe.types.IRecipeType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

import java.util.List;

@SuppressWarnings({"null", "MissingNullability"})
public class AlchemyFurnaceRecipeCategory extends AbstractRecipeCategory<AlchemyFurnaceJeiRecipe> {
    public static final IRecipeType<AlchemyFurnaceJeiRecipe> RECIPE_TYPE = IRecipeType.create(
            YiCheDeRPG.MOD_ID,
            "alchemy_furnace",
            AlchemyFurnaceJeiRecipe.class
    );

    private static final int WIDTH = 178;
    private static final int HEIGHT = 116;
    private final IDrawable arrow;
    private final IDrawable flame;

    public AlchemyFurnaceRecipeCategory(IGuiHelper guiHelper) {
        super(RECIPE_TYPE,
                Component.translatable("jei.yichederrpg.alchemy_furnace.title"),
                guiHelper.createDrawableItemStack(new ItemStack(ModItems.SPIRIT_ALCHEMY_FURNACE.get())),
                WIDTH,
                HEIGHT);
        this.arrow = guiHelper.getRecipeArrow();
        this.flame = guiHelper.getRecipeFlameEmpty();
    }

    @Override
    public void setRecipe(IRecipeLayoutBuilder builder, AlchemyFurnaceJeiRecipe recipe, IFocusGroup focuses) {
        builder.addSlot(RecipeIngredientRole.INPUT, 8, 6)
                .setStandardSlotBackground()
                .setSlotName("alchemy_formula")
                .add(recipe.formula())
                .addRichTooltipCallback((view, tooltip) ->
                        tooltip.add(Component.translatable("jei.yichederrpg.alchemy_furnace.formula_use")));

        builder.addSlot(RecipeIngredientRole.INPUT, 8, 34)
                .setStandardSlotBackground()
                .setSlotName("alchemy_fuel")
                .addItemStacks(AlchemyFurnaceJeiRecipe.fuelStacks())
                .addRichTooltipCallback((view, tooltip) ->
                        tooltip.add(Component.translatable("jei.yichederrpg.alchemy_furnace.fuel_note")));

        builder.addSlot(RecipeIngredientRole.INPUT, 8, 62)
                .setStandardSlotBackground()
                .setSlotName("alchemy_optional")
                .addItemStacks(AlchemyFurnaceJeiRecipe.optionalMaterialStacks())
                .addRichTooltipCallback((view, tooltip) ->
                        tooltip.add(Component.translatable("jei.yichederrpg.alchemy_furnace.optional_note")));

        List<ItemStack> ingredients = recipe.ingredientStacks();
        for (int i = 0; i < ingredients.size(); i++) {
            ItemStack ingredient = ingredients.get(i);
            int count = ingredient.getCount();
            int column = i % 4;
            int row = i / 4;
            builder.addSlot(RecipeIngredientRole.INPUT, 42 + column * 18, 4 + row * 18)
                    .setStandardSlotBackground()
                    .setSlotName("alchemy_material_" + i)
                    .add(ingredient)
                    .addRichTooltipCallback((view, tooltip) ->
                            tooltip.add(Component.translatable("jei.yichederrpg.alchemy_furnace.material_count", count)));
        }

        builder.addSlot(RecipeIngredientRole.OUTPUT, 154, 28)
                .setOutputSlotBackground()
                .setSlotName("alchemy_output")
                .add(recipe.output())
                .addRichTooltipCallback((view, tooltip) ->
                        tooltip.add(Component.translatable("jei.yichederrpg.alchemy_furnace.output_note")));

        builder.addInvisibleIngredients(RecipeIngredientRole.CRAFTING_STATION)
                .addItemStacks(AlchemyFurnaceJeiRecipe.furnaceStacks());
    }

    @Override
    public void draw(AlchemyFurnaceJeiRecipe recipe, IRecipeSlotsView recipeSlotsView,
                     GuiGraphicsExtractor graphics, double mouseX, double mouseY) {
        arrow.draw(graphics, 122, 32);
        flame.draw(graphics, 27, 35);

        var font = Minecraft.getInstance().font;
        graphics.text(font,
                Component.translatable("jei.yichederrpg.alchemy_furnace.time", Math.max(1, recipe.recipe().baseTicks() / 20)),
                42, 80, 0xFF5D4524, false);
        graphics.text(font,
                Component.translatable("jei.yichederrpg.alchemy_furnace.minimum_furnace", recipe.minimumFurnaceTier().displayName()),
                42, 92, 0xFF5D4524, false);
        graphics.text(font,
                Component.translatable("jei.yichederrpg.alchemy_furnace.quality_note"),
                42, 104, 0xFF5D4524, false);
    }
}
