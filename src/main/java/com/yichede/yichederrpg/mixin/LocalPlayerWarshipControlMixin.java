package com.yichede.yichederrpg.mixin;

import com.yichede.yichederrpg.platform.RpgNetworkBridge;
import com.yichede.yichederrpg.warship.SpiritWarshipEntity;
import com.yichede.yichederrpg.warship.WarshipWeaponMountEntity;
import com.yichede.yichederrpg.warship.network.RequestWarshipDismountPacket;
import net.minecraft.client.player.LocalPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LocalPlayer.class)
public abstract class LocalPlayerWarshipControlMixin {
    @Unique
    private boolean yichederrpg$warshipDismountHeld;

    @Inject(method = "rideTick", at = @At("TAIL"))
    private void yichederrpg$handleWarshipDismount(CallbackInfo ci) {
        LocalPlayer player = (LocalPlayer) (Object) this;
        boolean dismountHeld = player.getVehicle() instanceof WarshipWeaponMountEntity
                ? player.input.keyPresses.shift()
                : player.getVehicle() instanceof SpiritWarshipEntity
                && player.input.keyPresses.shift() && player.input.keyPresses.jump();
        if (dismountHeld && !yichederrpg$warshipDismountHeld) {
            RpgNetworkBridge.sendToServer(new RequestWarshipDismountPacket());
        }
        yichederrpg$warshipDismountHeld = dismountHeld;
    }
}
