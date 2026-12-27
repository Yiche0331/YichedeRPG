package com.yichede.yichederrpg.warship;

import com.yichede.yichederrpg.YiCheDeRPG;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.flag.FeatureFlagSet;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.transfer.item.VanillaContainerWrapper;

public final class WarshipContent {
    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(YiCheDeRPG.MOD_ID);
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(YiCheDeRPG.MOD_ID);
    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES =
            DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, YiCheDeRPG.MOD_ID);
    public static final DeferredRegister<CreativeModeTab> TABS =
            DeferredRegister.create(Registries.CREATIVE_MODE_TAB, YiCheDeRPG.MOD_ID);
    public static final DeferredRegister<EntityType<?>> ENTITIES =
            DeferredRegister.create(Registries.ENTITY_TYPE, YiCheDeRPG.MOD_ID);
    public static final DeferredRegister<MenuType<?>> MENUS =
            DeferredRegister.create(Registries.MENU, YiCheDeRPG.MOD_ID);

    public static final DeferredBlock<WarshipDockMarkerBlock> DOCK_MARKER =
            BLOCKS.registerBlock("warship_dock_marker", WarshipDockMarkerBlock::new,
                    () -> machineProperties().noOcclusion());
    public static final DeferredBlock<Block> DOCK_SUPPORT =
            BLOCKS.registerBlock("warship_dock_support", Block::new,
                    () -> BlockBehaviour.Properties.ofFullCopy(Blocks.IRON_BLOCK).strength(5.0F, 10.0F).noOcclusion());
    public static final DeferredBlock<WarshipCoreBlock> CORE =
            BLOCKS.registerBlock("spirit_warship_core", WarshipCoreBlock::new,
                    WarshipContent::machineProperties);
    public static final DeferredBlock<WarshipHelmBlock> HELM =
            BLOCKS.registerBlock("spirit_warship_helm", WarshipHelmBlock::new,
                    () -> machineProperties().noOcclusion());
    public static final DeferredBlock<WarshipFuelTankBlock> FUEL_TANK =
            BLOCKS.registerBlock("warship_fuel_tank", WarshipFuelTankBlock::new,
                    WarshipContent::machineProperties);
    public static final DeferredBlock<Block> FUEL_RACK =
            BLOCKS.registerBlock("warship_fuel_rack", Block::new,
                    () -> machineProperties().noOcclusion());
    public static final DeferredBlock<WarshipShieldGeneratorBlock> SHIELD_GENERATOR =
            BLOCKS.registerBlock("warship_shield_generator", WarshipShieldGeneratorBlock::new,
                    () -> machineProperties().noOcclusion());
    public static final DeferredBlock<WarshipShieldPartBlock> SHIELD_GENERATOR_PART =
            BLOCKS.registerBlock("warship_shield_generator_part", WarshipShieldPartBlock::new,
                    () -> machineProperties().noLootTable().noOcclusion());
    public static final DeferredBlock<WarshipWeaponBlock> RAILGUN =
            weapon("warship_railgun", WarshipWeaponType.RAILGUN);
    public static final DeferredBlock<WarshipWeaponBlock> PULSE_CANNON =
            weapon("warship_pulse_cannon", WarshipWeaponType.PULSE_CANNON);
    public static final DeferredBlock<WarshipWeaponBlock> MISSILE_LAUNCHER =
            weapon("warship_missile_launcher", WarshipWeaponType.MISSILE_LAUNCHER);
    public static final DeferredBlock<WarshipWeaponBlock> POINT_DEFENSE =
            weapon("warship_point_defense", WarshipWeaponType.POINT_DEFENSE);
    public static final DeferredBlock<WarshipWeaponPartBlock> WEAPON_PART =
            BLOCKS.registerBlock("warship_weapon_part", WarshipWeaponPartBlock::new,
                    () -> machineProperties().noLootTable().noOcclusion());

    public static final DeferredBlock<WarshipEngineBlock> ENGINE_LOW = engine("spirit_warship_engine_low",
            WarshipEngineTier.LOW);
    public static final DeferredBlock<WarshipEngineBlock> ENGINE_MIDDLE = engine("spirit_warship_engine_middle",
            WarshipEngineTier.MIDDLE);
    public static final DeferredBlock<WarshipEngineBlock> ENGINE_HIGH = engine("spirit_warship_engine_high",
            WarshipEngineTier.HIGH);
    public static final DeferredBlock<WarshipEngineBlock> ENGINE_PEAK = engine("spirit_warship_engine_peak",
            WarshipEngineTier.PEAK);
    public static final DeferredBlock<WarshipEngineBlock> ENGINE_HEAVENLY = engine(
            "spirit_warship_engine_heavenly", WarshipEngineTier.HEAVENLY);

    public static final DeferredItem<BlockItem> DOCK_MARKER_ITEM =
            ITEMS.registerSimpleBlockItem("warship_dock_marker", DOCK_MARKER);
    public static final DeferredItem<BlockItem> DOCK_SUPPORT_ITEM =
            ITEMS.registerSimpleBlockItem("warship_dock_support", DOCK_SUPPORT);
    public static final DeferredItem<BlockItem> CORE_ITEM =
            ITEMS.registerSimpleBlockItem("spirit_warship_core", CORE);
    public static final DeferredItem<BlockItem> HELM_ITEM =
            ITEMS.registerSimpleBlockItem("spirit_warship_helm", HELM);
    public static final DeferredItem<BlockItem> FUEL_TANK_ITEM =
            ITEMS.registerSimpleBlockItem("warship_fuel_tank", FUEL_TANK);
    public static final DeferredItem<BlockItem> FUEL_RACK_ITEM =
            ITEMS.registerSimpleBlockItem("warship_fuel_rack", FUEL_RACK);
    public static final DeferredItem<BlockItem> SHIELD_GENERATOR_ITEM =
            ITEMS.registerSimpleBlockItem("warship_shield_generator", SHIELD_GENERATOR);
    public static final DeferredItem<BlockItem> RAILGUN_ITEM =
            ITEMS.registerSimpleBlockItem("warship_railgun", RAILGUN);
    public static final DeferredItem<BlockItem> PULSE_CANNON_ITEM =
            ITEMS.registerSimpleBlockItem("warship_pulse_cannon", PULSE_CANNON);
    public static final DeferredItem<BlockItem> MISSILE_LAUNCHER_ITEM =
            ITEMS.registerSimpleBlockItem("warship_missile_launcher", MISSILE_LAUNCHER);
    public static final DeferredItem<BlockItem> POINT_DEFENSE_ITEM =
            ITEMS.registerSimpleBlockItem("warship_point_defense", POINT_DEFENSE);
    public static final DeferredItem<Item> RAILGUN_SHELL =
            ITEMS.registerSimpleItem("warship_railgun_shell", properties -> properties.stacksTo(16));
    public static final DeferredItem<Item> WARSHIP_MISSILE =
            ITEMS.registerSimpleItem("warship_missile", properties -> properties.stacksTo(16));
    public static final DeferredItem<BlockItem> ENGINE_LOW_ITEM =
            ITEMS.registerSimpleBlockItem("spirit_warship_engine_low", ENGINE_LOW);
    public static final DeferredItem<BlockItem> ENGINE_MIDDLE_ITEM =
            ITEMS.registerSimpleBlockItem("spirit_warship_engine_middle", ENGINE_MIDDLE);
    public static final DeferredItem<BlockItem> ENGINE_HIGH_ITEM =
            ITEMS.registerSimpleBlockItem("spirit_warship_engine_high", ENGINE_HIGH);
    public static final DeferredItem<BlockItem> ENGINE_PEAK_ITEM =
            ITEMS.registerSimpleBlockItem("spirit_warship_engine_peak", ENGINE_PEAK);
    public static final DeferredItem<BlockItem> ENGINE_HEAVENLY_ITEM =
            ITEMS.registerSimpleBlockItem("spirit_warship_engine_heavenly", ENGINE_HEAVENLY);

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<WarshipCoreBlockEntity>> CORE_BLOCK_ENTITY =
            BLOCK_ENTITIES.register("spirit_warship_core", () -> new BlockEntityType<>(
                    WarshipCoreBlockEntity::new, CORE.get()));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<WarshipEngineBlockEntity>> ENGINE_BLOCK_ENTITY =
            BLOCK_ENTITIES.register("spirit_warship_engine", () -> new BlockEntityType<>(
                    WarshipEngineBlockEntity::new,
                    ENGINE_LOW.get(), ENGINE_MIDDLE.get(), ENGINE_HIGH.get(), ENGINE_PEAK.get(), ENGINE_HEAVENLY.get()));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<WarshipFuelTankBlockEntity>> FUEL_TANK_BLOCK_ENTITY =
            BLOCK_ENTITIES.register("warship_fuel_tank", () -> new BlockEntityType<>(
                    WarshipFuelTankBlockEntity::new, FUEL_TANK.get()));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<WarshipWeaponBlockEntity>> WEAPON_BLOCK_ENTITY =
            BLOCK_ENTITIES.register("warship_weapon", () -> new BlockEntityType<>(
                    WarshipWeaponBlockEntity::new,
                    RAILGUN.get(), PULSE_CANNON.get(), MISSILE_LAUNCHER.get(), POINT_DEFENSE.get()));
    public static final DeferredHolder<MenuType<?>, MenuType<WarshipCoreMenu>> CORE_MENU =
            MENUS.register("warship_core", () -> new MenuType<>(WarshipCoreMenu::new, FeatureFlagSet.of()));
    public static final DeferredHolder<EntityType<?>, EntityType<SpiritWarshipEntity>> WARSHIP_ENTITY =
            ENTITIES.register("spirit_warship", () -> EntityType.Builder
                    .<SpiritWarshipEntity>of(SpiritWarshipEntity::new, MobCategory.MISC)
                    .sized(1.0F, 1.0F)
                    .clientTrackingRange(16)
                    .updateInterval(1)
                    .build(ResourceKey.create(Registries.ENTITY_TYPE,
                            Identifier.fromNamespaceAndPath(YiCheDeRPG.MOD_ID, "spirit_warship"))));
    public static final DeferredHolder<EntityType<?>, EntityType<WarshipWeaponMountEntity>> WEAPON_MOUNT_ENTITY =
            ENTITIES.register("warship_weapon_mount", () -> EntityType.Builder
                    .<WarshipWeaponMountEntity>of(WarshipWeaponMountEntity::new, MobCategory.MISC)
                    .sized(1.0F, 1.0F)
                    .clientTrackingRange(24)
                    .updateInterval(1)
                    .build(ResourceKey.create(Registries.ENTITY_TYPE,
                            Identifier.fromNamespaceAndPath(YiCheDeRPG.MOD_ID, "warship_weapon_mount"))));
    public static final DeferredHolder<EntityType<?>, EntityType<WarshipProjectileEntity>> WEAPON_PROJECTILE =
            ENTITIES.register("warship_projectile", () -> EntityType.Builder
                    .<WarshipProjectileEntity>of(WarshipProjectileEntity::new, MobCategory.MISC)
                    .sized(0.35F, 0.35F)
                    .clientTrackingRange(32)
                    .updateInterval(1)
                    .build(ResourceKey.create(Registries.ENTITY_TYPE,
                            Identifier.fromNamespaceAndPath(YiCheDeRPG.MOD_ID, "warship_projectile"))));

    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> WARSHIP_TAB =
            TABS.register("warship_tab", () -> CreativeModeTab.builder()
                    .title(Component.translatable("itemGroup.yichederrpg.warship_tab"))
                    .icon(() -> new ItemStack(CORE_ITEM.get()))
                    .displayItems((parameters, output) -> {
                        output.accept(DOCK_MARKER_ITEM.get());
                        output.accept(DOCK_SUPPORT_ITEM.get());
                        output.accept(CORE_ITEM.get());
                        output.accept(HELM_ITEM.get());
                        output.accept(FUEL_TANK_ITEM.get());
                        output.accept(FUEL_RACK_ITEM.get());
                        output.accept(SHIELD_GENERATOR_ITEM.get());
                        output.accept(RAILGUN_ITEM.get());
                        output.accept(PULSE_CANNON_ITEM.get());
                        output.accept(MISSILE_LAUNCHER_ITEM.get());
                        output.accept(POINT_DEFENSE_ITEM.get());
                        output.accept(RAILGUN_SHELL.get());
                        output.accept(WARSHIP_MISSILE.get());
                        output.accept(ENGINE_LOW_ITEM.get());
                        output.accept(ENGINE_MIDDLE_ITEM.get());
                        output.accept(ENGINE_HIGH_ITEM.get());
                        output.accept(ENGINE_PEAK_ITEM.get());
                        output.accept(ENGINE_HEAVENLY_ITEM.get());
                    }).build());

    private WarshipContent() {
    }

    public static void register(IEventBus eventBus) {
        BLOCKS.register(eventBus);
        ITEMS.register(eventBus);
        BLOCK_ENTITIES.register(eventBus);
        ENTITIES.register(eventBus);
        MENUS.register(eventBus);
        TABS.register(eventBus);
    }

    public static void registerCapabilities(RegisterCapabilitiesEvent event) {
        event.registerBlockEntity(Capabilities.Item.BLOCK, CORE_BLOCK_ENTITY.get(),
                (blockEntity, side) -> VanillaContainerWrapper.of(blockEntity));
        event.registerBlockEntity(Capabilities.Fluid.BLOCK, CORE_BLOCK_ENTITY.get(),
                (blockEntity, side) -> blockEntity.fluidHandler());
        event.registerBlockEntity(Capabilities.Fluid.BLOCK, FUEL_TANK_BLOCK_ENTITY.get(),
                WarshipFuelTankBlockEntity::fluidHandler);
        event.registerBlockEntity(Capabilities.Item.BLOCK, WEAPON_BLOCK_ENTITY.get(),
                (blockEntity, side) -> VanillaContainerWrapper.of(blockEntity));
    }

    private static DeferredBlock<WarshipEngineBlock> engine(String name, WarshipEngineTier tier) {
        return BLOCKS.registerBlock(name, properties -> new WarshipEngineBlock(tier, properties),
                WarshipContent::machineProperties);
    }

    private static DeferredBlock<WarshipWeaponBlock> weapon(String name, WarshipWeaponType type) {
        return BLOCKS.registerBlock(name, properties -> new WarshipWeaponBlock(type, properties),
                WarshipContent::machineProperties);
    }

    public static Item weaponItem(WarshipWeaponType type) {
        return switch (type) {
            case RAILGUN -> RAILGUN_ITEM.get();
            case PULSE_CANNON -> PULSE_CANNON_ITEM.get();
            case MISSILE_LAUNCHER -> MISSILE_LAUNCHER_ITEM.get();
            case POINT_DEFENSE -> POINT_DEFENSE_ITEM.get();
        };
    }

    private static BlockBehaviour.Properties machineProperties() {
        return BlockBehaviour.Properties.ofFullCopy(Blocks.IRON_BLOCK)
                // Non-full visual shells must not hide neighbouring hull/terrain faces.
                // Keep solid collision/support so existing builds and passengers remain safe.
                .noOcclusion()
                .strength(4.0F, 8.0F)
                .requiresCorrectToolForDrops();
    }
}
