package com.yichede.yichederrpg.mixin;

import com.yichede.yichederrpg.warship.WarshipRemoteMenuSession;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Container.class)
public interface WarshipContainerMixin {
    @Inject(method = "stillValidBlockEntity(Lnet/minecraft/world/level/block/entity/BlockEntity;Lnet/minecraft/world/entity/player/Player;F)Z",
            at = @At("HEAD"), cancellable = true)
    private static void yichederrpg$allowWarshipRemoteBlockEntity(BlockEntity blockEntity, Player player,
                                                                  float distanceBuffer,
                                                                  CallbackInfoReturnable<Boolean> cir) {
        if (WarshipRemoteMenuSession.matches(player, blockEntity.getLevel(), blockEntity.getBlockPos())) {
            cir.setReturnValue(true);
        }
    }
}
