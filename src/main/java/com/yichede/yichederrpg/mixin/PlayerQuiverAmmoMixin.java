package com.yichede.yichederrpg.mixin;

import com.yichede.yichederrpg.item.QuiverAmmoHelper;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.common.CommonHooks;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Player.class)
public abstract class PlayerQuiverAmmoMixin {
    @Inject(method = "getProjectile", at = @At("HEAD"), cancellable = true)
    private void yichederrpg$getProjectileFromQuiver(ItemStack heldWeapon, CallbackInfoReturnable<ItemStack> cir) {
        Player player = (Player)(Object)this;
        ItemStack quiverAmmo = QuiverAmmoHelper.findFirstAmmo(player, heldWeapon);
        if (!quiverAmmo.isEmpty()) {
            ItemStack projectile = CommonHooks.getProjectile(player, heldWeapon, quiverAmmo);
            QuiverAmmoHelper.copySource(quiverAmmo, projectile);
            cir.setReturnValue(projectile);
        }
    }
}
