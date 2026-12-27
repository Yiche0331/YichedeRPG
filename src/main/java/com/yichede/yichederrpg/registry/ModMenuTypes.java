package com.yichede.yichederrpg.registry;

import com.yichede.yichederrpg.YiCheDeRPG;
import com.yichede.yichederrpg.accessory.AccessoryMenu;
import com.yichede.yichederrpg.menu.AlchemyFurnaceMenu;
import com.yichede.yichederrpg.menu.AwakenedChaosFruitTreeCoreMenu;
import com.yichede.yichederrpg.menu.ChaosGourdMenu;
import com.yichede.yichederrpg.menu.DismantleMasterMenu;
import com.yichede.yichederrpg.menu.DormantChaosFruitTreeCoreMenu;
import com.yichede.yichederrpg.menu.EnhancementTicketMenu;
import com.yichede.yichederrpg.menu.GrownChaosFruitTreeCoreMenu;
import com.yichede.yichederrpg.menu.HerbEssenceExtractorMenu;
import com.yichede.yichederrpg.menu.HerbStorageMenu;
import com.yichede.yichederrpg.menu.LootChestMenu;
import com.yichede.yichederrpg.menu.MaiLotteryMenu;
import com.yichede.yichederrpg.menu.PotentialCubeMenu;
import com.yichede.yichederrpg.menu.PsynergyTurretMenu;
import com.yichede.yichederrpg.menu.QuiverMenu;
import com.yichede.yichederrpg.menu.RefineMasterMenu;
import com.yichede.yichederrpg.menu.SpiritEnergyFurnaceMenu;
import com.yichede.yichederrpg.menu.SpiritPoolMenu;
import com.yichede.yichederrpg.menu.SpiritFarmlandInfuserMenu;
import com.yichede.yichederrpg.menu.SpiritForgingAnvilMenu;
import com.yichede.yichederrpg.menu.SpiritGatheringPlatformMenu;
import com.yichede.yichederrpg.menu.SpiritStoneGrindingTableMenu;
import com.yichede.yichederrpg.menu.SpiritOreWasherMenu;
import com.yichede.yichederrpg.menu.SpiritStoneLiquefierMenu;
import com.yichede.yichederrpg.menu.SpiritTemperingMenu;
import com.yichede.yichederrpg.menu.SpiritVeinStabilizerMenu;
import com.yichede.yichederrpg.menu.SupplyTicketMenu;
import com.yichede.yichederrpg.storage.CondensedChestMenu;
import com.yichede.yichederrpg.storage.PsynergyCompressorMenu;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.flag.FeatureFlagSet;
import net.minecraft.world.inventory.MenuType;
import net.neoforged.neoforge.common.extensions.IMenuTypeExtension;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.DeferredHolder;

public class ModMenuTypes {
    
    public static final DeferredRegister<MenuType<?>> MENU_TYPES =
            DeferredRegister.create(Registries.MENU, YiCheDeRPG.MOD_ID);
    
    // 選單類型
    public static final DeferredHolder<MenuType<?>, MenuType<RefineMasterMenu>> REFINE_MASTER =
            MENU_TYPES.register("refine_master", () -> new MenuType<>(RefineMasterMenu::new, FeatureFlagSet.of()));

    public static final DeferredHolder<MenuType<?>, MenuType<DismantleMasterMenu>> DISMANTLE_MASTER =
            MENU_TYPES.register("dismantle_master", () -> new MenuType<>(DismantleMasterMenu::new, FeatureFlagSet.of()));

    public static final DeferredHolder<MenuType<?>, MenuType<PotentialCubeMenu>> POTENTIAL_CUBE =
            MENU_TYPES.register("potential_cube", () -> new MenuType<>(PotentialCubeMenu::new, FeatureFlagSet.of()));

    public static final DeferredHolder<MenuType<?>, MenuType<EnhancementTicketMenu>> ENHANCEMENT_TICKET =
            MENU_TYPES.register("enhancement_ticket", () -> new MenuType<>(EnhancementTicketMenu::new, FeatureFlagSet.of()));

    public static final DeferredHolder<MenuType<?>, MenuType<SupplyTicketMenu>> SUPPLY_TICKET =
            MENU_TYPES.register("supply_ticket", () -> new MenuType<>(SupplyTicketMenu::new, FeatureFlagSet.of()));

    public static final DeferredHolder<MenuType<?>, MenuType<HerbStorageMenu>> HERB_STORAGE =
            MENU_TYPES.register("herb_storage", () -> new MenuType<>(HerbStorageMenu::new, FeatureFlagSet.of()));

    public static final DeferredHolder<MenuType<?>, MenuType<QuiverMenu>> QUIVER =
            MENU_TYPES.register("quiver", () -> new MenuType<>(QuiverMenu::new, FeatureFlagSet.of()));

    public static final DeferredHolder<MenuType<?>, MenuType<ChaosGourdMenu>> CHAOS_GOURD =
            MENU_TYPES.register("chaos_gourd", () -> new MenuType<>(ChaosGourdMenu::new, FeatureFlagSet.of()));

    public static final DeferredHolder<MenuType<?>, MenuType<MaiLotteryMenu>> MAI_LOTTERY =
            MENU_TYPES.register("mai_lottery", () -> new MenuType<>(MaiLotteryMenu::new, FeatureFlagSet.of()));
             
    public static final DeferredHolder<MenuType<?>, MenuType<LootChestMenu>> LOOT_CHEST =
            MENU_TYPES.register("loot_chest", () -> new MenuType<>(LootChestMenu::new, FeatureFlagSet.of()));

    public static final DeferredHolder<MenuType<?>, MenuType<AccessoryMenu>> ACCESSORY =
            MENU_TYPES.register("accessory", () -> new MenuType<>(AccessoryMenu::new, FeatureFlagSet.of()));

