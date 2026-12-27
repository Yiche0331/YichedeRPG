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

@SuppressWarnings({"null", "MissingNullability"})
public class HerbEssenceExtractorRecipeCategory extends AbstractRecipeCategory<HerbEssenceExtractionJeiRecipe> {
    public static final IRecipeType<HerbEssenceExtractionJeiRecipe> RECIPE_TYPE = IRecipeType.create(
            YiCheDeRPG.MOD_ID,
            "herb_essence_extraction",
            HerbEssenceExtractionJeiRecipe.class
    );

    private static final int WIDTH = 138;
    private static final int HEIGHT = 76;
    private final IDrawable arrow;
    private final IDrawable flame;

    public HerbEssenceExtractorRecipeCategory(IGuiHelper guiHelper) {
        super(RECIPE_TYPE,
                Component.translatable("block.yichederrpg.herb_essence_extractor"),
                guiHelper.createDrawableItemStack(new ItemStack(ModItems.HERB_ESSENCE_EXTRACTOR.get())),
                WIDTH,
                HEIGHT);
        this.arrow = guiHelper.getRecipeArrow();
        this.flame = guiHelper.getRecipeFlameEmpty();
    }

    @Override
    public void setRecipe(IRecipeLayoutBuilder builder, HerbEssenceExtractionJeiRecipe recipe, IFocusGroup focuses) {
        builder.addSlot(RecipeIngredientRole.INPUT, 9, 25)
                .setStandardSlotBackground()
                .setSlotName("extract_input")
                .addItemStacks(recipe.inputs())
                .addRichTooltipCallback((view, tooltip) ->
                        tooltip.add(Component.translatable("jei.yichederrpg.herb_essence_extractor.input_count", recipe.inputCount())));

        builder.addSlot(RecipeIngredientRole.INPUT, 9, 52)
                .setStandardSlotBackground()
                .setSlotName("extract_fuel")
                .addItemStacks(HerbEssenceExtractionJeiRecipe.fuelStacks())
                .addRichTooltipCallback((view, tooltip) ->
                        tooltip.add(Component.translatable("jei.yichederrpg.herb_essence_extractor.fuel_note")));

        builder.addSlot(RecipeIngredientRole.OUTPUT, 112, 25)
                .setOutputSlotBackground()
                .setSlotName("extract_output")
                .add(recipe.output());

        builder.addInvisibleIngredients(RecipeIngredientRole.CRAFTING_STATION)
                .add(new ItemStack(ModItems.HERB_ESSENCE_EXTRACTOR.get()));
    }

    @Override
    public void draw(HerbEssenceExtractionJeiRecipe recipe, IRecipeSlotsView recipeSlotsView, GuiGraphicsExtractor graphics,
                     double mouseX, double mouseY) {
        arrow.draw(graphics, 54, 28);
        flame.draw(graphics, 36, 53);
        var font = Minecraft.getInstance().font;
        graphics.text(font,
                Component.translatable("jei.yichederrpg.herb_essence_extractor.time", recipe.ticks() / 20),
                54, 54, 0xFF5D4524, false);
        graphics.text(font,
                Component.translatable("jei.yichederrpg.herb_essence_extractor.output_each"),
                86, 10, 0xFF5D4524, false);
    }
}
