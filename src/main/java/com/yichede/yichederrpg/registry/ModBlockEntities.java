package com.yichede.yichederrpg.registry;

import com.yichede.yichederrpg.YiCheDeRPG;
import com.yichede.yichederrpg.blockentity.AlchemyFurnaceBlockEntity;
import com.yichede.yichederrpg.blockentity.DormantChaosFruitTreeCoreBlockEntity;
import com.yichede.yichederrpg.blockentity.FiveDomainAltarBlockEntity;
import com.yichede.yichederrpg.blockentity.HubRaidCoreBlockEntity;
import com.yichede.yichederrpg.blockentity.SpiritEnergyFurnaceBlockEntity;
import com.yichede.yichederrpg.blockentity.HerbEssenceExtractorBlockEntity;
import com.yichede.yichederrpg.blockentity.PsynergyTeleportArrayBlockEntity;
import com.yichede.yichederrpg.blockentity.PsynergyTurretBlockEntity;
import com.yichede.yichederrpg.blockentity.SpiritForgingAnvilBlockEntity;
import com.yichede.yichederrpg.blockentity.SpiritPoolBlockEntity;
import com.yichede.yichederrpg.blockentity.SpiritFarmlandInfuserBlockEntity;
import com.yichede.yichederrpg.blockentity.SpiritGatheringPlatformBlockEntity;
import com.yichede.yichederrpg.blockentity.SpiritStoneGrindingTableBlockEntity;
import com.yichede.yichederrpg.blockentity.SpiritOreWasherBlockEntity;
import com.yichede.yichederrpg.blockentity.SpiritStoneLiquefierBlockEntity;
import com.yichede.yichederrpg.blockentity.SpiritFluidPipeBlockEntity;
import com.yichede.yichederrpg.blockentity.SpiritFluidPumpBlockEntity;
import com.yichede.yichederrpg.blockentity.SpiritTalismanAltarBlockEntity;
import com.yichede.yichederrpg.blockentity.SpiritVeinStabilizerBlockEntity;
import com.yichede.yichederrpg.storage.CondensedChestBlockEntity;
import com.yichede.yichederrpg.storage.PsynergyCompressorBlockEntity;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.Container;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.transfer.item.VanillaContainerWrapper;
import net.neoforged.neoforge.transfer.fluid.ItemAccessFluidHandler;
import com.yichede.yichederrpg.item.SpiritFluidTankItem;

