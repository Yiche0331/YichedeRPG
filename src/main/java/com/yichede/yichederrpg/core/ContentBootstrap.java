package com.yichede.yichederrpg.core;

import com.yichede.yichederrpg.firearm.registry.FirearmDataComponents;
import com.yichede.yichederrpg.firearm.registry.FirearmEntities;
import com.yichede.yichederrpg.firearm.registry.FirearmItems;
import com.yichede.yichederrpg.firearm.registry.FirearmSounds;
import com.yichede.yichederrpg.registry.*;
import com.yichede.yichederrpg.warship.WarshipContent;
import net.neoforged.bus.api.IEventBus;

/** Registries must always exist, even when a gameplay feature is inactive. */
public final class ContentBootstrap {
    private ContentBootstrap() {}

    public static void register(IEventBus modEventBus) {
        FirearmSounds.SOUND_EVENTS.register(modEventBus);
        ModFluids.FLUIDS.register(modEventBus);
        ModItems.ITEMS.register(modEventBus);
        FirearmItems.ITEMS.register(modEventBus);
        ModBlocks.BLOCKS.register(modEventBus);
        ModAlchemyEffects.MOB_EFFECTS.register(modEventBus);
        ModFeatures.FEATURES.register(modEventBus);
        ModParticles.PARTICLE_TYPES.register(modEventBus);
        ModBlockEntities.BLOCK_ENTITY_TYPES.register(modEventBus);
        ModEntities.ENTITY_TYPES.register(modEventBus);
        FirearmEntities.ENTITY_TYPES.register(modEventBus);
        ModCreativeTabs.CREATIVE_TABS.register(modEventBus);
        ModDataComponents.DATA_COMPONENTS.register(modEventBus);
        FirearmDataComponents.DATA_COMPONENTS.register(modEventBus);
        ModAttachments.ATTACHMENT_TYPES.register(modEventBus);
        ModMenuTypes.MENU_TYPES.register(modEventBus);
        WarshipContent.register(modEventBus);
        ModDungeonGenerators.GENERATORS.register(modEventBus);
        ModTerrainTickets.TICKET_TYPES.register(modEventBus);
        modEventBus.addListener(ModEntities::registerAttributes);
        modEventBus.addListener(ModBlockEntities::registerCapabilities);
        modEventBus.addListener(WarshipContent::registerCapabilities);
    }
}
