package com.yichede.yichederrpg.mixin;

import com.yichede.yichederrpg.client.VisibleWeaponClientData;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.entity.player.AvatarRenderer;
import net.minecraft.world.entity.Avatar;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.item.CrossbowItem;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(AvatarRenderer.class)
public abstract class PlayerRendererVirtualBowPoseMixin {
    @Inject(method = "getArmPose(Lnet/minecraft/world/entity/Avatar;Lnet/minecraft/world/entity/HumanoidArm;)Lnet/minecraft/client/model/HumanoidModel$ArmPose;",
            at = @At("HEAD"), cancellable = true)
    private static void yichederrpg$useBowPoseForWeaponSlotBow(Avatar avatar,
                                                              HumanoidArm arm,
                                                              CallbackInfoReturnable<HumanoidModel.ArmPose> cir) {
        if (!(avatar instanceof AbstractClientPlayer player)
                || arm != player.getMainArm()
                || !VisibleWeaponClientData.isBowCharging(player)) {
            return;
        }
        ItemStack weapon = VisibleWeaponClientData.getVisibleWeapon(player);
        if (!weapon.isEmpty() && weapon.getItem() instanceof BowItem) {
            cir.setReturnValue(HumanoidModel.ArmPose.BOW_AND_ARROW);
        } else if (!weapon.isEmpty() && weapon.getItem() instanceof CrossbowItem) {
            cir.setReturnValue(HumanoidModel.ArmPose.CROSSBOW_CHARGE);
        }
    }
}
