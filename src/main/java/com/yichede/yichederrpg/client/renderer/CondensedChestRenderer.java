package com.yichede.yichederrpg.client.renderer;

import com.mojang.blaze3d.vertex.PoseStack;
import com.yichede.yichederrpg.YiCheDeRPG;
import com.yichede.yichederrpg.storage.CondensedChestBlock;
import com.yichede.yichederrpg.storage.CondensedChestBlockEntity;
import com.yichede.yichederrpg.storage.StorageChestTier;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.object.chest.ChestModel;
import net.minecraft.client.renderer.MultiblockChestResources;
import net.minecraft.client.renderer.Sheets;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.BrightnessCombiner;
import net.minecraft.client.renderer.blockentity.ChestRenderer;
import net.minecraft.client.renderer.blockentity.state.ChestRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.model.sprite.SpriteGetter;
import net.minecraft.client.resources.model.sprite.SpriteId;
import net.minecraft.core.Direction;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.DoubleBlockCombiner;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.ChestType;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

public class CondensedChestRenderer implements BlockEntityRenderer<CondensedChestBlockEntity, CondensedChestRenderState> {
    private static final MultiblockChestResources<ModelLayerLocation> MODEL_LAYERS = ChestRenderer.LAYERS;

    private final SpriteGetter sprites;
    private final MultiblockChestResources<ChestModel> models;

    public CondensedChestRenderer(BlockEntityRendererProvider.Context context) {
        this.sprites = context.sprites();
        this.models = MODEL_LAYERS.map(layer -> new ChestModel(context.bakeLayer(layer)));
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
        applyTierAppearance(blockEntity.tier(), state);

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
        SpriteId sprite = state.customSprite != null ? state.customSprite : Sheets.chooseSprite(state.material, state.type);
        ChestModel model = models.select(state.type);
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

    private static void applyTierAppearance(StorageChestTier tier, CondensedChestRenderState state) {
        state.material = ChestRenderState.ChestMaterialType.REGULAR;
        state.tintColor = 0xFFFFFFFF;
        String suffix = switch (state.type) {
            case SINGLE -> "";
            case LEFT -> "_left";
            case RIGHT -> "_right";
        };
        Identifier texture = Identifier.fromNamespaceAndPath(YiCheDeRPG.MOD_ID, tier.id() + suffix);
        state.customSprite = Sheets.CHEST_MAPPER.apply(texture);
    }
}
