package com.yichede.yichederrpg.warship.client;

import com.geckolib.renderer.GeoBlockRenderer;
import com.geckolib.renderer.base.RenderPassInfo;
import com.mojang.math.Axis;
import com.yichede.yichederrpg.warship.WarshipWeaponBlock;
import com.yichede.yichederrpg.warship.WarshipWeaponBlockEntity;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

public final class WarshipWeaponBlockRenderer
        extends GeoBlockRenderer<WarshipWeaponBlockEntity, WarshipWeaponBlockRenderState> {
    public WarshipWeaponBlockRenderer(BlockEntityRendererProvider.Context context) {
        super(context, new WarshipWeaponBlockModel());
    }

    @Override
    public boolean shouldRenderOffScreen() {
        return true;
    }

    @Override
    public int getViewDistance() {
        return 192;
    }

    @Override
    public WarshipWeaponBlockRenderState createRenderState() {
        return new WarshipWeaponBlockRenderState();
    }

    @Override
    public void extractRenderState(WarshipWeaponBlockEntity blockEntity,
                                   WarshipWeaponBlockRenderState state, float partialTicks,
                                   Vec3 cameraPosition,
                                   ModelFeatureRenderer.@Nullable CrumblingOverlay breakProgress) {
        super.extractRenderState(blockEntity, state, partialTicks, cameraPosition, breakProgress);
        state.weaponYaw = blockEntity.getBlockState().getValue(WarshipWeaponBlock.FACING).toYRot();
    }

    @Override
    public void adjustRenderPose(RenderPassInfo<WarshipWeaponBlockRenderState> renderPass) {
        renderPass.poseStack().translate(0.5D, 0.0D, 0.5D);
        renderPass.poseStack().rotateDegrees(Axis.YP, -renderPass.renderState().weaponYaw);
        renderPass.poseStack().translate(-0.5D, 0.0D, -0.5D);
        super.adjustRenderPose(renderPass);
    }
}