public class ModBlockEntities {
    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITY_TYPES =
            DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, YiCheDeRPG.MOD_ID);

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<AlchemyFurnaceBlockEntity>> ALCHEMY_FURNACE =
            BLOCK_ENTITY_TYPES.register("alchemy_furnace", () -> new BlockEntityType<>(
                    AlchemyFurnaceBlockEntity::new,
                    ModBlocks.ROUGH_ALCHEMY_FURNACE.get(),
                    ModBlocks.BRONZE_ALCHEMY_FURNACE.get(),
                    ModBlocks.BLACK_IRON_ALCHEMY_FURNACE.get(),
                    ModBlocks.SPIRIT_ALCHEMY_FURNACE.get(),
                    ModBlocks.HEAVENLY_ALCHEMY_FURNACE.get(),
                    ModBlocks.CHAOS_ALCHEMY_FURNACE.get()
            ));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<HerbEssenceExtractorBlockEntity>> HERB_ESSENCE_EXTRACTOR =
            BLOCK_ENTITY_TYPES.register("herb_essence_extractor", () -> new BlockEntityType<>(
                    HerbEssenceExtractorBlockEntity::new,
                    ModBlocks.HERB_ESSENCE_EXTRACTOR.get()
            ));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<SpiritGatheringPlatformBlockEntity>> SPIRIT_GATHERING_PLATFORM =
            BLOCK_ENTITY_TYPES.register("spirit_gathering_platform", () -> new BlockEntityType<>(
                    SpiritGatheringPlatformBlockEntity::new,
                    ModBlocks.SPIRIT_GATHERING_PLATFORM.get()
            ));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<SpiritStoneGrindingTableBlockEntity>> SPIRIT_STONE_GRINDING_TABLE =
            BLOCK_ENTITY_TYPES.register("spirit_stone_grinding_table", () -> new BlockEntityType<>(
                    SpiritStoneGrindingTableBlockEntity::new,
                    ModBlocks.SPIRIT_STONE_GRINDING_TABLE.get()
            ));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<SpiritOreWasherBlockEntity>> SPIRIT_ORE_WASHER =
            BLOCK_ENTITY_TYPES.register("spirit_ore_washer", () -> new BlockEntityType<>(
                    SpiritOreWasherBlockEntity::new, ModBlocks.SPIRIT_ORE_WASHER.get()));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<SpiritStoneLiquefierBlockEntity>> SPIRIT_STONE_LIQUEFIER =
            BLOCK_ENTITY_TYPES.register("spirit_stone_liquefier", () -> new BlockEntityType<>(
                    SpiritStoneLiquefierBlockEntity::new, ModBlocks.SPIRIT_STONE_LIQUEFIER.get()));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<SpiritFluidPipeBlockEntity>> SPIRIT_FLUID_PIPE =
            BLOCK_ENTITY_TYPES.register("spirit_fluid_pipe", () -> new BlockEntityType<>(
                    SpiritFluidPipeBlockEntity::new, ModBlocks.SPIRIT_FLUID_PIPE.get()));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<SpiritFluidPumpBlockEntity>> SPIRIT_FLUID_PUMP =
            BLOCK_ENTITY_TYPES.register("spirit_fluid_pump", () -> new BlockEntityType<>(
                    SpiritFluidPumpBlockEntity::new, ModBlocks.SPIRIT_FLUID_PUMP.get()));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<SpiritTalismanAltarBlockEntity>> SPIRIT_TALISMAN_ALTAR =
            BLOCK_ENTITY_TYPES.register("spirit_talisman_altar", () -> new BlockEntityType<>(
                    SpiritTalismanAltarBlockEntity::new,
                    ModBlocks.SPIRIT_TALISMAN_ALTAR.get()
            ));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<FiveDomainAltarBlockEntity>> FIVE_DOMAIN_ALTAR =
            BLOCK_ENTITY_TYPES.register("five_domain_altar", () -> new BlockEntityType<>(
                    FiveDomainAltarBlockEntity::new,
                    ModBlocks.FIVE_DOMAIN_ALTAR.get()
            ));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<SpiritEnergyFurnaceBlockEntity>> SPIRIT_ENERGY_FURNACE =
            BLOCK_ENTITY_TYPES.register("spirit_energy_furnace", () -> new BlockEntityType<>(
                    SpiritEnergyFurnaceBlockEntity::new,
                    ModBlocks.SPIRIT_ENERGY_FURNACE.get()
            ));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<PsynergyTurretBlockEntity>> PSYNERGY_TURRET =
            BLOCK_ENTITY_TYPES.register("psynergy_turret", () -> new BlockEntityType<>(
                    PsynergyTurretBlockEntity::new,
                    ModBlocks.PSYNERGY_TURRET.get()
            ));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<PsynergyCompressorBlockEntity>> PSYNERGY_COMPRESSOR =
            BLOCK_ENTITY_TYPES.register("psynergy_compressor", () -> new BlockEntityType<>(
                    PsynergyCompressorBlockEntity::new,
                    ModBlocks.PSYNERGY_COMPRESSOR.get()
            ));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<PsynergyTeleportArrayBlockEntity>> PSYNERGY_TELEPORT_ARRAY =
            BLOCK_ENTITY_TYPES.register("psynergy_teleport_array", () -> new BlockEntityType<>(
                    PsynergyTeleportArrayBlockEntity::new,
                    ModBlocks.PSYNERGY_TELEPORT_ARRAY.get(),
                    ModBlocks.BROKEN_PSYNERGY_TELEPORT_ARRAY.get()
            ));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<HubRaidCoreBlockEntity>> HUB_RAID_CORE =
            BLOCK_ENTITY_TYPES.register("hub_raid_core", () -> new BlockEntityType<>(
                    HubRaidCoreBlockEntity::new,
                    ModBlocks.HUB_RAID_CORE.get()
            ));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<CondensedChestBlockEntity>> CONDENSED_CHEST =
            BLOCK_ENTITY_TYPES.register("condensed_chest", () -> new BlockEntityType<>(
                    CondensedChestBlockEntity::new,
                    ModBlocks.QIANKUN_CHEST_I.get(),
                    ModBlocks.QIANKUN_CHEST_II.get(),
                    ModBlocks.QIANKUN_CHEST_III.get(),
                    ModBlocks.XUMI_CHEST_I.get(),
                    ModBlocks.XUMI_CHEST_II.get(),
                    ModBlocks.XUMI_CHEST_III.get(),
                    ModBlocks.JIEZI_CHEST.get()
            ));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<SpiritForgingAnvilBlockEntity>> SPIRIT_FORGING_ANVIL =
            BLOCK_ENTITY_TYPES.register("spirit_forging_anvil", () -> new BlockEntityType<>(
                    SpiritForgingAnvilBlockEntity::new,
                    ModBlocks.SPIRIT_FORGING_ANVIL.get()
            ));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<SpiritFarmlandInfuserBlockEntity>> SPIRIT_FARMLAND_INFUSER =
            BLOCK_ENTITY_TYPES.register("spirit_farmland_infuser", () -> new BlockEntityType<>(
                    SpiritFarmlandInfuserBlockEntity::new,
                    ModBlocks.SPIRIT_FARMLAND_INFUSER.get()
            ));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<SpiritVeinStabilizerBlockEntity>> SPIRIT_VEIN_STABILIZER =
            BLOCK_ENTITY_TYPES.register("spirit_vein_stabilizer", () -> new BlockEntityType<>(
                    SpiritVeinStabilizerBlockEntity::new,
                    ModBlocks.SPIRIT_VEIN_STABILIZER.get()
            ));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<SpiritPoolBlockEntity>> SPIRIT_POOL =
            BLOCK_ENTITY_TYPES.register("spirit_pool", () -> new BlockEntityType<>(
                    SpiritPoolBlockEntity::new,
                    ModBlocks.SPIRIT_POOL_CORE.get()
            ));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<DormantChaosFruitTreeCoreBlockEntity>> DORMANT_CHAOS_FRUIT_TREE_CORE =
            BLOCK_ENTITY_TYPES.register("dormant_chaos_fruit_tree_core", () -> new BlockEntityType<>(
                    DormantChaosFruitTreeCoreBlockEntity::new,
                    ModBlocks.DORMANT_CHAOS_FRUIT_TREE_CORE.get()
            ));

    public static void registerCapabilities(RegisterCapabilitiesEvent event) {
        event.registerItem(Capabilities.Fluid.ITEM, (stack, access) -> new ItemAccessFluidHandler(
                access, ModDataComponents.SPIRIT_FLUID_CONTENT.get(), SpiritFluidTankItem.CAPACITY) {
            @Override
            public boolean isValid(int slot, net.neoforged.neoforge.transfer.fluid.FluidResource resource) {
                return !resource.isEmpty();
            }
        }, ModItems.SPIRIT_FLUID_TANK.get());

        event.registerBlock(Capabilities.Item.BLOCK, (level, pos, state, blockEntity, side) -> {
            Container container = ChestBlock.getContainer((ChestBlock) state.getBlock(), state, level, pos, true);
            return container == null ? null : VanillaContainerWrapper.of(container);
        },
                ModBlocks.QIANKUN_CHEST_I.get(),
                ModBlocks.QIANKUN_CHEST_II.get(),
                ModBlocks.QIANKUN_CHEST_III.get(),
                ModBlocks.XUMI_CHEST_I.get(),
                ModBlocks.XUMI_CHEST_II.get(),
                ModBlocks.XUMI_CHEST_III.get(),
                ModBlocks.JIEZI_CHEST.get());

        event.registerBlockEntity(Capabilities.Item.BLOCK, SPIRIT_ORE_WASHER.get(),
                (blockEntity, side) -> VanillaContainerWrapper.of(blockEntity));
        event.registerBlockEntity(Capabilities.Item.BLOCK, SPIRIT_STONE_LIQUEFIER.get(),
                (blockEntity, side) -> VanillaContainerWrapper.of(blockEntity));
        event.registerBlockEntity(Capabilities.Fluid.BLOCK, SPIRIT_ORE_WASHER.get(),
                SpiritOreWasherBlockEntity::fluidHandler);
        event.registerBlockEntity(Capabilities.Fluid.BLOCK, SPIRIT_STONE_LIQUEFIER.get(),
                SpiritStoneLiquefierBlockEntity::fluidHandler);
        event.registerBlockEntity(Capabilities.Fluid.BLOCK, SPIRIT_FLUID_PUMP.get(),
                SpiritFluidPumpBlockEntity::fluidHandler);
    }
}
