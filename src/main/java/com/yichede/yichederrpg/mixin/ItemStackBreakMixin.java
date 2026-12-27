package com.yichede.yichederrpg.mixin;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.function.Consumer;

@Mixin(ItemStack.class)
public abstract class ItemStackBreakMixin {

    @Inject(
            method = "hurtAndBreak(ILnet/minecraft/server/level/ServerLevel;Lnet/minecraft/world/entity/LivingEntity;Ljava/util/function/Consumer;)V",
            at = @At("HEAD"),
            cancellable = true,
            require = 1
    )
    private void yichederrpg$preventItemDestruction(int amount, ServerLevel level, @Nullable LivingEntity entity,
                                                   Consumer<ItemStack> breakCallback, CallbackInfo ci) {
        ItemStack self = (ItemStack) (Object) this;
        if (!self.isDamageableItem()) {
            return;
        }

        if (amount > 0 && self.getDamageValue() + amount >= self.getMaxDamage()) {
            self.setDamageValue(self.getMaxDamage());
            ci.cancel();
        }
    }
}
