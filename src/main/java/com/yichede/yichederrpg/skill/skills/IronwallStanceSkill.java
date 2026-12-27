package com.yichede.yichederrpg.skill.skills;

import com.yichede.yichederrpg.YiCheDeRPG;
import com.yichede.yichederrpg.platform.RpgDamageBridge;
import com.yichede.yichederrpg.api.Rarity;
import com.yichede.yichederrpg.api.skill.SkillCastResult;
import com.yichede.yichederrpg.entity.WarriorSkillEffectEntity;
import com.yichede.yichederrpg.skill.ActiveSkill;
import com.yichede.yichederrpg.skill.SkillVisualEffects;
import com.yichede.yichederrpg.skill.SpellArea;
import com.yichede.yichederrpg.skill.SpellControlHelper;
import com.yichede.yichederrpg.skill.rune.SkillRuneHooks;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

public class IronwallStanceSkill extends ActiveSkill {
    private static final int DURATION_TICKS = 120;

    public IronwallStanceSkill() {
        super(
                Identifier.fromNamespaceAndPath(YiCheDeRPG.MOD_ID, "ironwall_stance"),
                Component.translatable("skill.yichederrpg.ironwall_stance"),
                Rarity.RARE,
                10,
                560,
                0,
                0.0F
        );
    }

    @Override
    public int getManaCost(int level) {
        return 0;
    }

    @Override
    public int getStaminaCost(int level) {
        return 35 + level * 3;
    }

    @Override
    public int getCooldown(int level) {
        return Math.max(320, 560 - level * 16);
    }

    @Override
    public Component getDescription(int level) {
        return Component.translatable(
                "skill_desc.yichederrpg.ironwall_stance",
                WarriorSkillHelper.format(DURATION_TICKS / 20.0D),
                WarriorSkillHelper.format(reduction(level)),
                WarriorSkillHelper.format(getCooldown(level) / 20.0D)
        );
    }

    @Override
    public SkillCastResult cast(Player player, int level) {
        if (!(player.level() instanceof ServerLevel serverLevel)) {
            return SkillCastResult.success();
        }

        WarriorSkillEffectHandler.applyIronwall(player, DURATION_TICKS, reduction(level));
        RpgDamageBridge.addEffect(player, new MobEffectInstance(MobEffects.SLOWNESS, DURATION_TICKS, 1, false, false, true));
        int runeLevel = SkillRuneHooks.variantLevel(player, getStringId());
        if (runeLevel > 0) {
            double radius = 2.25D + runeLevel * 0.28D;
            for (LivingEntity target : SpellArea.livingTargets(serverLevel, player, player.position(), radius, 2.0D, 10 + runeLevel * 2)) {
                RpgDamageBridge.addEffect(target, new MobEffectInstance(MobEffects.SLOWNESS,
                        34 + runeLevel * 6, 1, false, true, true), player);
                if (!SpellControlHelper.isControlImmune(target)) {
                    Vec3 away = target.position().subtract(player.position());
                    Vec3 horizontal = new Vec3(away.x, 0.0D, away.z);
                    if (horizontal.lengthSqr() > 0.001D) {
                        Vec3 push = horizontal.normalize().scale(0.28D + runeLevel * 0.04D);
                        RpgDamageBridge.push(target, push.x, 0.12D, push.z);
                        target.syncVelocity = true;
                    }
                }
            }
        }

        WarriorSkillHelper.spawnEffect(serverLevel, player.position().add(0.0D, 0.05D, 0.0D),
                WarriorSkillEffectEntity.IRONWALL_STANCE, WarriorSkillHelper.horizontalLook(player), 1.0F, 70);
        SkillVisualEffects.play(serverLevel, SkillVisualEffects.IRONWALL_STANCE_AURA,
                player.position().add(0.0D, 1.0D, 0.0D), 1.0D, level, 0);
        serverLevel.playSound(null, player.getX(), player.getY(), player.getZ(),
                SoundEvents.SHIELD_BLOCK, SoundSource.PLAYERS, 1.0F, 0.72F);
        serverLevel.playSound(null, player.getX(), player.getY(), player.getZ(),
                SoundEvents.ANVIL_LAND, SoundSource.PLAYERS, 0.22F, 0.65F);
        return SkillCastResult.success();
    }

    private static double reduction(int level) {
        return 15.0D + level * 1.5D;
    }
}
