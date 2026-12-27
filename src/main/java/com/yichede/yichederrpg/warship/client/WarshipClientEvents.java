package com.yichede.yichederrpg.warship.client;

import com.yichede.yichederrpg.YiCheDeRPG;
import com.yichede.yichederrpg.warship.WarshipContent;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterHudLayersEvent;
import net.neoforged.neoforge.client.registries.DependentDeferredRegister;
import net.neoforged.neoforge.client.gui.VanillaHudLayers;
import net.minecraft.client.renderer.entity.ThrownItemRenderer;

@EventBusSubscriber(modid = YiCheDeRPG.MOD_ID, value = Dist.CLIENT)
public final class WarshipClientEvents {
    private WarshipClientEvents() {
    }

    public static void registerClientRegistries(IEventBus modEventBus) {
        var entities = DependentDeferredRegister.createEntityRenderers(YiCheDeRPG.MOD_ID);
        entities.registerRenderer(WarshipContent.WARSHIP_ENTITY, SpiritWarshipRenderer::new);
        entities.registerRenderer(WarshipContent.WEAPON_MOUNT_ENTITY, WarshipWeaponMountRenderer::new);
        entities.registerRenderer(WarshipContent.WEAPON_PROJECTILE, ThrownItemRenderer::new);
        entities.register(modEventBus);

        var blocks = DependentDeferredRegister.createBlockEntityRenderers(YiCheDeRPG.MOD_ID);
        blocks.registerRenderer(WarshipContent.WEAPON_BLOCK_ENTITY, WarshipWeaponBlockRenderer::new);
        blocks.register(modEventBus);

        var screens = DependentDeferredRegister.createMenuScreens(YiCheDeRPG.MOD_ID);
        screens.registerScreen(WarshipContent.CORE_MENU, WarshipCoreScreen::new);
        screens.register(modEventBus);
    }

    @SubscribeEvent
    public static void registerGuiLayers(RegisterHudLayersEvent event) {
        event.registerAbove(VanillaHudLayers.HOTBAR, WarshipControlOverlay.LAYER,
                WarshipControlOverlay::render);
    }

    @SubscribeEvent
    public static void onFrame(net.neoforged.neoforge.client.event.RenderFrameEvent.Pre event) {
        SpiritWarshipRenderer.beginFrame();
    }

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        SpiritWarshipRenderer.clientTick();
        WarshipClientPacketHandler.clientTick();
        WarshipWeaponClient.clientTick();
        WarshipMiningClient.clientTick();
    }
}
