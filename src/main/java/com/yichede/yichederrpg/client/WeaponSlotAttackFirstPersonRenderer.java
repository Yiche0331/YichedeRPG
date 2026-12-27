package com.yichede.yichederrpg.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.yichede.yichederrpg.YiCheDeRPG;
import com.yichede.yichederrpg.accessory.EquippedWeaponHelper;
import com.yichede.yichederrpg.client.render.FirstPersonItemRenderer;
import com.yichede.yichederrpg.equipment.VirtualBowAmmoHelper;
import com.yichede.yichederrpg.skill.SkillWeaponRequirementHelper;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.HitResult;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderHandEvent;

@EventBusSubscriber(modid = YiCheDeRPG.MOD_ID, value = Dist.CLIENT)
public final class WeaponSlotAttackFirstPersonRenderer {
    private WeaponSlotAttackFirstPersonRenderer() {
    }

    @SubscribeEvent
    public static void onRenderHand(RenderHandEvent event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || RpgClientBridge.hideGui() || event.getHand() != InteractionHand.MAIN_HAND) {
            return;
        }
        if (VirtualBowChargeClient.isCharging() || mc.player.isUsingItem()) {
            return;
        }

        ItemStack weapon = EquippedWeaponHelper.getEquippedWeapon(mc.player);
        if (weapon.isEmpty() || VirtualBowAmmoHelper.isSupportedWeapon(weapon)) {
            return;
        }
        if (!VisibleWeaponClientData.shouldRenderWeaponSlotItem(mc.player, weapon)) {
            return;
        }
        if (SkillWeaponRequirementHelper.isFirearm(weapon)) {
            return;
        }
        if (isMiningBlockWithHeldItem(mc)) {
            return;
        }

        event.setCanceled(true);
        renderWeaponSlotItem(mc, event, weapon);
    }

    private static boolean isMiningBlockWithHeldItem(Minecraft mc) {
        return mc.player != null
                && !mc.player.getMainHandItem().isEmpty()
                && mc.hitResult != null
                && mc.hitResult.getType() == HitResult.Type.BLOCK;
    }

    private static void renderWeaponSlotItem(Minecraft mc, RenderHandEvent event, ItemStack weapon) {
        HumanoidArm arm = mc.player.getMainArm();
        boolean rightHand = arm == HumanoidArm.RIGHT;
        int side = rightHand ? 1 : -1;
        float swing = event.getSwingProgress();
        PoseStack poseStack = event.getPoseStack();

        poseStack.pushPose();
        float xOffset = -0.4F * Mth.sin(Mth.sqrt(swing) * (float) Math.PI);
        float yOffset = 0.2F * Mth.sin(Mth.sqrt(swing) * (float) (Math.PI * 2));
        float zOffset = -0.2F * Mth.sin(swing * (float) Math.PI);
        poseStack.translate((float) side * xOffset, yOffset, zOffset);
        applyItemArmTransform(poseStack, arm, event.getEquipProgress());
        if (swing > 0.001F) {
            applyItemArmAttackTransform(poseStack, arm, swing);
        }

        FirstPersonItemRenderer.submit(mc, event, weapon, arm);
        poseStack.popPose();
    }

    private static void applyItemArmTransform(PoseStack poseStack, HumanoidArm arm, float equipProgress) {
        int side = arm == HumanoidArm.RIGHT ? 1 : -1;
        poseStack.translate((float) side * 0.56F, -0.52F + equipProgress * -0.6F, -0.72F);
    }

    private static void applyItemArmAttackTransform(PoseStack poseStack, HumanoidArm arm, float swingProgress) {
        int side = arm == HumanoidArm.RIGHT ? 1 : -1;
        float swingSquared = Mth.sin(swingProgress * swingProgress * (float) Math.PI);
        poseStack.rotateDegrees(Axis.YP, (float) side * (45.0F + swingSquared * -20.0F));
        float swingRoot = Mth.sin(Mth.sqrt(swingProgress) * (float) Math.PI);
        poseStack.rotateDegrees(Axis.ZP, (float) side * swingRoot * -20.0F);
        poseStack.rotateDegrees(Axis.XP, swingRoot * -80.0F);
        poseStack.rotateDegrees(Axis.YP, (float) side * -45.0F);
    }
}
