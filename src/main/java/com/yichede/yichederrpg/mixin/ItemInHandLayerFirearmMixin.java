package com.yichede.yichederrpg.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import com.yichede.yichederrpg.firearm.client.FirearmThirdPersonRenderer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.layers.ItemInHandLayer;
import net.minecraft.client.renderer.entity.state.ArmedEntityRenderState;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ItemInHandLayer.class)
public abstract class ItemInHandLayerFirearmMixin {
    @Inject(method = "submitArmWithItem", at = @At("HEAD"), cancellable = true)
    private void yichederrpg$useCombatMuzzle(ArmedEntityRenderState state, ItemStackRenderState item,
            ItemStack stack, HumanoidArm arm, PoseStack poses, SubmitNodeCollector collector, int light, CallbackInfo ci) {
        var player = FirearmThirdPersonRenderer.activePlayer(state);
        if (player != null && player.getMainArm() == arm) ci.cancel();
    }
}
