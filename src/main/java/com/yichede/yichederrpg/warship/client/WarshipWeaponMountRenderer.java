package com.yichede.yichederrpg.warship.client;

import com.geckolib.renderer.GeoEntityRenderer;
import com.geckolib.renderer.base.RenderPassInfo;
import com.mojang.math.Axis;
import com.yichede.yichederrpg.warship.WarshipWeaponMountEntity;
import net.minecraft.client.renderer.entity.EntityRendererProvider;

public final class WarshipWeaponMountRenderer
        extends GeoEntityRenderer<WarshipWeaponMountEntity, WarshipWeaponRenderState> {
    public WarshipWeaponMountRenderer(EntityRendererProvider.Context context) {
        super(context, new WarshipWeaponMountModel());
        shadowRadius = 0.0F;
    }

    @Override
    public WarshipWeaponRenderState createRenderState(
            WarshipWeaponMountEntity animatable, Void relatedObject) {
        return new WarshipWeaponRenderState();
    }

    @Override
    public void extractRenderState(WarshipWeaponMountEntity entity,
                                   WarshipWeaponRenderState state, float partialTicks) {
        super.extractRenderState(entity, state, partialTicks);
        state.weaponPitch = entity.aimPitch();
        state.weaponYaw = entity.aimYaw();
    }

    @Override
    public void adjustRenderPose(RenderPassInfo<WarshipWeaponRenderState> renderPass) {
        // These authored models face +Z, unlike a vanilla living entity's -Z model.
        renderPass.poseStack().rotateDegrees(Axis.YP, -renderPass.renderState().weaponYaw);
    }

    @Override
    public void adjustModelBonesForRender(RenderPassInfo<WarshipWeaponRenderState> renderPass,
            com.geckolib.renderer.base.BoneSnapshots bones) {
        super.adjustModelBonesForRender(renderPass, bones);
        // Rotate only the barrel around its authored pivot; base and recoil tracks remain intact.
        bones.ifPresent("barrel", bone -> bone.setRotX((float) Math.toRadians(renderPass.renderState().weaponPitch)));
    }
}
