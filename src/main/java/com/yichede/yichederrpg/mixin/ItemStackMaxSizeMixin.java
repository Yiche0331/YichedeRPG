package com.yichede.yichederrpg.mixin;

import com.yichede.yichederrpg.config.RPGConfig;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ItemStack.class)
public abstract class ItemStackMaxSizeMixin {

    @Inject(method = "getMaxStackSize", at = @At("RETURN"), cancellable = true)
    private void yichederrpg$modifyMaxStackSize(CallbackInfoReturnable<Integer> cir) {
        try {
            if (!RPGConfig.INSTANCE.enableStackSizeOverride.get()) {
                return;
            }
        } catch (Exception e) {
            // Comment removed: encoding was corrupted.
            return;
        }

        int original = cir.getReturnValue();
        int newMax;

        if (original <= 1) {
            // Comment removed: encoding was corrupted.
            newMax = RPGConfig.INSTANCE.unstackableStackSize.get();
        } else {
            // Comment removed: encoding was corrupted.
            newMax = RPGConfig.INSTANCE.defaultStackSize.get();
        }

        if (newMax != original) {
            cir.setReturnValue(newMax);
        }
    }
}
