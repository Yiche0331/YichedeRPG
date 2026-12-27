package com.yichede.yichederrpg.mixin;

import net.minecraft.core.component.DataComponents;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

@Mixin(DataComponents.class)
public class DataComponentsMaxSizeMixin {

    @ModifyArg(
            method = "*",
            at = @At(value = "INVOKE",
                    target = "Lnet/minecraft/util/ExtraCodecs;intRange(II)Lcom/mojang/serialization/Codec;"),
            index = 1,
            require = 0
    )
    private static int yichederrpg$expandMaxStackSize(int max) {
        // Comment removed: encoding was corrupted.
        return max == 99 ? 9999 : max;
    }
}
