package com.yichede.yichederrpg.mixin;

import com.yichede.yichederrpg.client.SwordFlightClientData;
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
public abstract class PlayerModelSwordFlightPoseMixin {
    @Inject(method = "setupAnim(Lnet/minecraft/client/renderer/entity/state/AvatarRenderState;)V", at = @At("TAIL"))
    private void yichederrpg$freezeLegsDuringSwordFlight(AvatarRenderState state,
                                                         CallbackInfo ci) {
        AbstractClientPlayer player = yichederrpg$swordFlightPlayer(state);
        if (player == null || !SwordFlightClientData.isActive(player)) {
            return;
        }

        PlayerModel model = (PlayerModel) (Object) this;
        model.rightArm.xRot = 0.0F;
        model.rightArm.yRot = 0.0F;
        model.rightArm.zRot = 0.0F;
        model.rightArm.x = -5.0F;
        model.rightArm.y = 2.0F;
        model.rightArm.z = 0.0F;

        model.leftArm.xRot = 0.0F;
        model.leftArm.yRot = 0.0F;
        model.leftArm.zRot = 0.0F;
        model.leftArm.x = 5.0F;
        model.leftArm.y = 2.0F;
        model.leftArm.z = 0.0F;

        model.rightLeg.xRot = 0.0F;
        model.rightLeg.yRot = 0.0F;
        model.rightLeg.zRot = 0.0F;
        model.rightLeg.y = 12.0F;
        model.rightLeg.z = 0.0F;

        model.leftLeg.xRot = 0.0F;
        model.leftLeg.yRot = 0.0F;
        model.leftLeg.zRot = 0.0F;
        model.leftLeg.y = 12.0F;
        model.leftLeg.z = 0.0F;

        model.rightPants.loadPose(model.rightLeg.storePose());
        model.leftPants.loadPose(model.leftLeg.storePose());
        model.rightSleeve.loadPose(model.rightArm.storePose());
        model.leftSleeve.loadPose(model.leftArm.storePose());
    }

    private static AbstractClientPlayer yichederrpg$swordFlightPlayer(AvatarRenderState state) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level == null) {
            return null;
        }

        Entity entity = minecraft.level.getEntity(state.id);
        return entity instanceof AbstractClientPlayer player ? player : null;
    }
}
