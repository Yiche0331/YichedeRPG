package com.yichede.yichederrpg.mixin;

import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

@Mixin(ItemStack.class)
public class ItemStackCodecMixin {

    @ModifyArg(
            method = "*",
            at = @At(value = "INVOKE",
                    target = "Lnet/minecraft/util/ExtraCodecs;intRange(II)Lcom/mojang/serialization/Codec;"),
            index = 1,
            require = 0
    )
    private static int yichederrpg$expandCountRange(int max) {
        // Comment removed: encoding was corrupted.
        return max == 99 ? 9999 : max;
    }
}
