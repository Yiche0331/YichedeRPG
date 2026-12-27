package com.yichede.yichederrpg.compat.jei;

import com.yichede.yichederrpg.YiCheDeRPG;
import com.yichede.yichederrpg.registry.ModDataComponents;
import com.yichede.yichederrpg.platform.RpgItemDataBridge;
import com.yichede.yichederrpg.registry.ModItems;
import com.yichede.yichederrpg.registry.SkillBookVariants;
import com.yichede.yichederrpg.storage.PsynergyCompressionRecipes;
import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.ingredients.subtypes.ISubtypeInterpreter;
import mezz.jei.api.ingredients.subtypes.UidContext;
import mezz.jei.api.registration.IExtraIngredientRegistration;
import mezz.jei.api.registration.IGuiHandlerRegistration;
import mezz.jei.api.registration.IIngredientAliasRegistration;
import mezz.jei.api.registration.IRecipeCatalystRegistration;
import mezz.jei.api.registration.IRecipeCategoryRegistration;
import mezz.jei.api.registration.IRecipeRegistration;
import mezz.jei.api.registration.ISubtypeRegistration;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;

import java.util.List;

@JeiPlugin
public class YiCheDeRPGJeiPlugin implements IModPlugin {

    private static final Identifier UID = Identifier.fromNamespaceAndPath(YiCheDeRPG.MOD_ID, "jei_plugin");

    @Override
    public Identifier getPluginUid() {
        return UID;
    }

    @Override
    public void registerItemSubtypes(ISubtypeRegistration registration) {
        registration.registerSubtypeInterpreter(ModItems.SKILL_BOOK.get(), new ISubtypeInterpreter<>() {
            @Override
            public Object getSubtypeData(ItemStack stack, UidContext context) {
                return skillBookSubtype(stack);
            }
        });
    }

    @Override
    public void registerExtraIngredients(IExtraIngredientRegistration registration) {
        registration.addExtraItemStacks(createSkillBookStacks());
    }

    @Override
    public void registerCategories(IRecipeCategoryRegistration registration) {
        registration.addRecipeCategories(
                new HerbEssenceExtractorRecipeCategory(registration.getJeiHelpers().getGuiHelper()),
                new AlchemyFurnaceRecipeCategory(registration.getJeiHelpers().getGuiHelper()),
                new SpiritStoneGrindingRecipeCategory(registration.getJeiHelpers().getGuiHelper()),
                new PsynergyCompressorRecipeCategory(registration.getJeiHelpers().getGuiHelper()),
                new SpiritOreWashingRecipeCategory(registration.getJeiHelpers().getGuiHelper()),
                new SpiritStoneLiquefyingRecipeCategory(registration.getJeiHelpers().getGuiHelper())
        );
    }

    @Override
    public void registerRecipes(IRecipeRegistration registration) {
        registration.addRecipes(HerbEssenceExtractorRecipeCategory.RECIPE_TYPE, HerbEssenceExtractionJeiRecipe.createRecipes());
        registration.addRecipes(AlchemyFurnaceRecipeCategory.RECIPE_TYPE, AlchemyFurnaceJeiRecipe.createRecipes());
        registration.addRecipes(SpiritStoneGrindingRecipeCategory.RECIPE_TYPE, SpiritStoneGrindingJeiRecipe.createRecipes());
        registration.addRecipes(PsynergyCompressorRecipeCategory.RECIPE_TYPE, PsynergyCompressionRecipes.all());
        registration.addRecipes(SpiritOreWashingRecipeCategory.RECIPE_TYPE, SpiritOreWashingJeiRecipe.createRecipes());
        registration.addRecipes(SpiritStoneLiquefyingRecipeCategory.RECIPE_TYPE, SpiritStoneLiquefyingJeiRecipe.createRecipes());
    }

