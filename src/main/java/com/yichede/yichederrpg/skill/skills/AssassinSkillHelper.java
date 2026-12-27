package com.yichede.yichederrpg.skill.skills;

import com.yichede.yichederrpg.accessory.EquippedWeaponHelper;
import com.yichede.yichederrpg.equipment.EquipmentSetHelper;
import com.yichede.yichederrpg.equipment.RiftGuardianWeaponHelper;
import com.yichede.yichederrpg.event.ItemDurabilityHandler;
import com.yichede.yichederrpg.gm.RpgGmTestMode;
import com.yichede.yichederrpg.skill.SkillCastContext;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

final class AssassinSkillHelper {
    private AssassinSkillHelper() {
    }

    static boolean hasUsableDagger(Player player) {
        if (RpgGmTestMode.isEnabled(player)) {
            return true;
        }
        return isUsableDagger(player, EquippedWeaponHelper.getPrimaryWeapon(player)) || isUsableDagger(player, player.getOffhandItem());
    }

    static boolean isUsableDagger(Player player, ItemStack stack) {
        if (RpgGmTestMode.isEnabled(player)) {
            return true;
        }
        return RiftGuardianWeaponHelper.isAssassinDagger(stack)
                && !ItemDurabilityHandler.isBroken(stack)
                && EquipmentSetHelper.canUse(player, stack);
    }

    static boolean isBackstab(Player player, LivingEntity target) {
        Vec3 attackerDirection = player.position().subtract(target.position()).normalize();
        Vec3 targetLook = target.getLookAngle().normalize();
        return targetLook.dot(attackerDirection) < -0.45D;
    }

    static double physicalAttack(Player player) {
        return SkillCastContext.create(player, 1)
                .map(SkillCastContext::physicalAttack)
                .orElse(0.0D);
    }
}
