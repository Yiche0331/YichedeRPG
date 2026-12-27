package com.yichede.yichederrpg.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.yichede.yichederrpg.client.VisibleWeaponClientData;
import com.yichede.yichederrpg.skill.SkillWeaponRequirementHelper;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.ArmedModel;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.HeadedModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.ItemInHandLayer;
import net.minecraft.client.renderer.entity.layers.PlayerItemInHandLayer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.item.CrossbowItem;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(PlayerItemInHandLayer.class)
public abstract class PlayerItemInHandLayerWeaponSlotMixin<S extends AvatarRenderState, M extends EntityModel<S> & ArmedModel<S> & HeadedModel>
        extends ItemInHandLayer<S, M> {
    private PlayerItemInHandLayerWeaponSlotMixin(RenderLayerParent<S, M> renderer) {
        super(renderer);
    }

    @Inject(method = "submitArmWithItem", at = @At("HEAD"), cancellable = true)
    private void yichederrpg$renderWeaponSlotDuringAttack(S state,
                                                          ItemStackRenderState originalItemState,
                                                          ItemStack originalStack,
                                                          HumanoidArm arm,
                                                          PoseStack poseStack,
                                                          SubmitNodeCollector submitNodeCollector,
                                                          int lightCoords,
                                                          CallbackInfo ci) {
        if (originalItemState.isEmpty()) {
            return;
        }

        Player player = yichederrpg$playerFor(state);
        if (player == null) {
            return;
        }

        ItemStack weapon = VisibleWeaponClientData.getVisibleWeapon(player);
        if (weapon.isEmpty()) {
            return;
        }

        if (isChargeRenderedWeapon(weapon) && VisibleWeaponClientData.isBowCharging(player)) {
            ci.cancel();
            if (arm == player.getMainArm()) {
                renderWeaponSlotItem(player, state, weapon, arm, poseStack, submitNodeCollector, lightCoords);
            }
            return;
        }

        boolean shouldRenderWeaponSlotItem = VisibleWeaponClientData.shouldRenderWeaponSlotItem(player, weapon);
        if (arm != player.getMainArm()
                && shouldRenderWeaponSlotItem
                && SkillWeaponRequirementHelper.isFirearm(weapon)
                && !player.isUsingItem()) {
            ci.cancel();
            return;
        }

        if (arm != player.getMainArm()) {
            return;
        }

        if (player.isUsingItem() && !shouldRenderWeaponSlotItem) {
            return;
        }
        if (!shouldRenderWeaponSlotItem || weapon.getItem() instanceof BowItem) {
            return;
        }

        ci.cancel();
        renderWeaponSlotItem(player, state, weapon, arm, poseStack, submitNodeCollector, lightCoords);
    }

    private void renderWeaponSlotItem(Player player,
                                      S state,
                                      ItemStack weapon,
                                      HumanoidArm arm,
                                      PoseStack poseStack,
                                      SubmitNodeCollector submitNodeCollector,
                                      int lightCoords) {
        poseStack.pushPose();
        this.getParentModel().translateToHand(state, arm, poseStack);
        boolean left = arm == HumanoidArm.LEFT;
        if (SkillWeaponRequirementHelper.isFirearm(weapon)) {
            applyFirearmWeaponTransform(poseStack, arm);
        } else {
            poseStack.rotateDegrees(Axis.XP, -90.0F);
            poseStack.rotateDegrees(Axis.YP, 180.0F);
            poseStack.translate((float) (left ? -1 : 1) / 16.0F, 0.125F, -0.625F);
        }
        ItemDisplayContext displayContext = left ? ItemDisplayContext.THIRD_PERSON_LEFT_HAND : ItemDisplayContext.THIRD_PERSON_RIGHT_HAND;
        ItemStackRenderState renderState = new ItemStackRenderState();
        Minecraft.getInstance().getItemModelResolver().updateForLiving(renderState, weapon, displayContext, player);
        renderState.submit(poseStack, submitNodeCollector, lightCoords, OverlayTexture.NO_OVERLAY, state.outlineColor);
        poseStack.popPose();
    }

    private static void applyFirearmWeaponTransform(PoseStack poseStack, HumanoidArm arm) {
        boolean left = arm == HumanoidArm.LEFT;
        float side = left ? -1.0F : 1.0F;
        poseStack.rotateDegrees(Axis.XP, -78.0F);
        poseStack.rotateDegrees(Axis.YP, 180.0F + side * 6.0F);
        poseStack.rotateDegrees(Axis.ZP, side * -6.0F);
        poseStack.translate(side * 0.075F, 0.105F, -0.690F);
    }

    private static boolean isChargeRenderedWeapon(ItemStack weapon) {
        return weapon.getItem() instanceof BowItem || weapon.getItem() instanceof CrossbowItem;
    }

    private static Player yichederrpg$playerFor(AvatarRenderState state) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level == null) {
            return null;
        }

        Entity entity = minecraft.level.getEntity(state.id);
        return entity instanceof Player player ? player : null;
    }
}
