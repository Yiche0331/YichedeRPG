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

public class SpiritBulletSweepSkill extends SpiritGunnerActiveSkill {
    public static final String ID = "spirit_bullet_sweep";

    public SpiritBulletSweepSkill() {
        super(ID, Rarity.UNCOMMON, 10, 90, 12.0F);
    }

    @Override
    public int getStaminaCost(int level) {
        return 22 + level * 3;
    }

    @Override
    public int getCooldown(int level) {
        return Math.max(65, 120 - level * 4);
    }

    @Override
    public Component getDescription(int level) {
        return Component.translatable("skill_desc.yichederrpg." + ID,
                salvos(level),
                flatDamage(level),
                SpiritGunnerSkillHelper.format(attackScale(level)),
                SpiritGunnerSkillHelper.format(length(level)),
                SpiritGunnerSkillHelper.format(getCooldown(level) / 20.0D));
    }

    @Override
    public SkillCastResult cast(Player player, int level) {
        if (!(player.level() instanceof ServerLevel serverLevel)) {
            return SkillCastResult.success();
        }

        int runeLevel = SkillRuneHooks.variantLevel(player, getStringId());
        for (int salvo = 0; salvo < salvos(level) + Math.max(0, runeLevel) / 2; salvo++) {
            int salvoIndex = salvo;
            SpellAnimationScheduler.schedule(serverLevel.getServer(), salvo * 3, server -> {
                if (player.isAlive() && player.level() instanceof ServerLevel currentLevel) {
                    fireSalvo(currentLevel, player, level, salvoIndex, runeLevel);
                }
            });
        }
        return SkillCastResult.success();
    }

    private static void fireSalvo(ServerLevel level, Player player, int skillLevel, int salvoIndex, int runeLevel) {
        float damage = SpiritGunnerSkillHelper.physicalDamage(player, flatDamage(skillLevel), attackScale(skillLevel));
        for (LivingEntity target : SpiritGunnerSkillHelper.coneTargets(level, player,
                length(skillLevel) + runeLevel * 0.35D, 33.0D + runeLevel * 2.0D, maxTargets(skillLevel) + runeLevel)) {
            SpiritGunnerSkillHelper.damage(level, player, target, damage);
        }

        SpiritGunnerSkillHelper.drawMuzzleFan(level, player, 5 + runeLevel, length(skillLevel) + runeLevel * 0.35D, 26.0D + runeLevel * 2.0D);
        SpiritGunnerSkillHelper.playFirearmShot(level, player, 0.62F, 1.18F + salvoIndex * 0.03F);
        level.playSound(null, player.getX(), player.getY(), player.getZ(),
                SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 0.18F, 1.75F);
    }

    private static int salvos(int level) {
        return 3 + Math.max(0, level - 1) / 4;
    }

    private static int maxTargets(int level) {
        return 4 + level / 3;
    }

    private static double length(int level) {
        return 6.8D + level * 0.25D;
    }

    private static int flatDamage(int level) {
        return 3 + level * 2;
    }

    private static double attackScale(int level) {
        return 0.13D + level * 0.010D;
    }
}
