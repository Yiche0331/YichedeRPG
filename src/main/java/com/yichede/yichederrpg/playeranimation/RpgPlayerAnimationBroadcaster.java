package com.yichede.yichederrpg.playeranimation;

import com.yichede.yichederrpg.accessory.EquippedWeaponHelper;
import com.yichede.yichederrpg.network.packet.SyncPlayerAnimationPacket;
import com.yichede.yichederrpg.network.packet.WeaponAttackVisualPacket;
import com.yichede.yichederrpg.platform.RpgNetworkBridge;
import com.yichede.yichederrpg.skill.SkillWeaponRequirementHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;

import java.util.Locale;

public final class RpgPlayerAnimationBroadcaster {
    private static final int SKILL_PRIORITY = 20;
    private static final int WEAPON_SKILL_PRIORITY = 25;

    private RpgPlayerAnimationBroadcaster() {
    }

    public static void playSkillAnimation(ServerPlayer player, String skillId) {
        if (player == null || skillId == null || skillId.isBlank()) {
            return;
        }
        AnimationChoice animation = chooseSkillAnimation(player, skillId);
        WeaponAttackVisualPacket.refreshActive(player);
        play(player, animation.id(), animation.durationTicks(), SKILL_PRIORITY);
    }

    public static void playFirearmShotAnimation(ServerPlayer player, int durationTicks) {
        play(player, RpgPlayerAnimationIds.FIREARM_SHOOT, durationTicks, WEAPON_SKILL_PRIORITY);
    }

    private static void play(ServerPlayer player, String animationId, int durationTicks, int priority) {
        if (player == null || animationId == null || animationId.isBlank() || durationTicks <= 0) {
            return;
        }
        RpgNetworkBridge.sendToTrackingAndSelf(
                player,
                new SyncPlayerAnimationPacket(player.getUUID(), animationId, durationTicks, priority)
        );
    }

    private static AnimationChoice chooseSkillAnimation(ServerPlayer player, String skillId) {
        String id = skillId.toLowerCase(Locale.ROOT);
        if (isStaffCast(player, id)) {
            return new AnimationChoice(RpgPlayerAnimationIds.SKILL_CAST, 22);
        }
        if (isDaggerStyle(player)) {
            return chooseDaggerAnimation(id);
        }
        if (containsAny(id, "dash", "step", "retreat", "charge")) {
            return new AnimationChoice(RpgPlayerAnimationIds.SKILL_DASH, 14);
        }
        if (containsAny(id, "shot", "shoot", "arrow", "bow", "throw", "gun", "bullet", "marksman")) {
            return new AnimationChoice(RpgPlayerAnimationIds.SKILL_SHOOT, 18);
        }
        if (containsAny(id, "slash", "strike", "cleave", "blade", "cut", "stab", "execute", "whirlwind")) {
            return new AnimationChoice(RpgPlayerAnimationIds.SKILL_SLASH, 18);
        }
        return new AnimationChoice(RpgPlayerAnimationIds.SKILL_CAST, 22);
    }

    private static AnimationChoice chooseDaggerAnimation(String skillId) {
        if (containsAny(skillId, "dash", "step", "shadow_step", "shadowstep", "retreat", "evasion", "smoke")) {
            return new AnimationChoice(RpgPlayerAnimationIds.DAGGER_DASH, 16);
        }
        if (containsAny(skillId, "stab", "backstab", "execute", "execution", "assassin", "mark", "poison", "critical")) {
            return new AnimationChoice(RpgPlayerAnimationIds.DAGGER_STAB, 14);
        }
        return new AnimationChoice(RpgPlayerAnimationIds.DAGGER_SLASH, 14);
    }

    private static boolean isStaffCast(ServerPlayer player, String skillId) {
        if (containsAny(skillId, "dash", "step", "retreat", "charge")) {
            return false;
        }
        ItemStack weapon = EquippedWeaponHelper.getPrimaryWeapon(player);
        return SkillWeaponRequirementHelper.isStaff(weapon);
    }

    private static boolean isDaggerStyle(ServerPlayer player) {
        ItemStack primary = EquippedWeaponHelper.getPrimaryWeapon(player);
        return SkillWeaponRequirementHelper.isDagger(primary)
                || SkillWeaponRequirementHelper.isDagger(player.getOffhandItem());
    }

    private static boolean containsAny(String value, String... needles) {
        for (String needle : needles) {
            if (value.contains(needle)) {
                return true;
            }
        }
        return false;
    }

    private record AnimationChoice(String id, int durationTicks) {
    }
}
