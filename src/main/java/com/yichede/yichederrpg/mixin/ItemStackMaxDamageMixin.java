package com.yichede.yichederrpg.mixin;

import com.yichede.yichederrpg.api.Rarity;
import com.yichede.yichederrpg.equipment.EquipmentLevelHelper;
import com.yichede.yichederrpg.equipment.RiftGuardianWeaponHelper;
import com.yichede.yichederrpg.item.RiftHunterBowItem;
import com.yichede.yichederrpg.registry.ModDataComponents;
import com.yichede.yichederrpg.platform.RpgItemDataBridge;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ItemStack.class)
public abstract class ItemStackMaxDamageMixin {

    @Inject(method = "getMaxDamage", at = @At("RETURN"), cancellable = true)
    private void yichederrpg$applyRpgDurabilityBonus(CallbackInfoReturnable<Integer> cir) {
        ItemStack stack = (ItemStack) (Object) this;
        if (stack.isEmpty() || !RpgItemDataBridge.getOrDefault(stack, ModDataComponents.IS_RPG_EQUIPMENT, false)) {
            return;
        }

        int original = cir.getReturnValue();
        if (original <= 0) {
            return;
        }

        Rarity rarity = Rarity.fromIndex(RpgItemDataBridge.getOrDefault(stack, ModDataComponents.RARITY, 0));
        int equipmentLevel = EquipmentLevelHelper.getTotalGrowthLevel(stack);
        int adjusted = (int) Math.round(original * durabilityMultiplier(rarity)) + equipmentLevel * 5;
        int riftAdjusted = riftLegendaryDurability(stack, equipmentLevel);
        cir.setReturnValue(Math.max(Math.max(original, adjusted), riftAdjusted));
    }

    private static double durabilityMultiplier(Rarity rarity) {
        return switch (rarity) {
            case COMMON -> 1.0D;
            case UNCOMMON -> 1.3D;
            case RARE -> 1.5D;
            case EPIC -> 2.0D;
            case LEGENDARY -> 2.5D;
        };
    }

    private static int riftLegendaryDurability(ItemStack stack, int equipmentLevel) {
        int level = Math.max(1, equipmentLevel);
        String weaponId = RpgItemDataBridge.getOrDefault(stack, ModDataComponents.RIFT_GUARDIAN_WEAPON_ID, "");
        if (!weaponId.isBlank()) {
            return riftGuardianBaseDurability(weaponId) + level * 8;
        }
        if (stack.getItem() instanceof RiftHunterBowItem) {
            return 4800 + level * 8;
        }
        return 0;
    }

    private static int riftGuardianBaseDurability(String weaponId) {
        return switch (weaponId) {
            case RiftGuardianWeaponHelper.SHADOWSTEP_DAGGER,
                    RiftGuardianWeaponHelper.VENOMFANG_DAGGER,
                    RiftGuardianWeaponHelper.BLOODTRACE_DUALBLADE,
                    RiftGuardianWeaponHelper.NIGHTCROW_DAGGER,
                    RiftGuardianWeaponHelper.SOULBREAKER_STILETTO,
                    RiftGuardianWeaponHelper.PHANTOM_FANG_DAGGER -> 4600;
            case RiftGuardianWeaponHelper.VOID_FAULT_AXE,
                    RiftGuardianWeaponHelper.GATEBREAKER_MACE -> 5000;
            default -> 4800;
        };
    }
}
