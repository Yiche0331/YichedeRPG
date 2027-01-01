package com.yichede.yichederrpg.block;

import com.yichede.yichederrpg.blockentity.SpiritPoolBlockEntity;
import com.yichede.yichederrpg.dimension.HubIslandGenerator;
import com.yichede.yichederrpg.dimension.ModDimensions;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

@SuppressWarnings({"null", "MissingNullability"})
public class SpiritPoolFrameBlock extends Block {
    private static final int SEARCH_RADIUS = 5;
    private static final VoxelShape SHAPE = Shapes.block();

    public SpiritPoolFrameBlock(BlockBehaviour.Properties properties) {
        super(properties);
    }


    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (level.isClientSide()) {
            return InteractionResult.SUCCESS;
        }
        return openNearbyPool(level, pos, player) ? InteractionResult.CONSUME : InteractionResult.PASS;
    }

    protected static boolean openNearbyPool(Level level, BlockPos pos, Player player) {
        if (ModDimensions.isRPGHubMirror(level)) return false;
        BlockPos corePos = HubIslandGenerator.getSpiritPoolCorePos();
        if (level.dimension() == ModDimensions.RPG_HUB_LEVEL && pos.distSqr(corePos) <= 100.0D
                && level.getBlockEntity(corePos) instanceof SpiritPoolBlockEntity pool) {
            player.openMenu(pool);
            return true;
        }

        BlockPos.MutableBlockPos mutable = new BlockPos.MutableBlockPos();
        for (int dx = -SEARCH_RADIUS; dx <= SEARCH_RADIUS; dx++) {
            for (int dy = -1; dy <= 1; dy++) {
                for (int dz = -SEARCH_RADIUS; dz <= SEARCH_RADIUS; dz++) {
                    mutable.set(pos.getX() + dx, pos.getY() + dy, pos.getZ() + dz);
                    if (level.getBlockEntity(mutable) instanceof SpiritPoolBlockEntity pool) {
                        player.openMenu(pool);
                        return true;
                    }
                }
            }
        }
        return false;
    }
}
