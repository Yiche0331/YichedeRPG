package com.yichede.yichederrpg.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.yichede.yichederrpg.YiCheDeRPG;
import com.yichede.yichederrpg.accessory.AccessoryEffectHelper;
import com.yichede.yichederrpg.accessory.EquippedWeaponHelper;
import com.yichede.yichederrpg.attribute.AttributeTypes;
import com.yichede.yichederrpg.attribute.client.AttributeClientData;
import com.yichede.yichederrpg.client.render.FirstPersonItemRenderer;
import com.yichede.yichederrpg.equipment.BowDrawSpeedHelper;
import com.yichede.yichederrpg.equipment.VirtualBowAmmoHelper;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.CrossbowItem;
import net.minecraft.world.item.ItemStack;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderHandEvent;

@EventBusSubscriber(modid = YiCheDeRPG.MOD_ID, value = Dist.CLIENT)
public final class VirtualBowFirstPersonRenderer {
    private VirtualBowFirstPersonRenderer() {
    }

    @SubscribeEvent
    public static void onRenderHand(RenderHandEvent event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || RpgClientBridge.hideGui() || !VirtualBowChargeClient.isCharging()) {
            return;
        }

        ItemStack bow = EquippedWeaponHelper.getEquippedWeapon(mc.player);
        // Articulated project bows own both physical-hand and equipment-slot presentation.
        if (com.yichede.yichederrpg.client.bow.BowViewmodel.supports(bow)) return;
        if (!VirtualBowAmmoHelper.isSupportedWeapon(bow)) {
            return;
        }

        event.setCanceled(true);
        if (event.getHand() != InteractionHand.MAIN_HAND) {
            return;
        }

        HumanoidArm arm = mc.player.getMainArm();
        boolean rightHand = arm == HumanoidArm.RIGHT;
        int side = rightHand ? 1 : -1;
        PoseStack poseStack = event.getPoseStack();
        float progress = drawProgress(mc);

        poseStack.pushPose();
        applyItemArmTransform(poseStack, arm, 0.0F);
        poseStack.translate((float) side * -0.2785682F, 0.18344387F, 0.15731531F);
        poseStack.rotateDegrees(Axis.XP, -13.935F);
        poseStack.rotateDegrees(Axis.YP, (float) side * 35.3F);
        poseStack.rotateDegrees(Axis.ZP, (float) side * -9.785F);

        if (progress > 0.1F) {
            float wobble = Mth.sin((VirtualBowChargeClient.getUsedTicks(mc.player) - 0.1F) * 1.3F) * (progress - 0.1F);
            poseStack.translate(0.0F, wobble * 0.004F, 0.0F);
        }

        poseStack.translate(0.0F, 0.0F, progress * 0.04F);
        poseStack.scale(1.0F, 1.0F, 1.0F + progress * 0.2F);
        poseStack.rotateDegrees(Axis.YN, (float) side * 45.0F);

        FirstPersonItemRenderer.submit(mc, event, bow, arm);
        poseStack.popPose();
    }

    private static float drawProgress(Minecraft mc) {
        ItemStack weapon = EquippedWeaponHelper.getEquippedWeapon(mc.player);
        if (weapon.getItem() instanceof CrossbowItem) {
            int duration = Math.max(1, CrossbowItem.getChargeDuration(weapon, mc.player));
            return Math.min(1.0F, VirtualBowChargeClient.getUsedTicks(mc.player) / (float) duration);
        }
        double bonus = BowDrawSpeedHelper.clampTotalPercent(AttributeClientData.get(AttributeTypes.BOW_DRAW_SPEED)
                + AccessoryEffectHelper.getBowDrawSpeedBonusPercent(mc.player));
        return BowDrawSpeedHelper.pullProgress(VirtualBowChargeClient.getUsedTicks(mc.player), bonus);
    }

    private static void applyItemArmTransform(PoseStack poseStack, HumanoidArm arm, float equipProgress) {
        int side = arm == HumanoidArm.RIGHT ? 1 : -1;
        poseStack.translate((float) side * 0.56F, -0.52F + equipProgress * -0.6F, -0.72F);
    }
}
