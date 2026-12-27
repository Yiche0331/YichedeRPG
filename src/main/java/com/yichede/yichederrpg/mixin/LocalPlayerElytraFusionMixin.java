package com.yichede.yichederrpg.mixin;

import com.yichede.yichederrpg.equipment.ElytraFusionHelper;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.protocol.game.ServerboundPlayerCommandPacket;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LocalPlayer.class)
public abstract class LocalPlayerElytraFusionMixin {

    @Unique
    private boolean yichederrpg$wasJumping;

    @Unique
    private boolean yichederrpg$wasOnGroundAtStepStart;

    @Inject(method = "aiStep", at = @At("HEAD"))
    private void yichederrpg$captureMovementState(CallbackInfo ci) {
        LocalPlayer player = (LocalPlayer) (Object) this;
        this.yichederrpg$wasOnGroundAtStepStart = player.onGround();
    }

    @Inject(method = "aiStep", at = @At("TAIL"))
    private void yichederrpg$sendFusedArmorFlightStart(CallbackInfo ci) {
        LocalPlayer player = (LocalPlayer) (Object) this;
        boolean jumping = player.input.keyPresses.jump();
        boolean pressedJumpThisTick = jumping && !this.yichederrpg$wasJumping;
        this.yichederrpg$wasJumping = jumping;

        if (!pressedJumpThisTick
                || this.yichederrpg$wasOnGroundAtStepStart
                || player.onGround()
                || player.getAbilities().flying
                || player.isPassenger()
                || player.onClimbable()) {
            return;
        }

        ItemStack chest = player.getItemBySlot(EquipmentSlot.CHEST);
        if (ElytraFusionHelper.canFly(chest) && player.tryToStartFallFlying()) {
            player.connection.send(new ServerboundPlayerCommandPacket(player, ServerboundPlayerCommandPacket.Action.START_FALL_FLYING));
        }
    }
}
