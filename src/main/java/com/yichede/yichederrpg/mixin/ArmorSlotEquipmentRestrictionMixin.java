package com.yichede.yichederrpg.mixin;

import com.yichede.yichederrpg.equipment.EquipmentWearRestrictionHelper;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.inventory.ArmorSlot;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ArmorSlot.class)
public abstract class ArmorSlotEquipmentRestrictionMixin {
    @Shadow
    @Final
    private LivingEntity owner;

    @Shadow
    @Final
    private EquipmentSlot slot;

    @Inject(method = "mayPlace", at = @At("HEAD"), cancellable = true)
    private void yichederrpg$blockRestrictedEquipment(ItemStack stack, CallbackInfoReturnable<Boolean> cir) {
        if (!EquipmentWearRestrictionHelper.canEquipInSlot(owner, stack, slot)) {
            cir.setReturnValue(false);
        }
    }
}
