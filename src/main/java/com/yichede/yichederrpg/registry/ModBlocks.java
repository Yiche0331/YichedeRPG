package com.yichede.yichederrpg.registry;

import com.yichede.yichederrpg.YiCheDeRPG;
import com.yichede.yichederrpg.alchemy.AlchemyFurnaceTier;
import com.yichede.yichederrpg.block.AlchemyFurnaceBlock;
import com.yichede.yichederrpg.block.AnimalDockingAnchorBlock;
import com.yichede.yichederrpg.block.ChaosDaoFruitBlock;
import com.yichede.yichederrpg.block.ChaosFruitTreeLeavesBlock;
import com.yichede.yichederrpg.block.ChaosFruitTreePartBlock;
import com.yichede.yichederrpg.block.ChaosFruitTreeSaplingBlock;
import com.yichede.yichederrpg.block.DormantChaosFruitTreeCoreBlock;
import com.yichede.yichederrpg.block.DungeonEventCoreBlock;
import com.yichede.yichederrpg.block.FiveDomainAltarBlock;
import com.yichede.yichederrpg.block.HerbCropBlock;
import com.yichede.yichederrpg.block.HerbEssenceExtractorBlock;
import com.yichede.yichederrpg.block.HubBarrierAnchorBlock;
import com.yichede.yichederrpg.block.HubRaidCoreBlock;
import com.yichede.yichederrpg.block.PsynergyTeleportArrayBlock;
import com.yichede.yichederrpg.block.PsynergyTeleportArrayPartBlock;
import com.yichede.yichederrpg.block.PsynergyTurretBlock;
import com.yichede.yichederrpg.block.SpiritEnergyFurnaceBlock;
import com.yichede.yichederrpg.block.SpiritFarmlandInfuserBlock;
import com.yichede.yichederrpg.block.SpiritForgingAnvilBlock;
import com.yichede.yichederrpg.block.SpiritGuidingArrayBlock;
import com.yichede.yichederrpg.block.SpiritGuidingStakeBlock;
import com.yichede.yichederrpg.block.SpiritGatheringPlatformBlock;
import com.yichede.yichederrpg.block.SpiritFarmlandBlock;
import com.yichede.yichederrpg.block.SpiritPoolCoreBlock;
import com.yichede.yichederrpg.block.SpiritPoolFrameBlock;
import com.yichede.yichederrpg.block.SpiritPoolLiquidBlock;
import com.yichede.yichederrpg.block.SpiritStoneGrindingTableBlock;
import com.yichede.yichederrpg.block.SpiritOreBlock;
import com.yichede.yichederrpg.block.SpiritOreWasherBlock;
import com.yichede.yichederrpg.block.SpiritStoneLiquefierBlock;
import com.yichede.yichederrpg.block.SpiritFluidPipeBlock;
import com.yichede.yichederrpg.block.SpiritFluidPumpBlock;
import com.yichede.yichederrpg.block.SpiritTalismanAltarBlock;
import com.yichede.yichederrpg.block.SpiritVeinNodeBlock;
import com.yichede.yichederrpg.block.SpiritVeinStabilizerBlock;
import com.yichede.yichederrpg.storage.CondensedChestBlock;
import com.yichede.yichederrpg.storage.PsynergyCompressorBlock;
import com.yichede.yichederrpg.storage.StorageChestTier;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.WeatheringCopper;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.PushReaction;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredRegister;

public class ModBlocks {
    
    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(YiCheDeRPG.MOD_ID);

    public static final DeferredBlock<HerbCropBlock> BLOODBUD_HERB = BLOCKS.registerBlock("bloodbud_herb",
            HerbCropBlock::new, ModBlocks::herbProperties);

    public static final DeferredBlock<HerbCropBlock> MANADEW_FLOWER = BLOCKS.registerBlock("manadew_flower",
            HerbCropBlock::new, ModBlocks::herbProperties);

    public static final DeferredBlock<HerbCropBlock> WINDBREATH_HERB = BLOCKS.registerBlock("windbreath_herb",
            HerbCropBlock::new, ModBlocks::herbProperties);

    public static final DeferredBlock<HerbCropBlock> SPIRITROOT_HERB = BLOCKS.registerBlock("spiritroot_herb",
            HerbCropBlock::new, ModBlocks::herbProperties);

    public static final DeferredBlock<HerbCropBlock> EMBERCAP_FUNGUS = BLOCKS.registerBlock("embercap_fungus",
            HerbCropBlock::new, ModBlocks::herbProperties);

    public static final DeferredBlock<HerbCropBlock> FROSTLOTUS_FLOWER = BLOCKS.registerBlock("frostlotus_flower",
            HerbCropBlock::new, ModBlocks::herbProperties);

