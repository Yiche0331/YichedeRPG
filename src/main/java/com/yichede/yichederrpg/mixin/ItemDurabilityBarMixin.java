package com.yichede.yichederrpg.mixin;

import com.yichede.yichederrpg.registry.ModDataComponents;
import com.yichede.yichederrpg.platform.RpgItemDataBridge;
import net.minecraft.util.Mth;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Item.class)
public abstract class ItemDurabilityBarMixin {

    @Inject(method = "getBarWidth", at = @At("HEAD"), cancellable = true)
    private void yichederrpg$useRpgDurabilityForBarWidth(ItemStack stack, CallbackInfoReturnable<Integer> cir) {
        if (!usesRpgDurability(stack)) {
            return;
        }

        int max = stack.getMaxDamage();
        if (max <= 0) {
            return;
        }
        int damage = Math.clamp(stack.getDamageValue(), 0, max);
        cir.setReturnValue(Math.clamp(Math.round(13.0F - (float) damage * 13.0F / (float) max), 0, 13));
    }

    @Inject(method = "getBarColor", at = @At("HEAD"), cancellable = true)
    private void yichederrpg$useRpgDurabilityForBarColor(ItemStack stack, CallbackInfoReturnable<Integer> cir) {
        if (!usesRpgDurability(stack)) {
            return;
        }

        int max = stack.getMaxDamage();
        if (max <= 0) {
            return;
        }
        int damage = Math.clamp(stack.getDamageValue(), 0, max);
        float remaining = Math.max(0.0F, ((float) max - (float) damage) / (float) max);
        cir.setReturnValue(Mth.hsvToRgb(remaining / 3.0F, 1.0F, 1.0F));
    }

    private static boolean usesRpgDurability(ItemStack stack) {
        return !stack.isEmpty()
                && stack.isDamageableItem()
                && RpgItemDataBridge.getOrDefault(stack, ModDataComponents.IS_RPG_EQUIPMENT, false);
    }
}