    @Override
    public void registerRecipeCatalysts(IRecipeCatalystRegistration registration) {
        registration.addCraftingStation(HerbEssenceExtractorRecipeCategory.RECIPE_TYPE, ModItems.HERB_ESSENCE_EXTRACTOR.get());
        registration.addCraftingStation(AlchemyFurnaceRecipeCategory.RECIPE_TYPE, ModItems.ROUGH_ALCHEMY_FURNACE.get());
        registration.addCraftingStation(AlchemyFurnaceRecipeCategory.RECIPE_TYPE, ModItems.BRONZE_ALCHEMY_FURNACE.get());
        registration.addCraftingStation(AlchemyFurnaceRecipeCategory.RECIPE_TYPE, ModItems.BLACK_IRON_ALCHEMY_FURNACE.get());
        registration.addCraftingStation(AlchemyFurnaceRecipeCategory.RECIPE_TYPE, ModItems.SPIRIT_ALCHEMY_FURNACE.get());
        registration.addCraftingStation(AlchemyFurnaceRecipeCategory.RECIPE_TYPE, ModItems.HEAVENLY_ALCHEMY_FURNACE.get());
        registration.addCraftingStation(AlchemyFurnaceRecipeCategory.RECIPE_TYPE, ModItems.CHAOS_ALCHEMY_FURNACE.get());
        registration.addCraftingStation(SpiritStoneGrindingRecipeCategory.RECIPE_TYPE, ModItems.SPIRIT_STONE_GRINDING_TABLE.get());
        registration.addCraftingStation(PsynergyCompressorRecipeCategory.RECIPE_TYPE, ModItems.PSYNERGY_COMPRESSOR.get());
        registration.addCraftingStation(SpiritOreWashingRecipeCategory.RECIPE_TYPE, ModItems.SPIRIT_ORE_WASHER.get());
        registration.addCraftingStation(SpiritStoneLiquefyingRecipeCategory.RECIPE_TYPE, ModItems.SPIRIT_STONE_LIQUEFIER.get());
    }

    @Override
    public void registerGuiHandlers(IGuiHandlerRegistration registration) {
        registration.addRecipeClickArea(
                com.yichede.yichederrpg.client.gui.screen.HerbEssenceExtractorScreen.class,
                101, 40, 36, 9,
                HerbEssenceExtractorRecipeCategory.RECIPE_TYPE
        );
        registration.addRecipeClickArea(
                com.yichede.yichederrpg.client.gui.screen.SpiritStoneGrindingTableScreen.class,
                105, 45, 52, 10,
                SpiritStoneGrindingRecipeCategory.RECIPE_TYPE
        );
        registration.addRecipeClickArea(
                com.yichede.yichederrpg.client.gui.screen.PsynergyCompressorScreen.class,
                158, 59, 13, 5,
                PsynergyCompressorRecipeCategory.RECIPE_TYPE
        );
        registration.addRecipeClickArea(
                com.yichede.yichederrpg.client.gui.screen.AlchemyFurnaceScreen.class,
                170, 28, 80, 10,
                AlchemyFurnaceRecipeCategory.RECIPE_TYPE
        );
        registration.addRecipeClickArea(com.yichede.yichederrpg.client.gui.screen.SpiritOreWasherScreen.class,
                66, 77, 57, 8, SpiritOreWashingRecipeCategory.RECIPE_TYPE);
        registration.addRecipeClickArea(com.yichede.yichederrpg.client.gui.screen.SpiritStoneLiquefierScreen.class,
                73, 56, 54, 8, SpiritStoneLiquefyingRecipeCategory.RECIPE_TYPE);
    }

    @Override
    public void registerIngredientAliases(IIngredientAliasRegistration registration) {
        for (SkillBookVariants.SkillBookEntry entry : SkillBookVariants.all()) {
            ItemStack stack = SkillBookVariants.createSkillBook(entry);
            registration.addAlias(stack, entry.skillId());
            registration.addAlias(stack, entry.skillId().substring(entry.skillId().indexOf(':') + 1));
        }
    }

    private static List<ItemStack> createSkillBookStacks() {
        return SkillBookVariants.all().stream()
                .map(SkillBookVariants::createSkillBook)
                .toList();
    }

    private static String skillBookSubtype(ItemStack stack) {
        String skillId = RpgItemDataBridge.get(stack, ModDataComponents.SKILL_ID);
        Integer rarity = RpgItemDataBridge.get(stack, ModDataComponents.RARITY);
        if (skillId == null || skillId.isBlank()) {
            return "empty";
        }
        return skillId + ":" + (rarity == null ? -1 : rarity);
    }
}