    public static final DeferredBlock<HerbCropBlock> THUNDERVEIN_HERB = BLOCKS.registerBlock("thundervein_herb",
            HerbCropBlock::new, ModBlocks::herbProperties);

    public static final DeferredBlock<HerbCropBlock> MOONSHADE_LEAF = BLOCKS.registerBlock("moonshade_leaf",
            HerbCropBlock::new, ModBlocks::herbProperties);

    public static final DeferredBlock<HerbCropBlock> SUNFLARE_BLOSSOM = BLOCKS.registerBlock("sunflare_blossom",
            HerbCropBlock::new, ModBlocks::herbProperties);

    public static final DeferredBlock<HerbCropBlock> EARTHMARROW_ROOT = BLOCKS.registerBlock("earthmarrow_root",
            HerbCropBlock::new, ModBlocks::herbProperties);

    public static final DeferredBlock<HerbCropBlock> JADEHEART_HERB = BLOCKS.registerBlock("jadeheart_herb",
            HerbCropBlock::new, ModBlocks::herbProperties);

    public static final DeferredBlock<HerbCropBlock> SOULBLOOM_ORCHID = BLOCKS.registerBlock("soulbloom_orchid",
            HerbCropBlock::new, ModBlocks::herbProperties);

    public static final DeferredBlock<HerbEssenceExtractorBlock> HERB_ESSENCE_EXTRACTOR = BLOCKS.registerBlock("herb_essence_extractor",
            HerbEssenceExtractorBlock::new, ModBlocks::extractorProperties);

    public static final DeferredBlock<SpiritGatheringPlatformBlock> SPIRIT_GATHERING_PLATFORM = BLOCKS.registerBlock("spirit_gathering_platform",
            SpiritGatheringPlatformBlock::new, ModBlocks::spiritPlatformProperties);


    public static final DeferredBlock<SpiritTalismanAltarBlock> SPIRIT_TALISMAN_ALTAR = BLOCKS.registerBlock("spirit_talisman_altar",
            SpiritTalismanAltarBlock::new, ModBlocks::spiritTalismanAltarProperties);

    public static final DeferredBlock<FiveDomainAltarBlock> FIVE_DOMAIN_ALTAR = BLOCKS.registerBlock("five_domain_altar",
            FiveDomainAltarBlock::new, ModBlocks::fiveDomainAltarProperties);

    public static final DeferredBlock<SpiritStoneGrindingTableBlock> SPIRIT_STONE_GRINDING_TABLE = BLOCKS.registerBlock("spirit_stone_grinding_table",
            SpiritStoneGrindingTableBlock::new, ModBlocks::spiritStoneGrindingTableProperties);

    public static final DeferredBlock<SpiritOreBlock> SPIRIT_STONE_ORE = BLOCKS.registerBlock("spirit_stone_ore",
            SpiritOreBlock::new, () -> BlockBehaviour.Properties.ofFullCopy(Blocks.IRON_ORE).strength(3.5F, 4.0F).requiresCorrectToolForDrops());

    public static final DeferredBlock<SpiritOreBlock> DEEPSLATE_SPIRIT_STONE_ORE = BLOCKS.registerBlock("deepslate_spirit_stone_ore",
            SpiritOreBlock::new, () -> BlockBehaviour.Properties.ofFullCopy(Blocks.DEEPSLATE_IRON_ORE).strength(5.0F, 4.0F).requiresCorrectToolForDrops());

    public static final DeferredBlock<SpiritOreWasherBlock> SPIRIT_ORE_WASHER = BLOCKS.registerBlock("spirit_ore_washer",
            SpiritOreWasherBlock::new, ModBlocks::oreMachineProperties);

    public static final DeferredBlock<SpiritStoneLiquefierBlock> SPIRIT_STONE_LIQUEFIER = BLOCKS.registerBlock("spirit_stone_liquefier",
            SpiritStoneLiquefierBlock::new, ModBlocks::oreMachineProperties);

    public static final DeferredBlock<SpiritFluidPipeBlock> SPIRIT_FLUID_PIPE = BLOCKS.registerBlock("spirit_fluid_pipe",
            SpiritFluidPipeBlock::new, () -> BlockBehaviour.Properties.ofFullCopy(Blocks.IRON_BLOCK)
                    .strength(2.0F, 4.0F).noOcclusion());

    public static final DeferredBlock<SpiritFluidPumpBlock> SPIRIT_FLUID_PUMP = BLOCKS.registerBlock("spirit_fluid_pump",
            SpiritFluidPumpBlock::new, () -> BlockBehaviour.Properties.ofFullCopy(Blocks.IRON_BLOCK)
                    .strength(3.0F, 5.0F).requiresCorrectToolForDrops().noOcclusion());

