package com.yichede.yichederrpg.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(targets = "org.anti_ad.mc.ipnext.integration.SlotIntegrationHints", remap = false)
public abstract class InventoryProfilesNextSpaceRingIgnoreMixin {
    private static final String SPACE_RING_SLOT = "com.yichede.yichederrpg.accessory.InventorySpaceRingSlot";
    private static Object ignoredSlotData;

    @Inject(method = "hintFor", at = @At("HEAD"), cancellable = true, remap = false)
    private void yichederrpg$ignoreSpaceRingSlot(String className, CallbackInfoReturnable<Object> cir) {
        if (!SPACE_RING_SLOT.equals(className)) {
            return;
        }
        Object data = ignoredSlotData();
        if (data != null) {
            cir.setReturnValue(data);
        }
    }

    private static Object ignoredSlotData() {
        if (ignoredSlotData != null) {
            return ignoredSlotData;
        }
        try {
            Class<?> dataClass = Class.forName("org.anti_ad.mc.ipnext.integration.SlotIntegrationData");
            ignoredSlotData = dataClass.getConstructor(boolean.class).newInstance(true);
            return ignoredSlotData;
        } catch (ReflectiveOperationException ignored) {
            return null;
        }
    }
}
