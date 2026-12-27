package com.yichede.yichederrpg.firearm.client;

import com.yichede.yichederrpg.YiCheDeRPG;
import com.yichede.yichederrpg.accessory.EquippedWeaponHelper;
import com.yichede.yichederrpg.client.ClientFunctionalBlockHelper;
import com.yichede.yichederrpg.firearm.item.FirearmItem;
import net.minecraft.client.Minecraft;
import net.minecraft.world.item.ItemStack;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ComputeFovModifierEvent;
import net.neoforged.neoforge.client.event.InputEvent;

@EventBusSubscriber(modid = YiCheDeRPG.MOD_ID, value = Dist.CLIENT)
public final class FirearmClientEvents {
    private FirearmClientEvents() {
    }

    @SubscribeEvent
    public static void onClientTick(net.neoforged.neoforge.client.event.ClientTickEvent.Post event) {
        FirearmClientState.validateHeldWeapon();
    }

    @SubscribeEvent
    public static void onCrosshair(net.neoforged.neoforge.client.event.RenderHudLayerEvent.Pre event) {
        Minecraft mc = Minecraft.getInstance();
        if (event.getName().equals(net.neoforged.neoforge.client.gui.VanillaHudLayers.CROSSHAIR)
                && mc.player != null && !mc.player.isSpectator() && mc.options.getCameraType().isFirstPerson()
                && !com.yichede.yichederrpg.client.RpgClientBridge.hasScreen()
                && EquippedWeaponHelper.getPrimaryWeapon(mc.player).getItem() instanceof FirearmItem) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onComputeFov(ComputeFovModifierEvent event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || event.getPlayer() != mc.player || !FirearmClientState.isAiming()) {
            return;
        }
        ItemStack weapon = EquippedWeaponHelper.getPrimaryWeapon(mc.player);
        if (!weapon.isEmpty() && weapon.getItem() instanceof FirearmItem firearm) {
            event.setNewFovModifier(event.getNewFovModifier() * firearm.aimFovMultiplier());
        }
    }

    @SubscribeEvent
    public static void onInteractionKey(InputEvent.InteractionKeyMappingTriggered event) {
        if (!event.isUseItem() && !event.isAttack()) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || com.yichede.yichederrpg.client.RpgClientBridge.hasScreen()) {
            return;
        }
        ItemStack weapon = EquippedWeaponHelper.getPrimaryWeapon(mc.player);
        if (!weapon.isEmpty() && weapon.getItem() instanceof FirearmItem) {
            if (event.isUseItem() && ClientFunctionalBlockHelper.isLookingAtFunctionalBlock(mc)) {
                return;
            }
            event.setSwingHand(false);
            event.setCanceled(true);
        }
    }
}