    public static final DeferredBlock<SpiritEnergyFurnaceBlock> SPIRIT_ENERGY_FURNACE = BLOCKS.registerBlock("spirit_energy_furnace",
            SpiritEnergyFurnaceBlock::new, ModBlocks::spiritEnergyFurnaceProperties);

    public static final DeferredBlock<PsynergyCompressorBlock> PSYNERGY_COMPRESSOR = BLOCKS.registerBlock("psynergy_compressor",
            PsynergyCompressorBlock::new, ModBlocks::psynergyCompressorProperties);

    public static final DeferredBlock<PsynergyTurretBlock> PSYNERGY_TURRET = BLOCKS.registerBlock("psynergy_turret",
            PsynergyTurretBlock::new, ModBlocks::psynergyDefenseProperties);

    public static final DeferredBlock<HubBarrierAnchorBlock> HUB_BARRIER_ANCHOR = BLOCKS.registerBlock("hub_barrier_anchor",
            HubBarrierAnchorBlock::new, ModBlocks::psynergyDefenseProperties);

    public static final DeferredBlock<PsynergyTeleportArrayBlock> PSYNERGY_TELEPORT_ARRAY = BLOCKS.registerBlock("psynergy_teleport_array",
            properties -> new PsynergyTeleportArrayBlock(false, properties), ModBlocks::psynergyTeleportArrayProperties);

    public static final DeferredBlock<PsynergyTeleportArrayBlock> BROKEN_PSYNERGY_TELEPORT_ARRAY = BLOCKS.registerBlock("broken_psynergy_teleport_array",
            properties -> new PsynergyTeleportArrayBlock(true, properties), ModBlocks::brokenPsynergyTeleportArrayProperties);

    public static final DeferredBlock<PsynergyTeleportArrayPartBlock> PSYNERGY_TELEPORT_ARRAY_PART = BLOCKS.registerBlock("psynergy_teleport_array_part",
            PsynergyTeleportArrayPartBlock::new, ModBlocks::psynergyTeleportArrayPartProperties);

    public static final DeferredBlock<CondensedChestBlock> QIANKUN_CHEST_I = BLOCKS.registerBlock("qiankun_chest_i",
            properties -> new CondensedChestBlock(StorageChestTier.QIANKUN_I, properties), ModBlocks::condensedChestProperties);

    public static final DeferredBlock<CondensedChestBlock> QIANKUN_CHEST_II = BLOCKS.registerBlock("qiankun_chest_ii",
            properties -> new CondensedChestBlock(StorageChestTier.QIANKUN_II, properties), ModBlocks::condensedChestProperties);

    public static final DeferredBlock<CondensedChestBlock> QIANKUN_CHEST_III = BLOCKS.registerBlock("qiankun_chest_iii",
            properties -> new CondensedChestBlock(StorageChestTier.QIANKUN_III, properties), ModBlocks::condensedChestProperties);

    public static final DeferredBlock<CondensedChestBlock> XUMI_CHEST_I = BLOCKS.registerBlock("xumi_chest_i",
            properties -> new CondensedChestBlock(StorageChestTier.XUMI_I, properties), ModBlocks::condensedChestProperties);

    public static final DeferredBlock<CondensedChestBlock> XUMI_CHEST_II = BLOCKS.registerBlock("xumi_chest_ii",
            properties -> new CondensedChestBlock(StorageChestTier.XUMI_II, properties), ModBlocks::condensedChestProperties);

    public static final DeferredBlock<CondensedChestBlock> XUMI_CHEST_III = BLOCKS.registerBlock("xumi_chest_iii",
            properties -> new CondensedChestBlock(StorageChestTier.XUMI_III, properties), ModBlocks::condensedChestProperties);

    public static final DeferredBlock<CondensedChestBlock> JIEZI_CHEST = BLOCKS.registerBlock("jiezi_chest",
            properties -> new CondensedChestBlock(StorageChestTier.JIEZI, properties), ModBlocks::condensedChestProperties);

    public static final DeferredBlock<SpiritForgingAnvilBlock> SPIRIT_FORGING_ANVIL = BLOCKS.registerBlock("spirit_forging_anvil",
            SpiritForgingAnvilBlock::new, ModBlocks::spiritForgingAnvilProperties);

    public static final DeferredBlock<SpiritFarmlandInfuserBlock> SPIRIT_FARMLAND_INFUSER = BLOCKS.registerBlock("spirit_farmland_infuser",
            SpiritFarmlandInfuserBlock::new, ModBlocks::spiritFarmlandInfuserProperties);

