package com.yichede.yichederrpg.mixin;

import com.yichede.yichederrpg.alchemy.SpiritFarmlandManager;
import com.yichede.yichederrpg.block.HerbCropBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Level.class)
public abstract class LevelHerbHarvestMixin {

    @Inject(
            method = "setBlock(Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/state/BlockState;II)Z",
            at = @At("HEAD")
    )
    private void yichederrpg$consumeSpiritFarmlandOnCropReset(BlockPos pos, BlockState newState,
            int updateFlags, int updateLimit, CallbackInfoReturnable<Boolean> callback) {
        if (!((Object) this instanceof ServerLevel level)) {
            return;
        }

        BlockState oldState = level.getBlockState(pos);
        if (oldState.getBlock() instanceof HerbCropBlock herb
                && newState.getBlock() == oldState.getBlock()
                && herb.isMaxAge(oldState)
                && herb.getAge(newState) < herb.getAge(oldState)) {
            SpiritFarmlandManager.consumeSpiritFarmland(level, pos.below(), false);
        }
    }
}
