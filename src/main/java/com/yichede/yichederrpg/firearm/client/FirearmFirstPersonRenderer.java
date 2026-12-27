package com.yichede.yichederrpg.firearm.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.yichede.yichederrpg.YiCheDeRPG;
import com.yichede.yichederrpg.accessory.EquippedWeaponHelper;
import com.yichede.yichederrpg.client.SkillHotbarModeClient;
import com.yichede.yichederrpg.client.VisibleWeaponClientData;
import com.yichede.yichederrpg.client.render.FirstPersonItemRenderer;
import com.yichede.yichederrpg.firearm.item.FirearmItem;
import net.minecraft.client.Minecraft;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderHandEvent;

@EventBusSubscriber(modid = YiCheDeRPG.MOD_ID, value = Dist.CLIENT)
public final class FirearmFirstPersonRenderer {
    private FirearmFirstPersonRenderer() {
    }

    @SubscribeEvent
    public static void onRenderHand(RenderHandEvent event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || com.yichede.yichederrpg.client.RpgClientBridge.hideGui() || event.getHand() != InteractionHand.MAIN_HAND) {
            return;
        }

        ItemStack weapon = EquippedWeaponHelper.getPrimaryWeapon(mc.player);
        FirearmClientState.validateHeldWeapon();
        if (weapon.isEmpty() || !(weapon.getItem() instanceof FirearmItem)) {
            return;
        }
        if (!shouldRenderFirearm(mc)) {
            return;
        }

        event.setCanceled(true);
        renderFixedFirearm(mc, event, weapon);
    }

    private static boolean shouldRenderFirearm(Minecraft mc) {
        return SkillHotbarModeClient.isActive()
                || VisibleWeaponClientData.isWeaponAttackActive(mc.player)
                || FirearmClientState.isAiming()
                || FirearmClientState.isReloading();
    }

    private static void renderFixedFirearm(Minecraft mc, RenderHandEvent event, ItemStack weapon) {
        PoseStack poseStack = event.getPoseStack();

        poseStack.pushPose();
        var muzzle = com.yichede.yichederrpg.firearm.FirearmTrajectory.profile(weapon);
        // Model barrel runs along -Z, with its lip at 8 - (forward - 0.35) * 16.
        // No hidden display rotation/scale: the view-space lip and ballistic origin share coordinates.
        float hudFov = mc.gameRenderer.gameRenderState().levelRenderState.cameraRenderState.hudFov;
        float worldFov = mc.gameRenderer.mainCamera().getFov();
        if (hudFov > 1 && worldFov > 1) {
            float projectionScale = (float) (Math.tan(Math.toRadians(hudFov) / 2) / Math.tan(Math.toRadians(worldFov) / 2));
            poseStack.scale(projectionScale, projectionScale, 1);
        }
        var look = mc.player.getViewVector(1.0F).normalize();
        var right = com.yichede.yichederrpg.firearm.FirearmTrajectory.viewRight(mc.player, look);
        var offset = com.yichede.yichederrpg.firearm.FirearmTrajectory.muzzle(mc.player, weapon).subtract(mc.player.getEyePosition());
        poseStack.translate(offset.dot(right), offset.dot(right.cross(look).normalize()),
                -offset.dot(look) + muzzle.forward() - 0.35D);

        if (!FirearmViewmodel.render(mc, weapon, poseStack, event)) {
            FirstPersonItemRenderer.submit(mc, event, weapon, mc.player.getMainArm());
        }
        poseStack.popPose();
    }
}