    public static final DeferredBlock<SpiritVeinStabilizerBlock> SPIRIT_VEIN_STABILIZER = BLOCKS.registerBlock("spirit_vein_stabilizer",
            SpiritVeinStabilizerBlock::new, ModBlocks::spiritVeinStabilizerProperties);

    public static final DeferredBlock<SpiritGuidingArrayBlock> SPIRIT_GUIDING_ARRAY = BLOCKS.registerBlock("spirit_guiding_array",
            SpiritGuidingArrayBlock::new, ModBlocks::spiritGuidingArrayProperties);

    public static final DeferredBlock<SpiritGuidingArrayBlock> SPIRIT_GUIDING_RELAY = BLOCKS.registerBlock("spirit_guiding_relay",
            SpiritGuidingArrayBlock::new, ModBlocks::spiritGuidingRelayProperties);

    public static final DeferredBlock<SpiritGuidingStakeBlock> SPIRIT_GUIDING_STAKE = BLOCKS.registerBlock("spirit_guiding_stake",
            SpiritGuidingStakeBlock::new, ModBlocks::spiritGuidingStakeProperties);

    public static final DeferredBlock<SpiritVeinNodeBlock> SPIRIT_VEIN_NODE = BLOCKS.registerBlock("spirit_vein_node",
            SpiritVeinNodeBlock::new, ModBlocks::spiritVeinNodeProperties);

    public static final DeferredBlock<DungeonEventCoreBlock> DUNGEON_EVENT_CORE = BLOCKS.registerBlock("dungeon_event_core",
            DungeonEventCoreBlock::new, ModBlocks::dungeonEventCoreProperties);

    public static final DeferredBlock<HubRaidCoreBlock> HUB_RAID_CORE = BLOCKS.registerBlock("hub_raid_core",
            HubRaidCoreBlock::new, ModBlocks::hubRaidCoreProperties);

    public static final DeferredBlock<SpiritPoolCoreBlock> SPIRIT_POOL_CORE = BLOCKS.registerBlock("spirit_pool_core",
            SpiritPoolCoreBlock::new, ModBlocks::spiritPoolCoreProperties);

    public static final DeferredBlock<SpiritPoolFrameBlock> SPIRIT_POOL_FRAME = BLOCKS.registerBlock("spirit_pool_frame",
            SpiritPoolFrameBlock::new, ModBlocks::spiritPoolFrameProperties);

    public static final DeferredBlock<SpiritPoolLiquidBlock> SPIRIT_POOL_LIQUID = BLOCKS.registerBlock("spirit_pool_liquid",
            SpiritPoolLiquidBlock::new, ModBlocks::spiritPoolLiquidProperties);

    public static final DeferredBlock<DormantChaosFruitTreeCoreBlock> DORMANT_CHAOS_FRUIT_TREE_CORE =
            BLOCKS.registerBlock("dormant_chaos_fruit_tree_core",
                    DormantChaosFruitTreeCoreBlock::new, ModBlocks::dormantChaosFruitTreeCoreProperties);

    public static final DeferredBlock<ChaosFruitTreePartBlock> CHAOS_FRUIT_TREE_LOG =
            BLOCKS.registerBlock("chaos_fruit_tree_log", ChaosFruitTreePartBlock::new, ModBlocks::chaosFruitTreeLogProperties);

    public static final DeferredBlock<ChaosFruitTreePartBlock> CHAOS_FRUIT_TREE_ROOTS =
            BLOCKS.registerBlock("chaos_fruit_tree_roots", ChaosFruitTreePartBlock::new, ModBlocks::chaosFruitTreeRootsProperties);

    public static final DeferredBlock<ChaosFruitTreeLeavesBlock> CHAOS_FRUIT_TREE_LEAVES =
            BLOCKS.registerBlock("chaos_fruit_tree_leaves", ChaosFruitTreeLeavesBlock::new, ModBlocks::chaosFruitTreeLeavesProperties);

    public static final DeferredBlock<ChaosDaoFruitBlock> CHAOS_DAO_FRUIT_BLOCK =
            BLOCKS.registerBlock("chaos_dao_fruit_block", ChaosDaoFruitBlock::new, ModBlocks::chaosDaoFruitBlockProperties);

    public static final DeferredBlock<ChaosFruitTreeSaplingBlock> CHAOS_FRUIT_TREE_SAPLING =
            BLOCKS.registerBlock("chaos_fruit_tree_sapling", ChaosFruitTreeSaplingBlock::new,
                    ModBlocks::chaosFruitTreeSaplingProperties);

    public static final DeferredBlock<AnimalDockingAnchorBlock> ANIMAL_DOCKING_ANCHOR = BLOCKS.registerBlock("animal_docking_anchor",
            AnimalDockingAnchorBlock::new, ModBlocks::animalDockingAnchorProperties);

