package com.yichede.yichederrpg.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.yichede.yichederrpg.client.VisibleWeaponClientData;
import com.yichede.yichederrpg.skill.SkillWeaponRequirementHelper;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.ArmedModel;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.ItemInHandLayer;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.state.ArmedEntityRenderState;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ItemInHandLayer.class)
public abstract class ItemInHandLayerWeaponSlotRenderMixin<S extends ArmedEntityRenderState, M extends EntityModel<S> & ArmedModel<S>>
        extends RenderLayer<S, M> {
    private ItemInHandLayerWeaponSlotRenderMixin(RenderLayerParent<S, M> renderer) {
        super(renderer);
    }

    @Inject(method = "submit", at = @At("TAIL"))
    private void yichederrpg$renderWeaponSlotWhenHandsAreEmpty(PoseStack poseStack,
                                                               SubmitNodeCollector submitNodeCollector,
                                                               int lightCoords,
                                                               S state,
                                                               float yRot,
                                                               float xRot,
                                                               CallbackInfo ci) {
        if (!(state instanceof AvatarRenderState avatarState)) {
            return;
        }

        Player player = yichederrpg$playerFor(avatarState);
        if (player == null) {
            return;
        }
        if (!state.leftHandItemStack.isEmpty() || !state.rightHandItemStack.isEmpty()) {
            return;
        }

        ItemStack weapon = VisibleWeaponClientData.getVisibleWeapon(player);
        if (weapon.isEmpty()) {
            return;
        }

        if (!VisibleWeaponClientData.shouldRenderWeaponSlotItem(player, weapon)) {
            return;
        }

        HumanoidArm arm = player.getMainArm();
        poseStack.pushPose();
        if (state.isBaby && state.entityType != EntityTypes.ARMOR_STAND) {
            poseStack.translate(0.0F, 0.75F, 0.0F);
            poseStack.scale(0.5F, 0.5F, 0.5F);
        }
        renderArmWithWeaponSlotItem(player, state, weapon, arm, poseStack, submitNodeCollector, lightCoords);
        poseStack.popPose();
    }

    private void renderArmWithWeaponSlotItem(Player player,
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
        ItemDisplayContext context = left ? ItemDisplayContext.THIRD_PERSON_LEFT_HAND : ItemDisplayContext.THIRD_PERSON_RIGHT_HAND;
        ItemStackRenderState renderState = new ItemStackRenderState();
        Minecraft.getInstance().getItemModelResolver().updateForLiving(renderState, weapon, context, player);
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

    private static Player yichederrpg$playerFor(AvatarRenderState state) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level == null) {
            return null;
        }

        Entity entity = minecraft.level.getEntity(state.id);
        return entity instanceof Player player ? player : null;
    }
}
