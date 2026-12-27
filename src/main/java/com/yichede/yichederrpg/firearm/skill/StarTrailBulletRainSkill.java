package com.yichede.yichederrpg.firearm.skill;

import com.yichede.yichederrpg.api.Rarity;
import com.yichede.yichederrpg.api.skill.SkillCastResult;
import com.yichede.yichederrpg.skill.SpellAnimationScheduler;
import com.yichede.yichederrpg.skill.rune.SkillRuneHooks;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

public class StarTrailBulletRainSkill extends SpiritGunnerActiveSkill {
    public static final String ID = "startrail_bullet_rain";

    public StarTrailBulletRainSkill() {
        super(ID, Rarity.RARE, 10, 160, 30.0F);
    }

    @Override
    public int getStaminaCost(int level) {
        return 30 + level * 3;
    }

    @Override
    public int getCooldown(int level) {
        return Math.max(95, 165 - level * 6);
    }

    @Override
    public Component getDescription(int level) {
        return Component.translatable("skill_desc.yichederrpg." + ID,
                waves(level),
                flatDamage(level),
                SpiritGunnerSkillHelper.format(attackScale(level)),
                SpiritGunnerSkillHelper.format(radius(level)),
                SpiritGunnerSkillHelper.format(getCooldown(level) / 20.0D));
    }

    @Override
    public SkillCastResult cast(Player player, int level) {
        if (!(player.level() instanceof ServerLevel serverLevel)) {
            return SkillCastResult.success();
        }

        Vec3 center = SpiritGunnerSkillHelper.lookCenter(player, castRange);
        int runeLevel = SkillRuneHooks.variantLevel(player, getStringId());
        for (int wave = 0; wave < waves(level) + Math.max(0, runeLevel); wave++) {
            int waveIndex = wave;
            SpellAnimationScheduler.schedule(serverLevel.getServer(), wave * Math.max(5, 8 - runeLevel), server -> {
                if (player.isAlive() && player.level() instanceof ServerLevel currentLevel) {
                    pulse(currentLevel, player, center, level, waveIndex, runeLevel);
                }
            });
        }

        serverLevel.playSound(null, center.x, center.y, center.z,
                SoundEvents.BEACON_POWER_SELECT, SoundSource.PLAYERS, 0.7F, 1.55F);
        return SkillCastResult.success();
    }

    private static void pulse(ServerLevel level, Player player, Vec3 center, int skillLevel, int waveIndex, int runeLevel) {
        float damage = SpiritGunnerSkillHelper.physicalDamage(player, flatDamage(skillLevel), attackScale(skillLevel));
        double radius = radius(skillLevel) + runeLevel * 0.18D;
        for (LivingEntity target : SpiritGunnerSkillHelper.areaTargets(level, player, center, radius, 5.0D, 16 + runeLevel * 2)) {
            SpiritGunnerSkillHelper.damage(level, player, target, damage);
        }

        for (int i = 0; i < 7 + runeLevel; i++) {
            SpiritGunnerSkillHelper.drawFallingRound(level, center, radius, waveIndex * 7 + i);
        }
        SpiritGunnerSkillHelper.playStartrailField(level, center, radius);
        level.playSound(null, center.x, center.y, center.z,
                SoundEvents.CROSSBOW_HIT, SoundSource.PLAYERS, 0.55F, 1.35F + waveIndex * 0.04F);
    }

    private static int waves(int level) {
        return 4 + level / 3;
    }

    private static double radius(int level) {
        return 3.0D + level * 0.14D;
    }

    private static int flatDamage(int level) {
        return 7 + level * 3;
    }

    private static double attackScale(int level) {
        return 0.18D + level * 0.014D;
    }
}