    public static final DeferredBlock<SpiritFarmlandBlock> SPIRIT_FARMLAND = BLOCKS.registerBlock("spirit_farmland",
            SpiritFarmlandBlock::new, ModBlocks::spiritFarmlandProperties);

    public static final DeferredBlock<AlchemyFurnaceBlock> ROUGH_ALCHEMY_FURNACE = BLOCKS.registerBlock("rough_alchemy_furnace",
            properties -> new AlchemyFurnaceBlock(AlchemyFurnaceTier.ROUGH, properties), ModBlocks::furnaceProperties);

    public static final DeferredBlock<AlchemyFurnaceBlock> BRONZE_ALCHEMY_FURNACE = BLOCKS.registerBlock("bronze_alchemy_furnace",
            properties -> new AlchemyFurnaceBlock(AlchemyFurnaceTier.BRONZE, properties), ModBlocks::furnaceProperties);

    public static final DeferredBlock<AlchemyFurnaceBlock> BLACK_IRON_ALCHEMY_FURNACE = BLOCKS.registerBlock("black_iron_alchemy_furnace",
            properties -> new AlchemyFurnaceBlock(AlchemyFurnaceTier.BLACK_IRON, properties), ModBlocks::furnaceProperties);

    public static final DeferredBlock<AlchemyFurnaceBlock> SPIRIT_ALCHEMY_FURNACE = BLOCKS.registerBlock("spirit_alchemy_furnace",
            properties -> new AlchemyFurnaceBlock(AlchemyFurnaceTier.SPIRIT, properties), ModBlocks::furnaceProperties);

    public static final DeferredBlock<AlchemyFurnaceBlock> HEAVENLY_ALCHEMY_FURNACE = BLOCKS.registerBlock("heavenly_alchemy_furnace",
            properties -> new AlchemyFurnaceBlock(AlchemyFurnaceTier.HEAVENLY, properties), ModBlocks::furnaceProperties);

    public static final DeferredBlock<AlchemyFurnaceBlock> CHAOS_ALCHEMY_FURNACE = BLOCKS.registerBlock("chaos_alchemy_furnace",
            properties -> new AlchemyFurnaceBlock(AlchemyFurnaceTier.CHAOS, properties), () -> furnaceProperties().strength(50.0F, 1200.0F));

    private static BlockBehaviour.Properties herbProperties() {
        return BlockBehaviour.Properties.ofFullCopy(Blocks.WHEAT);
    }

    private static BlockBehaviour.Properties spiritFarmlandProperties() {
        return BlockBehaviour.Properties.ofFullCopy(Blocks.FARMLAND)
                .strength(0.8F)
                .randomTicks()
                .lightLevel(state -> state.getValue(SpiritFarmlandBlock.MOISTURE) >= SpiritFarmlandBlock.MAX_MOISTURE ? 2 : 0);
    }

    private static BlockBehaviour.Properties furnaceProperties() {
        return BlockBehaviour.Properties.ofFullCopy(Blocks.BLAST_FURNACE)
                .noOcclusion()
                .isSuffocating((state, level, pos) -> false)
                .isViewBlocking((state, level, pos, nearPlane) -> false)
                .isRedstoneConductor((state, level, pos) -> false)
                .lightLevel(state -> 4);
    }

    private static BlockBehaviour.Properties extractorProperties() {
        return BlockBehaviour.Properties.ofFullCopy(Blocks.COPPER_BLOCK.weathering().pick(WeatheringCopper.WeatherState.UNAFFECTED))
                .strength(3.0F, 6.0F)
                .noOcclusion()
                .isSuffocating((state, level, pos) -> false)
                .isViewBlocking((state, level, pos, nearPlane) -> false)
                .isRedstoneConductor((state, level, pos) -> false)
                .lightLevel(state -> 2);
    }

    private static BlockBehaviour.Properties spiritEnergyFurnaceProperties() {
        return BlockBehaviour.Properties.ofFullCopy(Blocks.BLAST_FURNACE)
                .strength(4.0F, 8.0F)
                .noOcclusion()
                .isSuffocating((state, level, pos) -> false)
                .isViewBlocking((state, level, pos, nearPlane) -> false)
                .isRedstoneConductor((state, level, pos) -> false)
                .lightLevel(state -> 4);
    }

    private static BlockBehaviour.Properties psynergyCompressorProperties() {
        return BlockBehaviour.Properties.ofFullCopy(Blocks.BLAST_FURNACE)
                .strength(4.5F, 10.0F)
                .noOcclusion()
                .isSuffocating((state, level, pos) -> false)
                .isViewBlocking((state, level, pos, nearPlane) -> false)
                .isRedstoneConductor((state, level, pos) -> false)
                .lightLevel(state -> 6);
    }