    public static final DeferredHolder<MenuType<?>, MenuType<AlchemyFurnaceMenu>> ALCHEMY_FURNACE =
            MENU_TYPES.register("alchemy_furnace", () -> new MenuType<>(AlchemyFurnaceMenu::new, FeatureFlagSet.of()));

    public static final DeferredHolder<MenuType<?>, MenuType<HerbEssenceExtractorMenu>> HERB_ESSENCE_EXTRACTOR =
            MENU_TYPES.register("herb_essence_extractor", () -> new MenuType<>(HerbEssenceExtractorMenu::new, FeatureFlagSet.of()));

    public static final DeferredHolder<MenuType<?>, MenuType<SpiritGatheringPlatformMenu>> SPIRIT_GATHERING_PLATFORM =
            MENU_TYPES.register("spirit_gathering_platform", () -> new MenuType<>(SpiritGatheringPlatformMenu::new, FeatureFlagSet.of()));

    public static final DeferredHolder<MenuType<?>, MenuType<SpiritStoneGrindingTableMenu>> SPIRIT_STONE_GRINDING_TABLE =
            MENU_TYPES.register("spirit_stone_grinding_table", () -> new MenuType<>(SpiritStoneGrindingTableMenu::new, FeatureFlagSet.of()));

    public static final DeferredHolder<MenuType<?>, MenuType<SpiritOreWasherMenu>> SPIRIT_ORE_WASHER =
            MENU_TYPES.register("spirit_ore_washer", () -> new MenuType<>(SpiritOreWasherMenu::new, FeatureFlagSet.of()));

    public static final DeferredHolder<MenuType<?>, MenuType<SpiritStoneLiquefierMenu>> SPIRIT_STONE_LIQUEFIER =
            MENU_TYPES.register("spirit_stone_liquefier", () -> new MenuType<>(SpiritStoneLiquefierMenu::new, FeatureFlagSet.of()));

    public static final DeferredHolder<MenuType<?>, MenuType<SpiritEnergyFurnaceMenu>> SPIRIT_ENERGY_FURNACE =
            MENU_TYPES.register("spirit_energy_furnace", () -> new MenuType<>(SpiritEnergyFurnaceMenu::new, FeatureFlagSet.of()));

    public static final DeferredHolder<MenuType<?>, MenuType<PsynergyCompressorMenu>> PSYNERGY_COMPRESSOR =
            MENU_TYPES.register("psynergy_compressor", () -> new MenuType<>(PsynergyCompressorMenu::new, FeatureFlagSet.of()));

    public static final DeferredHolder<MenuType<?>, MenuType<PsynergyTurretMenu>> PSYNERGY_TURRET =
            MENU_TYPES.register("psynergy_turret", () -> new MenuType<>(PsynergyTurretMenu::new, FeatureFlagSet.of()));

    public static final DeferredHolder<MenuType<?>, MenuType<CondensedChestMenu>> CONDENSED_CHEST =
            MENU_TYPES.register("condensed_chest", () -> IMenuTypeExtension.create(CondensedChestMenu::new));

    public static final DeferredHolder<MenuType<?>, MenuType<SpiritForgingAnvilMenu>> SPIRIT_FORGING_ANVIL =
            MENU_TYPES.register("spirit_forging_anvil", () -> new MenuType<>(SpiritForgingAnvilMenu::new, FeatureFlagSet.of()));

    public static final DeferredHolder<MenuType<?>, MenuType<SpiritFarmlandInfuserMenu>> SPIRIT_FARMLAND_INFUSER =
            MENU_TYPES.register("spirit_farmland_infuser", () -> new MenuType<>(SpiritFarmlandInfuserMenu::new, FeatureFlagSet.of()));

    public static final DeferredHolder<MenuType<?>, MenuType<SpiritVeinStabilizerMenu>> SPIRIT_VEIN_STABILIZER =
            MENU_TYPES.register("spirit_vein_stabilizer", () -> new MenuType<>(SpiritVeinStabilizerMenu::new, FeatureFlagSet.of()));

    public static final DeferredHolder<MenuType<?>, MenuType<SpiritTemperingMenu>> SPIRIT_TEMPERING =
            MENU_TYPES.register("spirit_tempering", () -> new MenuType<>(SpiritTemperingMenu::new, FeatureFlagSet.of()));

    public static final DeferredHolder<MenuType<?>, MenuType<SpiritPoolMenu>> SPIRIT_POOL =
            MENU_TYPES.register("spirit_pool", () -> new MenuType<>(SpiritPoolMenu::new, FeatureFlagSet.of()));

    public static final DeferredHolder<MenuType<?>, MenuType<DormantChaosFruitTreeCoreMenu>> DORMANT_CHAOS_FRUIT_TREE_CORE =
            MENU_TYPES.register("dormant_chaos_fruit_tree_core",
                    () -> new MenuType<>(DormantChaosFruitTreeCoreMenu::new, FeatureFlagSet.of()));

    public static final DeferredHolder<MenuType<?>, MenuType<AwakenedChaosFruitTreeCoreMenu>> AWAKENED_CHAOS_FRUIT_TREE_CORE =
            MENU_TYPES.register("awakened_chaos_fruit_tree_core",
                    () -> new MenuType<>(AwakenedChaosFruitTreeCoreMenu::new, FeatureFlagSet.of()));

    public static final DeferredHolder<MenuType<?>, MenuType<GrownChaosFruitTreeCoreMenu>> GROWN_CHAOS_FRUIT_TREE_CORE =
            MENU_TYPES.register("grown_chaos_fruit_tree_core",
                    () -> new MenuType<>(GrownChaosFruitTreeCoreMenu::new, FeatureFlagSet.of()));
}
