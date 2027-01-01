package com.yichede.yichederrpg.client.renderer;

import com.mojang.blaze3d.vertex.PoseStack;
import com.yichede.yichederrpg.storage.CondensedChestBlock;
import com.yichede.yichederrpg.storage.CondensedChestBlockEntity;
import com.yichede.yichederrpg.storage.StorageChestTier;
import net.minecraft.client.model.object.chest.ChestModel;
import net.minecraft.client.renderer.MultiblockChestResources;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.BrightnessCombiner;
import net.minecraft.client.renderer.blockentity.ChestRenderer;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.model.sprite.SpriteGetter;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.DoubleBlockCombiner;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.ChestType;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

import java.util.EnumMap;

public class CondensedChestRenderer implements BlockEntityRenderer<CondensedChestBlockEntity, CondensedChestRenderState> {
    private final SpriteGetter sprites;
    private final EnumMap<StorageChestTier, MultiblockChestResources<ChestModel>> models = new EnumMap<>(StorageChestTier.class);

    public CondensedChestRenderer(BlockEntityRendererProvider.Context context) {
        this.sprites = context.sprites();
        for (var tier : StorageChestTier.values()) models.put(tier, CondensedChestModels.variants(tier));
    }

    @Override
    public CondensedChestRenderState createRenderState() {
        return new CondensedChestRenderState();
    }

    @Override
    public void extractRenderState(CondensedChestBlockEntity blockEntity, CondensedChestRenderState state,
                                   float partialTicks, Vec3 cameraPosition,
                                   ModelFeatureRenderer.@Nullable CrumblingOverlay breakProgress) {
        BlockEntityRenderer.super.extractRenderState(blockEntity, state, partialTicks, cameraPosition, breakProgress);
        boolean hasLevel = blockEntity.getLevel() != null;
        BlockState blockState = hasLevel
                ? blockEntity.getBlockState()
                : Blocks.CHEST.defaultBlockState().setValue(ChestBlock.FACING, Direction.SOUTH);

        state.type = blockState.hasProperty(ChestBlock.TYPE) ? blockState.getValue(ChestBlock.TYPE) : ChestType.SINGLE;
        state.facing = blockState.getValue(ChestBlock.FACING);
        state.tier = blockEntity.tier();

        DoubleBlockCombiner.NeighborCombineResult<? extends ChestBlockEntity> combineResult;
        if (hasLevel && blockState.getBlock() instanceof CondensedChestBlock chestBlock) {
            combineResult = chestBlock.combine(blockState, blockEntity.getLevel(), blockEntity.getBlockPos(), true);
        } else {
            combineResult = DoubleBlockCombiner.Combiner::acceptNone;
        }

        state.open = combineResult.apply(CondensedChestBlock.opennessCombiner(blockEntity)).get(partialTicks);
        if (state.type != ChestType.SINGLE) {
            state.lightCoords = combineResult.apply(new BrightnessCombiner<>()).applyAsInt(state.lightCoords);
        }
    }

    @Override
    public void submit(CondensedChestRenderState state, PoseStack poseStack,
                       SubmitNodeCollector submitNodeCollector, CameraRenderState camera) {
        poseStack.pushPose();
        poseStack.mulPose(ChestRenderer.modelTransformation(state.facing));
        float open = 1.0F - state.open;
        open = 1.0F - open * open * open;
        var sprite = CondensedChestModels.sprite(state.tier);
        ChestModel model = models.get(state.tier).select(state.type);
        submitNodeCollector.submitModel(
                model, open, poseStack, state.lightCoords, OverlayTexture.NO_OVERLAY,
                state.tintColor, sprite, sprites, 0
        );
        if (state.breakProgress != null) {
            submitNodeCollector.order(1).submitCrumblingOverlay(
                    model, open, poseStack, sprite.renderType(model.renderType()), state.lightCoords,
                    OverlayTexture.NO_OVERLAY, state.tintColor, state.breakProgress);
        }
        poseStack.popPose();
    }
}