    private static BlockBehaviour.Properties psynergyDefenseProperties() {
        return BlockBehaviour.Properties.ofFullCopy(Blocks.COPPER_BLOCK.weathering().pick(WeatheringCopper.WeatherState.UNAFFECTED))
                .strength(4.0F, 9.0F)
                .noOcclusion()
                .isSuffocating((state, level, pos) -> false)
                .isViewBlocking((state, level, pos, nearPlane) -> false)
                .isRedstoneConductor((state, level, pos) -> false)
                .lightLevel(state -> 5);
    }

    private static BlockBehaviour.Properties psynergyTeleportArrayProperties() {
        return BlockBehaviour.Properties.ofFullCopy(Blocks.RESPAWN_ANCHOR)
                .strength(8.0F, 18.0F)
                .requiresCorrectToolForDrops()
                .noOcclusion()
                .pushReaction(PushReaction.IMMOVEABLE)
                .isSuffocating((state, level, pos) -> false)
                .isViewBlocking((state, level, pos, nearPlane) -> false)
                .isRedstoneConductor((state, level, pos) -> false)
                .lightLevel(state -> 11);
    }

    private static BlockBehaviour.Properties brokenPsynergyTeleportArrayProperties() {
        return psynergyTeleportArrayProperties()
                .strength(4.0F, 9.0F)
                .lightLevel(state -> 4);
    }

    private static BlockBehaviour.Properties psynergyTeleportArrayPartProperties() {
        return BlockBehaviour.Properties.ofFullCopy(Blocks.OBSIDIAN)
                .strength(8.0F, 18.0F)
                .requiresCorrectToolForDrops()
                .noLootTable()
                .noOcclusion()
                .pushReaction(PushReaction.IMMOVEABLE)
                .isSuffocating((state, level, pos) -> false)
                .isViewBlocking((state, level, pos, nearPlane) -> false)
                .isRedstoneConductor((state, level, pos) -> false);
    }

    private static BlockBehaviour.Properties condensedChestProperties() {
        return BlockBehaviour.Properties.ofFullCopy(Blocks.CHEST)
                .strength(3.0F, 8.0F)
                .noOcclusion()
                .isSuffocating((state, level, pos) -> false)
                .isViewBlocking((state, level, pos, nearPlane) -> false);
    }

    private static BlockBehaviour.Properties spiritForgingAnvilProperties() {
        return BlockBehaviour.Properties.ofFullCopy(Blocks.ANVIL)
                .strength(6.0F, 12.0F)
                .noOcclusion()
                .isSuffocating((state, level, pos) -> false)
                .isViewBlocking((state, level, pos, nearPlane) -> false)
                .isRedstoneConductor((state, level, pos) -> false)
                .lightLevel(state -> 5);
    }

    private static BlockBehaviour.Properties spiritPlatformProperties() {
        return BlockBehaviour.Properties.ofFullCopy(Blocks.AMETHYST_BLOCK)
                .strength(3.5F, 8.0F)
                .noOcclusion()
                .isSuffocating((state, level, pos) -> false)
                .isViewBlocking((state, level, pos, nearPlane) -> false)
                .isRedstoneConductor((state, level, pos) -> false)
                .lightLevel(state -> 5);
    }

    private static BlockBehaviour.Properties spiritTalismanAltarProperties() {
        return BlockBehaviour.Properties.ofFullCopy(Blocks.AMETHYST_BLOCK)
                .strength(3.5F, 8.0F)
                .noOcclusion()
                .isSuffocating((state, level, pos) -> false)
                .isViewBlocking((state, level, pos, nearPlane) -> false)
                .isRedstoneConductor((state, level, pos) -> false)
                .lightLevel(state -> 6);
    }

    private static BlockBehaviour.Properties fiveDomainAltarProperties() {
        return BlockBehaviour.Properties.ofFullCopy(Blocks.RESPAWN_ANCHOR)
                .strength(5.5F, 18.0F)
                .noOcclusion()
                .isSuffocating((state, level, pos) -> false)
                .isViewBlocking((state, level, pos, nearPlane) -> false)
                .isRedstoneConductor((state, level, pos) -> false)
                .lightLevel(state -> 12);
    }

    private static BlockBehaviour.Properties spiritStoneGrindingTableProperties() {
        return BlockBehaviour.Properties.ofFullCopy(Blocks.AMETHYST_BLOCK)
                .strength(3.5F, 8.0F)
                .noOcclusion()
                .isSuffocating((state, level, pos) -> false)
                .isViewBlocking((state, level, pos, nearPlane) -> false)
                .isRedstoneConductor((state, level, pos) -> false)
                .lightLevel(state -> 4);
    }

