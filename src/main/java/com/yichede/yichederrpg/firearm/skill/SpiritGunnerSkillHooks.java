package com.yichede.yichederrpg.firearm.skill;

import com.yichede.yichederrpg.api.skill.ISkillAPI;
import com.yichede.yichederrpg.firearm.entity.FirearmBulletEntity;
import com.yichede.yichederrpg.skill.SkillUsageHelper;
import com.yichede.yichederrpg.skill.SkillVisualEffects;
import com.yichede.yichederrpg.skill.rune.SkillRuneHooks;
import com.yichede.yichederrpg.skilltree.SkillTreeRules;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public final class SpiritGunnerSkillHooks {
    public static final String STEADY_GRIP = "yichederrpg:steady_grip";
    public static final String SPIRIT_ROUND = "yichederrpg:spirit_round";
    public static final String OVERCHARGED_SHOT = "yichederrpg:overcharged_shot";
    private static final long STEADY_GRIP_EFFECT_INTERVAL = 8L;
    private static final Map<UUID, Long> LAST_STEADY_GRIP_EFFECT = new HashMap<>();

    private SpiritGunnerSkillHooks() {
    }

    public static float modifySpread(Player player, float spreadDegrees) {
        int level = equippedPassiveLevel(player, STEADY_GRIP);
        if (level <= 0) {
            return spreadDegrees;
        }
        SkillUsageHelper.recordTrigger(player, STEADY_GRIP);
        playSteadyGripEffect(player, level);
        return previewSpread(player, spreadDegrees);
    }

    /** Read-only counterpart for the HUD; must not trigger skills or particles during rendering. */
    public static float previewSpread(Player player, float spreadDegrees) {
        int level = equippedPassiveLevel(player, STEADY_GRIP);
        if (level <= 0) return spreadDegrees;
        int runeLevel = SkillRuneHooks.variantLevel(player, STEADY_GRIP);
        return spreadDegrees * Math.max(0.42F, 1.0F - level * 0.06F - runeLevel * 0.04F);
    }

    public static float modifyRecoil(Player player, float recoil) {
        int level = equippedPassiveLevel(player, STEADY_GRIP);
        if (level <= 0) {
            return recoil;
        }
        int runeLevel = SkillRuneHooks.variantLevel(player, STEADY_GRIP);
        return recoil * Math.max(0.48F, 1.0F - level * 0.055F - runeLevel * 0.035F);
    }

    public static float modifyBulletDamage(ISkillAPI api, Player player, FirearmBulletEntity bullet,
                                           LivingEntity target, float damage) {
        int level = equippedPassiveLevel(api, player, SPIRIT_ROUND);
        if (level <= 0) {
            return damage;
        }
        SkillUsageHelper.recordTrigger(player, SPIRIT_ROUND);
        if (player.level() instanceof ServerLevel serverLevel) {
            SkillVisualEffects.play(serverLevel, SkillVisualEffects.SPIRIT_ROUND_EMPOWER,
                    bullet.position(), center(target), 0.75D, 0.75F + level * 0.06F, 0);
        }
        int runeLevel = SkillRuneHooks.variantLevel(player, SPIRIT_ROUND);
        float modified = damage * (1.0F + level * 0.035F + runeLevel * 0.025F);
        return SkillTreeRules.adjustBonusDamage(player, SPIRIT_ROUND, damage, modified);
    }

    private static void playSteadyGripEffect(Player player, int level) {
        if (!(player.level() instanceof ServerLevel serverLevel)) {
            return;
        }
        long now = serverLevel.getGameTime();
        UUID uuid = player.getUUID();
        long last = LAST_STEADY_GRIP_EFFECT.getOrDefault(uuid, Long.MIN_VALUE);
        if (now - last < STEADY_GRIP_EFFECT_INTERVAL) {
            return;
        }
        LAST_STEADY_GRIP_EFFECT.put(uuid, now);
        Vec3 pos = center(player);
        SkillVisualEffects.play(serverLevel, SkillVisualEffects.STEADY_GRIP_STABILIZE,
                pos, pos.add(player.getLookAngle().scale(1.1D)), 0.65D, 0.62F + level * 0.04F, 0);
    }

    private static Vec3 center(LivingEntity entity) {
        return entity.position().add(0.0D, entity.getBbHeight() * 0.55D, 0.0D);
    }

    private static int equippedPassiveLevel(Player player, String skillId) {
        return com.yichede.yichederrpg.api.RPGSystemAPI.getSkillAPI()
                .map(api -> equippedPassiveLevel(api, player, skillId))
                .orElse(0);
    }

    private static int equippedPassiveLevel(ISkillAPI api, Player player, String skillId) {
        if (api == null || player == null || !api.getEquippedPassiveSkills(player).contains(skillId)) {
            return 0;
        }
        return api.getSkillLevel(player, skillId);
    }
}
