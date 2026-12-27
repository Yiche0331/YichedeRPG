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

public class SpiritOreWashingRecipeCategory extends AbstractRecipeCategory<SpiritOreWashingJeiRecipe> {
    public static final IRecipeType<SpiritOreWashingJeiRecipe> RECIPE_TYPE = IRecipeType.create(YiCheDeRPG.MOD_ID,
            "spirit_ore_washing", SpiritOreWashingJeiRecipe.class);
    private final IDrawable arrow;
    public SpiritOreWashingRecipeCategory(IGuiHelper helper) {
        super(RECIPE_TYPE, Component.translatable("block.yichederrpg.spirit_ore_washer"),
                helper.createDrawableItemStack(new ItemStack(ModItems.SPIRIT_ORE_WASHER.get())), 170, 78);
        arrow = helper.getRecipeArrow();
    }
    @Override public void setRecipe(IRecipeLayoutBuilder builder, SpiritOreWashingJeiRecipe recipe, IFocusGroup focuses) {
        builder.addSlot(RecipeIngredientRole.INPUT, 8, 26).setStandardSlotBackground().add(recipe.input());
        builder.addSlot(RecipeIngredientRole.INPUT, 34, 26).setStandardSlotBackground().add(recipe.fluidIcon());
        for (int i = 0; i < recipe.outputs().size(); i++)
            builder.addSlot(RecipeIngredientRole.OUTPUT, 100 + (i % 3) * 20, 15 + (i / 3) * 20)
                    .setOutputSlotBackground().add(recipe.outputs().get(i));
    }
    @Override public void draw(SpiritOreWashingJeiRecipe recipe, IRecipeSlotsView slots, GuiGraphicsExtractor graphics,
                               double mouseX, double mouseY) {
        arrow.draw(graphics, 66, 27);
        var font = Minecraft.getInstance().font;
        graphics.text(font, Component.translatable("jei.yichederrpg.spirit_ore_washing.mode." + recipe.mode()), 8, 5, 0xFF5D4524, false);
        graphics.text(font, Component.translatable("jei.yichederrpg.spirit_ore_washing.cost", recipe.fluidCost()), 8, 54, 0xFF5D4524, false);
        graphics.text(font, Component.translatable("jei.yichederrpg.spirit_ore_washing.time", recipe.ticks() / 20), 8, 66, 0xFF5D4524, false);
    }
}