    private static BlockBehaviour.Properties oreMachineProperties() {
        return BlockBehaviour.Properties.ofFullCopy(Blocks.BLAST_FURNACE)
                .strength(4.5F, 9.0F)
                .requiresCorrectToolForDrops()
                .noOcclusion()
                .isSuffocating((state, level, pos) -> false)
                .isViewBlocking((state, level, pos, nearPlane) -> false)
                .isRedstoneConductor((state, level, pos) -> false)
                .lightLevel(state -> 5);
    }

    private static BlockBehaviour.Properties spiritFarmlandInfuserProperties() {
        return BlockBehaviour.Properties.ofFullCopy(Blocks.AMETHYST_BLOCK)
                .strength(3.5F, 8.0F)
                .noOcclusion()
                .isSuffocating((state, level, pos) -> false)
                .isViewBlocking((state, level, pos, nearPlane) -> false)
                .isRedstoneConductor((state, level, pos) -> false)
                .lightLevel(state -> 5);
    }

    private static BlockBehaviour.Properties spiritVeinStabilizerProperties() {
        return BlockBehaviour.Properties.ofFullCopy(Blocks.AMETHYST_BLOCK)
                .strength(3.5F, 8.0F)
                .noOcclusion()
                .isSuffocating((state, level, pos) -> false)
                .isViewBlocking((state, level, pos, nearPlane) -> false)
                .isRedstoneConductor((state, level, pos) -> false)
                .lightLevel(state -> 6);
    }

    private static BlockBehaviour.Properties spiritGuidingArrayProperties() {
        return BlockBehaviour.Properties.ofFullCopy(Blocks.AMETHYST_BLOCK)
                .strength(1.8F, 4.0F)
                .noOcclusion()
                .isSuffocating((state, level, pos) -> false)
                .isViewBlocking((state, level, pos, nearPlane) -> false)
                .isRedstoneConductor((state, level, pos) -> false)
                .lightLevel(state -> 3);
    }

    private static BlockBehaviour.Properties spiritGuidingRelayProperties() {
        return BlockBehaviour.Properties.ofFullCopy(Blocks.AMETHYST_BLOCK)
                .strength(2.4F, 5.0F)
                .noOcclusion()
                .isSuffocating((state, level, pos) -> false)
                .isViewBlocking((state, level, pos, nearPlane) -> false)
                .isRedstoneConductor((state, level, pos) -> false)
                .lightLevel(state -> 6);
    }

    private static BlockBehaviour.Properties spiritGuidingStakeProperties() {
        return BlockBehaviour.Properties.ofFullCopy(Blocks.AMETHYST_BLOCK)
                .strength(2.0F, 4.5F)
                .noOcclusion()
                .isSuffocating((state, level, pos) -> false)
                .isViewBlocking((state, level, pos, nearPlane) -> false)
                .isRedstoneConductor((state, level, pos) -> false)
                .lightLevel(state -> 4);
    }

    private static BlockBehaviour.Properties spiritVeinNodeProperties() {
        return BlockBehaviour.Properties.ofFullCopy(Blocks.AMETHYST_BLOCK)
                .strength(-1.0F, 3_600_000.0F)
                .noLootTable()
                .noOcclusion()
                .pushReaction(PushReaction.IMMOVEABLE)
                .isSuffocating((state, level, pos) -> false)
                .isViewBlocking((state, level, pos, nearPlane) -> false)
                .isRedstoneConductor((state, level, pos) -> false)
                .lightLevel(state -> 14);
    }

    private static BlockBehaviour.Properties dungeonEventCoreProperties() {
        return BlockBehaviour.Properties.ofFullCopy(Blocks.SEA_LANTERN)
                .strength(0.8F, 6.0F)
                .noLootTable()
                .noOcclusion()
                .pushReaction(PushReaction.IMMOVEABLE)
                .isSuffocating((state, level, pos) -> false)
                .isViewBlocking((state, level, pos, nearPlane) -> false)
                .isRedstoneConductor((state, level, pos) -> false)
                .lightLevel(state -> 15);
    }

    private static BlockBehaviour.Properties hubRaidCoreProperties() {
        return BlockBehaviour.Properties.ofFullCopy(Blocks.RESPAWN_ANCHOR)
                .strength(-1.0F, 3_600_000.0F)
                .noLootTable()
                .noCollision()
                .noOcclusion()
                .pushReaction(PushReaction.IMMOVEABLE)
                .isSuffocating((state, level, pos) -> false)
                .isViewBlocking((state, level, pos, nearPlane) -> false)
                .isRedstoneConductor((state, level, pos) -> false)
                .lightLevel(state -> 15);
    }

