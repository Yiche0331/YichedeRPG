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
public class SpiritStoneGrindingRecipeCategory extends AbstractRecipeCategory<SpiritStoneGrindingJeiRecipe> {
    public static final IRecipeType<SpiritStoneGrindingJeiRecipe> RECIPE_TYPE = IRecipeType.create(
            YiCheDeRPG.MOD_ID,
            "spirit_stone_grinding",
            SpiritStoneGrindingJeiRecipe.class
    );

    private static final int WIDTH = 160;
    private static final int HEIGHT = 78;
    private final IDrawable arrow;
    private final IDrawable flame;

    public SpiritStoneGrindingRecipeCategory(IGuiHelper guiHelper) {
        super(RECIPE_TYPE,
                Component.translatable("block.yichederrpg.spirit_stone_grinding_table"),
                guiHelper.createDrawableItemStack(new ItemStack(ModItems.SPIRIT_STONE_GRINDING_TABLE.get())),
                WIDTH,
                HEIGHT);
        this.arrow = guiHelper.getRecipeArrow();
        this.flame = guiHelper.getRecipeFlameEmpty();
    }

    @Override
    public void setRecipe(IRecipeLayoutBuilder builder, SpiritStoneGrindingJeiRecipe recipe, IFocusGroup focuses) {
        builder.addSlot(RecipeIngredientRole.INPUT, 8, 22)
                .setStandardSlotBackground()
                .setSlotName("grinding_input")
                .add(recipe.input());

        builder.addSlot(RecipeIngredientRole.INPUT, 8, 50)
                .setStandardSlotBackground()
                .setSlotName("grinding_fuel")
                .addItemStacks(SpiritStoneGrindingJeiRecipe.fuelStacks())
                .addRichTooltipCallback((view, tooltip) ->
                        tooltip.add(Component.translatable("jei.yichederrpg.spirit_stone_grinding.fuel_note")));

        addOutput(builder, recipe.spiritPowder(), 96, "grinding_powder", 0.0D);
        addOutput(builder, recipe.stoneDust(), 118, "grinding_dust", 0.0D);
        addOutput(builder, recipe.highPurityPowder(), 140, "grinding_pure", recipe.highPurityChance());

        builder.addInvisibleIngredients(RecipeIngredientRole.CRAFTING_STATION)
                .add(new ItemStack(ModItems.SPIRIT_STONE_GRINDING_TABLE.get()));
    }

    private static void addOutput(IRecipeLayoutBuilder builder, ItemStack stack, int x, String name, double chance) {
        if (stack.isEmpty()) {
            return;
        }
        var slot = builder.addSlot(RecipeIngredientRole.OUTPUT, x, 26)
                .setOutputSlotBackground()
                .setSlotName(name)
                .add(stack);
        if (chance > 0.0D) {
            int percent = (int) Math.round(chance * 100.0D);
            slot.addRichTooltipCallback((view, tooltip) ->
                    tooltip.add(Component.translatable("jei.yichederrpg.spirit_stone_grinding.chance", percent)));
        }
    }

    @Override
    public void draw(SpiritStoneGrindingJeiRecipe recipe, IRecipeSlotsView recipeSlotsView,
                     GuiGraphicsExtractor graphics, double mouseX, double mouseY) {
        arrow.draw(graphics, 55, 27);
        flame.draw(graphics, 34, 50);
        var font = Minecraft.getInstance().font;
        graphics.text(font,
                Component.translatable("jei.yichederrpg.spirit_stone_grinding.time", recipe.ticks() / 20),
                55, 57, 0xFF5D4524, false);
        graphics.text(font,
                Component.translatable("jei.yichederrpg.spirit_stone_grinding.outputs"),
                101, 9, 0xFF5D4524, false);
    }
}
