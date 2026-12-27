package com.yichede.yichederrpg.skill.skills;

import com.yichede.yichederrpg.YiCheDeRPG;
import com.yichede.yichederrpg.api.Rarity;
import com.yichede.yichederrpg.api.skill.SkillCastResult;
import com.yichede.yichederrpg.entity.MagicFireballEntity;
import com.yichede.yichederrpg.skill.ActiveSkill;
import com.yichede.yichederrpg.skill.StaffSpellWindup;
import com.yichede.yichederrpg.skill.SkillCastContext;
import com.yichede.yichederrpg.skill.SkillVisualEffects;
import com.yichede.yichederrpg.skill.rune.SkillRuneHooks;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

import java.util.Locale;

public class FireballSkill extends ActiveSkill {

    private static final int MAX_LEVEL = 10;

    public FireballSkill() {
        super(
                Identifier.fromNamespaceAndPath(YiCheDeRPG.MOD_ID, "fireball_spell"),
                Component.translatable("skill.yichederrpg.fireball_spell"),
                Rarity.RARE,
                MAX_LEVEL,
                100,
                18,
                32.0F
        );
    }

    @Override
    public int getManaCost(int level) {
        return 18 + level * 2;
    }

    @Override
    public int getCooldown(int level) {
        return Math.max(60, 110 - level * 4);
    }

    @Override
    public Component getDescription(int level) {
        int flatDamage = flatDamage(level);
        double radius = radius(level);
        double cooldown = getCooldown(level) / 20.0;
        return Component.translatable(
                "skill_desc.yichederrpg.fireball_spell",
                flatDamage,
                format(radius),
                burnSeconds(level),
                format(cooldown)
        );
    }

    @Override
    public SkillCastResult cast(Player player, int level) {
        var context = SkillCastContext.create(player, level);
        if (context.isEmpty()) {
            return SkillCastResult.success();
        }

        SkillCastContext ctx = context.get();
        StaffSpellWindup.WindupPose windupPose = StaffSpellWindup.currentOrMagicCirclePose(player);
        Vec3 start = windupPose.center();
        Vec3 direction = windupPose.direction();
        float damage = ctx.magicDamage(flatDamage(level), 0.45D);
        int runeLevel = SkillRuneHooks.variantLevel(player, getStringId());
        if (runeLevel > 0) {
            castSplitFlame(ctx, player, start, direction, damage, level, runeLevel);
        } else {
            shootFireball(ctx, player, start, direction, damage, (float) radius(level), burnSeconds(level) * 20,
                    1.45F + level * 0.035F, 0.45F);
        }

        SkillVisualEffects.play(ctx.level(), SkillVisualEffects.FIREBALL_CAST,
                start.subtract(direction.scale(0.55D)), start, radius(level), 1.0F, 0);
        ctx.level().playSound(null, player.getX(), player.getY(), player.getZ(),
                SoundEvents.BLAZE_SHOOT, SoundSource.PLAYERS, 0.85F, 1.15F);
        return SkillCastResult.success();
    }

    private static void castSplitFlame(SkillCastContext ctx, Player player, Vec3 start, Vec3 direction,
                                       float damage, int level, int runeLevel) {
        float mainDamage = damage * 0.78F;
        float branchDamage = damage * (0.28F + runeLevel * 0.03F);
        float mainRadius = (float) (radius(level) * 0.86D);
        float branchRadius = (float) (radius(level) * (0.52D + runeLevel * 0.04D));
        int burnTicks = burnSeconds(level) * 20;
        shootFireball(ctx, player, start, direction, mainDamage, mainRadius, burnTicks, 1.52F + level * 0.03F, 0.18F);

        double[] angles = runeLevel >= 3
                ? new double[]{-0.52D, -0.25D, 0.25D, 0.52D}
                : new double[]{-0.34D, 0.34D};
        for (double angle : angles) {
            Vec3 branchDirection = rotateHorizontal(direction, angle);
            shootFireball(ctx, player, start.add(branchDirection.scale(0.18D)), branchDirection,
                    branchDamage, branchRadius, Math.max(20, burnTicks / 2),
                    1.30F + runeLevel * 0.04F, 0.16F);
        }
    }

    private static void shootFireball(SkillCastContext ctx, Player player, Vec3 start, Vec3 direction,
                                      float damage, float radius, int burnTicks, float velocity, float inaccuracy) {
        MagicFireballEntity fireball = new MagicFireballEntity(ctx.level(), player, damage, radius, burnTicks);
        fireball.setPos(start.x, start.y, start.z);
        fireball.shoot(direction.x, direction.y, direction.z, velocity, inaccuracy);
        ctx.level().addFreshEntity(fireball);
    }

    private static Vec3 rotateHorizontal(Vec3 direction, double radians) {
        double cos = Math.cos(radians);
        double sin = Math.sin(radians);
        Vec3 rotated = new Vec3(
                direction.x * cos - direction.z * sin,
                direction.y * 0.72D,
                direction.x * sin + direction.z * cos
        );
        return rotated.lengthSqr() <= 1.0E-5D ? direction : rotated.normalize();
    }

    private static int flatDamage(int level) {
        return 10 + level * 9;
    }

    private static double radius(int level) {
        return 2.35D + level * 0.13D;
    }

    private static int burnSeconds(int level) {
        return 2 + level / 3;
    }

    private static String format(double value) {
        return String.format(Locale.ROOT, "%.1f", value);
    }
}
