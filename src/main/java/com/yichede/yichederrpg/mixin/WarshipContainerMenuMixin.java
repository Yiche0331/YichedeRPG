package com.yichede.yichederrpg.mixin;

import com.yichede.yichederrpg.api.RemoteMenuAccess;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.level.block.Block;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(AbstractContainerMenu.class)
public abstract class WarshipContainerMenuMixin {
    @Inject(method = "stillValid(Lnet/minecraft/world/inventory/ContainerLevelAccess;Lnet/minecraft/world/entity/player/Player;Lnet/minecraft/world/level/block/Block;)Z",
            at = @At("HEAD"), cancellable = true)
    private static void yichederrpg$allowWarshipRemoteMenu(ContainerLevelAccess access, Player player,
                                                           Block block, CallbackInfoReturnable<Boolean> cir) {
        var remote = RemoteMenuAccess.current().orElse(null);
        if (remote != null && access.evaluate((level, pos) -> remote.matches(player, level, pos), false)) {
            cir.setReturnValue(true);
        }
    }
}
