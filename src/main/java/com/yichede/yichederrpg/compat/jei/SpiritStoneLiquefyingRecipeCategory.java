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

public class SpiritStoneLiquefyingRecipeCategory extends AbstractRecipeCategory<SpiritStoneLiquefyingJeiRecipe> {
    public static final IRecipeType<SpiritStoneLiquefyingJeiRecipe> RECIPE_TYPE = IRecipeType.create(YiCheDeRPG.MOD_ID,
            "spirit_stone_liquefying", SpiritStoneLiquefyingJeiRecipe.class);
    private final IDrawable arrow;
    public SpiritStoneLiquefyingRecipeCategory(IGuiHelper helper) {
        super(RECIPE_TYPE, Component.translatable("block.yichederrpg.spirit_stone_liquefier"),
                helper.createDrawableItemStack(new ItemStack(ModItems.SPIRIT_STONE_LIQUEFIER.get())), 130, 52);
        arrow = helper.getRecipeArrow();
    }
    @Override public void setRecipe(IRecipeLayoutBuilder builder, SpiritStoneLiquefyingJeiRecipe recipe, IFocusGroup focuses) {
        builder.addSlot(RecipeIngredientRole.INPUT, 8, 18).setStandardSlotBackground().add(recipe.input());
    }
    @Override public void draw(SpiritStoneLiquefyingJeiRecipe recipe, IRecipeSlotsView slots, GuiGraphicsExtractor graphics,
                               double mouseX, double mouseY) {
        arrow.draw(graphics, 42, 18);
        graphics.text(Minecraft.getInstance().font,
                Component.translatable("jei.yichederrpg.spirit_stone_liquefying.output", recipe.liquid()),
                70, 22, 0xFF257D75, false);
    }
}
