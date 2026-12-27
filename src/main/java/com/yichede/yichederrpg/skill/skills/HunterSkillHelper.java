package com.yichede.yichederrpg.skill.skills;

import com.yichede.yichederrpg.accessory.EquippedWeaponHelper;
import com.yichede.yichederrpg.api.RPGSystemAPI;
import com.yichede.yichederrpg.attribute.AttributeTypes;
import com.yichede.yichederrpg.gm.RpgGmTestMode;
import com.yichede.yichederrpg.skill.SpellDamage;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.item.CrossbowItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

import java.util.Locale;

final class HunterSkillHelper {
    private HunterSkillHelper() {
    }

    static boolean hasUsableRangedWeapon(Player player) {
        if (RpgGmTestMode.isEnabled(player)) {
            return true;
        }
        return isRangedWeapon(EquippedWeaponHelper.getPrimaryWeapon(player))
                || isRangedWeapon(player.getMainHandItem())
                || isRangedWeapon(player.getOffhandItem());
    }

    static boolean isRangedWeapon(ItemStack stack) {
        return !stack.isEmpty()
                && (stack.getItem() instanceof BowItem
                || stack.getItem() instanceof CrossbowItem
                || stack.is(ItemTags.BOW_ENCHANTABLE)
                || stack.is(ItemTags.CROSSBOW_ENCHANTABLE));
    }

    static double physicalAttack(Player player) {
        return RPGSystemAPI.getAttributeAPI()
                .map(api -> api.getAttribute(player, AttributeTypes.PHYSICAL_ATTACK))
                .orElse(0.0D);
    }

    static float physicalDamage(Player player, double flatDamage, double attackScale) {
        return (float) Math.max(1.0D, flatDamage + physicalAttack(player) * attackScale);
    }

    static boolean damage(ServerLevel level, Player player, LivingEntity target, float damage) {
        return SpellDamage.physical(level, player, target, damage);
    }

    static Vec3 horizontalLook(Player player) {
        Vec3 look = player.getViewVector(1.0F);
        Vec3 horizontal = new Vec3(look.x, 0.0D, look.z);
        return horizontal.lengthSqr() < 0.001D ? new Vec3(0.0D, 0.0D, 1.0D) : horizontal.normalize();
    }

    static String format(double value) {
        return String.format(Locale.ROOT, "%.2f", value);
    }
}
