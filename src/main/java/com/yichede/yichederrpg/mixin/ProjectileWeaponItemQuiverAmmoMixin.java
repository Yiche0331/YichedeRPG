package com.yichede.yichederrpg.mixin;

import com.yichede.yichederrpg.item.QuiverAmmoHelper;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ProjectileWeaponItem;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ProjectileWeaponItem.class)
public abstract class ProjectileWeaponItemQuiverAmmoMixin {
    @Inject(method = "useAmmo", at = @At("HEAD"), cancellable = true)
    private static void yichederrpg$useAmmoFromQuiver(ItemStack weapon, ItemStack projectile, LivingEntity holder,
            boolean forceInfinite, CallbackInfoReturnable<ItemStack> cir) {
        if (!QuiverAmmoHelper.hasSource(projectile)) {
            return;
        }
        cir.setReturnValue(QuiverAmmoHelper.useMarkedAmmo(weapon, projectile, holder, forceInfinite));
    }
}