    private static BlockBehaviour.Properties spiritPoolCoreProperties() {
        return BlockBehaviour.Properties.ofFullCopy(Blocks.LODESTONE)
                .strength(-1.0F, 3_600_000.0F)
                .noLootTable()
                .noOcclusion()
                .pushReaction(PushReaction.IMMOVEABLE)
                .isSuffocating((state, level, pos) -> false)
                .isViewBlocking((state, level, pos, nearPlane) -> false)
                .isRedstoneConductor((state, level, pos) -> false)
                .lightLevel(state -> 12);
    }

    private static BlockBehaviour.Properties spiritPoolFrameProperties() {
        return BlockBehaviour.Properties.ofFullCopy(Blocks.POLISHED_DEEPSLATE)
                .strength(-1.0F, 3_600_000.0F)
                .noLootTable()
                .noOcclusion()
                .pushReaction(PushReaction.IMMOVEABLE)
                .isSuffocating((state, level, pos) -> false)
                .isViewBlocking((state, level, pos, nearPlane) -> false)
                .isRedstoneConductor((state, level, pos) -> false)
                .lightLevel(state -> 4);
    }

    private static BlockBehaviour.Properties spiritPoolLiquidProperties() {
        return BlockBehaviour.Properties.ofFullCopy(Blocks.STAINED_GLASS.pick(DyeColor.LIGHT_BLUE))
                .strength(-1.0F, 3_600_000.0F)
                .noLootTable()
                .noCollision()
                .noOcclusion()
                .pushReaction(PushReaction.IMMOVEABLE)
                .isSuffocating((state, level, pos) -> false)
                .isViewBlocking((state, level, pos, nearPlane) -> false)
                .isRedstoneConductor((state, level, pos) -> false)
                .lightLevel(state -> 8);
    }

    private static BlockBehaviour.Properties dormantChaosFruitTreeCoreProperties() {
        return BlockBehaviour.Properties.ofFullCopy(Blocks.LODESTONE)
                .strength(-1.0F, 3_600_000.0F)
                .noLootTable()
                .noOcclusion()
                .pushReaction(PushReaction.IMMOVEABLE)
                .isSuffocating((state, level, pos) -> false)
                .isViewBlocking((state, level, pos, nearPlane) -> false)
                .isRedstoneConductor((state, level, pos) -> false)
                .lightLevel(state -> state.getValue(DormantChaosFruitTreeCoreBlock.AWAKENED)
                        && state.getValue(DormantChaosFruitTreeCoreBlock.VITAL) ? 9 : 4);
    }

    private static BlockBehaviour.Properties chaosFruitTreeLogProperties() {
        return BlockBehaviour.Properties.ofFullCopy(Blocks.CHERRY_LOG)
                .strength(100.0F, 2400.0F)
                .lightLevel(state -> 2);
    }

    private static BlockBehaviour.Properties chaosFruitTreeRootsProperties() {
        return BlockBehaviour.Properties.ofFullCopy(Blocks.MANGROVE_ROOTS)
                .strength(100.0F, 2400.0F)
                .lightLevel(state -> 2);
    }

    private static BlockBehaviour.Properties chaosFruitTreeLeavesProperties() {
        return BlockBehaviour.Properties.ofFullCopy(Blocks.AZALEA_LEAVES)
                .strength(0.25F)
                .randomTicks()
                .noOcclusion()
                .isSuffocating((state, level, pos) -> false)
                .isViewBlocking((state, level, pos, nearPlane) -> false)
                .lightLevel(state -> 3);
    }

    private static BlockBehaviour.Properties chaosDaoFruitBlockProperties() {
        return BlockBehaviour.Properties.ofFullCopy(Blocks.AMETHYST_CLUSTER)
                .strength(0.3F)
                .randomTicks()
                .noCollision()
                .noOcclusion()
                .isSuffocating((state, level, pos) -> false)
                .isViewBlocking((state, level, pos, nearPlane) -> false)
                .lightLevel(state -> state.getValue(ChaosDaoFruitBlock.MATURE) ? 8 : 3);
    }

    private static BlockBehaviour.Properties chaosFruitTreeSaplingProperties() {
        return BlockBehaviour.Properties.ofFullCopy(Blocks.OAK_SAPLING)
                .randomTicks()
                .noCollision()
                .noOcclusion()
                .lightLevel(state -> 2);
    }

    private static BlockBehaviour.Properties animalDockingAnchorProperties() {
        return BlockBehaviour.Properties.ofFullCopy(Blocks.LODESTONE)
                .noOcclusion()
                .strength(3.0F, 8.0F)
                .lightLevel(state -> 10);
    }
    
}

