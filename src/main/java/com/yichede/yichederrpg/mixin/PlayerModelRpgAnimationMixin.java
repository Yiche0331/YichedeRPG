package com.yichede.yichederrpg.mixin;

import com.yichede.yichederrpg.client.SwordFlightClientData;
import com.yichede.yichederrpg.client.playeranimation.RpgPlayerAnimationPoseApplier;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(PlayerModel.class)
public abstract class PlayerModelRpgAnimationMixin {
    @Inject(method = "setupAnim(Lnet/minecraft/client/renderer/entity/state/AvatarRenderState;)V", at = @At("TAIL"))
    private void yichederrpg$applyRpgPlayerAnimation(AvatarRenderState state,
                                                    CallbackInfo ci) {
        AbstractClientPlayer player = yichederrpg$playerFor(state);
        if (player == null
                || player.isSpectator()
                || player.isSleeping()
                || player.isFallFlying()
                || SwordFlightClientData.isActive(player)) {
            return;
        }

        RpgPlayerAnimationPoseApplier.apply(player, (PlayerModel) (Object) this);
    }

    private static AbstractClientPlayer yichederrpg$playerFor(AvatarRenderState state) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level == null) {
            return null;
        }

        Entity entity = minecraft.level.getEntity(state.id);
        return entity instanceof AbstractClientPlayer player ? player : null;
    }
}
