package com.yichede.yichederrpg.compat.jei;

import com.yichede.yichederrpg.YiCheDeRPG;
import com.yichede.yichederrpg.registry.ModItems;
import com.yichede.yichederrpg.storage.PsynergyCompressionRecipes;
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
public class PsynergyCompressorRecipeCategory extends AbstractRecipeCategory<PsynergyCompressionRecipes.Recipe> {
    public static final IRecipeType<PsynergyCompressionRecipes.Recipe> RECIPE_TYPE = IRecipeType.create(
            YiCheDeRPG.MOD_ID,
            "psynergy_compression",
            PsynergyCompressionRecipes.Recipe.class
    );

    private static final int WIDTH = 178;
    private static final int HEIGHT = 92;
    private final IDrawable arrow;
    private final IDrawable flame;

    public PsynergyCompressorRecipeCategory(IGuiHelper guiHelper) {
        super(RECIPE_TYPE,
                Component.translatable("block.yichederrpg.psynergy_compressor"),
                guiHelper.createDrawableItemStack(new ItemStack(ModItems.PSYNERGY_COMPRESSOR.get())),
                WIDTH,
                HEIGHT);
        this.arrow = guiHelper.getRecipeArrow();
        this.flame = guiHelper.getRecipeFlameEmpty();
    }

    @Override
    public void setRecipe(IRecipeLayoutBuilder builder, PsynergyCompressionRecipes.Recipe recipe, IFocusGroup focuses) {
        if (recipe.requiresTemplate() && recipe.template() != null) {
            builder.addSlot(RecipeIngredientRole.INPUT, 8, 24)
                    .setStandardSlotBackground()
                    .setSlotName("compression_template")
                    .add(new ItemStack(recipe.template().get()))
                    .addRichTooltipCallback((view, tooltip) ->
                            tooltip.add(Component.translatable("jei.yichederrpg.psynergy_compressor.template_use")));
        }

        builder.addSlot(RecipeIngredientRole.INPUT, 8, 55)
                .setStandardSlotBackground()
                .setSlotName("compression_fuel")
                .addItemStacks(HerbEssenceExtractionJeiRecipe.fuelStacks())
                .addRichTooltipCallback((view, tooltip) ->
                        tooltip.add(Component.translatable("jei.yichederrpg.psynergy_compressor.energy_note")));

        List<ItemStack> ingredients = recipe.visibleIngredients();
        for (int i = 0; i < ingredients.size(); i++) {
            ItemStack ingredient = ingredients.get(i);
            int count = ingredient.getCount();
            int column = i % 4;
            int row = i / 4;
            builder.addSlot(RecipeIngredientRole.INPUT, 42 + column * 18, 10 + row * 18)
                    .setStandardSlotBackground()
                    .setSlotName("compression_material_" + i)
                    .add(ingredient)
                    .addRichTooltipCallback((view, tooltip) ->
                            tooltip.add(Component.translatable("jei.yichederrpg.psynergy_compressor.material_count", count)));
        }

        builder.addSlot(RecipeIngredientRole.OUTPUT, 154, 24)
                .setOutputSlotBackground()
                .setSlotName("compression_output")
                .add(recipe.outputStack());

        builder.addInvisibleIngredients(RecipeIngredientRole.CRAFTING_STATION)
                .add(new ItemStack(ModItems.PSYNERGY_COMPRESSOR.get()));
    }

    @Override
    public void draw(PsynergyCompressionRecipes.Recipe recipe, IRecipeSlotsView recipeSlotsView,
                     GuiGraphicsExtractor graphics, double mouseX, double mouseY) {
        arrow.draw(graphics, 121, 28);
        flame.draw(graphics, 26, 56);

        var font = Minecraft.getInstance().font;
        if (!recipe.requiresTemplate()) {
            graphics.text(font,
                    Component.translatable("jei.yichederrpg.psynergy_compressor.no_template"),
                    3, 30, 0xFF5D4524, false);
        }
        graphics.text(font,
                Component.translatable("jei.yichederrpg.psynergy_compressor.time", recipe.ticks() / 20),
                42, 74, 0xFF5D4524, false);
        graphics.text(font,
                Component.translatable("jei.yichederrpg.psynergy_compressor.output_count", recipe.outputCount()),
                136, 8, 0xFF5D4524, false);
    }
}
