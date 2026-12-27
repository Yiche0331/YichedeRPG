package com.yichede.yichederrpg.equipment;

import com.yichede.yichederrpg.event.ItemDurabilityHandler;
import com.yichede.yichederrpg.registry.ModDataComponents;
import com.yichede.yichederrpg.platform.RpgItemDataBridge;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.gameevent.GameEvent;

public final class ElytraFusionHelper {

    private ElytraFusionHelper() {
    }

    public static boolean isFusionTarget(ItemStack stack) {
        return !stack.isEmpty()
                && stack.is(ItemTags.CHEST_ARMOR)
                && !stack.is(Items.ELYTRA)
                && stack.isDamageableItem();
    }

    public static boolean isFused(ItemStack stack) {
        return !stack.isEmpty()
                && RpgItemDataBridge.getOrDefault(stack, ModDataComponents.ELYTRA_FUSED, false);
    }

    public static boolean canFly(ItemStack stack) {
        return isFusionTarget(stack)
                && isFused(stack)
                && !ItemDurabilityHandler.isBroken(stack)
                && stack.getDamageValue() < stack.getMaxDamage() - 1;
    }

    public static boolean flightTick(ItemStack stack, LivingEntity entity, int flightTicks) {
        if (!canFly(stack)) {
            return false;
        }

        if (!entity.level().isClientSide()) {
            int nextFlightTick = flightTicks + 1;
            if (nextFlightTick % 10 == 0) {
                if (nextFlightTick % 20 == 0) {
                    stack.hurtAndBreak(1, entity, EquipmentSlot.CHEST);
                }
                entity.gameEvent(GameEvent.ELYTRA_GLIDE);
            }
        }
        return true;
    }

    public static void markFused(ItemStack stack) {
        RpgItemDataBridge.set(stack, ModDataComponents.ELYTRA_FUSED, true);
    }
}
