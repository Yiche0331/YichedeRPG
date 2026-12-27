package com.yichede.yichederrpg.skill.skills;

import com.yichede.yichederrpg.YiCheDeRPG;
import com.yichede.yichederrpg.api.Rarity;
import com.yichede.yichederrpg.api.skill.SkillCastResult;
import com.yichede.yichederrpg.skill.ActiveSkill;
import com.yichede.yichederrpg.skill.SkillCastContext;
import com.yichede.yichederrpg.skill.SpellAnimationScheduler;
import com.yichede.yichederrpg.skill.SpellArea;
import com.yichede.yichederrpg.skill.SpellControlHelper;
import com.yichede.yichederrpg.skill.SpellDamage;
import com.yichede.yichederrpg.skill.SpellEntityHelper;
import com.yichede.yichederrpg.skill.SpellTargeting;
import com.yichede.yichederrpg.skill.SkillVisualEffects;
import com.yichede.yichederrpg.skill.rune.SkillRuneHooks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

import java.util.Locale;
import java.util.UUID;

public class EarthSpikeSkill extends ActiveSkill {

    private static final int CAST_DELAY_TICKS = 8;

    public EarthSpikeSkill() {
        super(
                Identifier.fromNamespaceAndPath(YiCheDeRPG.MOD_ID, "earth_spike"),
                Component.translatable("skill.yichederrpg.earth_spike"),
                Rarity.RARE,
                10,
                100,
                22,
                28.0F
        );
    }

    @Override
    public int getManaCost(int level) {
        return 22 + level * 2;
    }

    @Override
    public int getCooldown(int level) {
        return Math.max(60, 105 - level * 4);
    }

    @Override
    public Component getDescription(int level) {
        return Component.translatable(
                "skill_desc.yichederrpg.earth_spike",
                flatDamage(level),
                format(radius(level)),
                format(knockUp(level)),
                format(getCooldown(level) / 20.0D)
        );
    }

    @Override
    public SkillCastResult cast(Player player, int level) {
        var context = SkillCastContext.create(player, level);
        if (context.isEmpty()) {
            return SkillCastResult.success();
        }

        SkillCastContext ctx = context.get();
        ServerLevel serverLevel = ctx.level();
        SpellTargeting.SpellHit hit = ctx.lookHit(castRange);
        Vec3 center = castCenter(hit);
        Vec3 ground = snapToGround(serverLevel, center);
        ResourceKey<Level> dimension = serverLevel.dimension();
        UUID casterId = player.getUUID();
        float damage = ctx.magicDamage(flatDamage(level), 0.45D);
        double areaRadius = radius(level);
        double launch = knockUp(level);
        int runeLevel = SkillRuneHooks.variantLevel(player, getStringId());

        renderWarning(serverLevel, ground, areaRadius);
        serverLevel.playSound(null, ground.x, ground.y, ground.z,
                SoundEvents.STONE.breakSound().orElseThrow().value(), SoundSource.PLAYERS, 0.65F, 0.65F);

        SpellAnimationScheduler.schedule(serverLevel.getServer(), CAST_DELAY_TICKS, server -> {
            ServerLevel levelRef = server.getLevel(dimension);
            Player caster = server.getPlayerList().getPlayer(casterId);
            if (levelRef == null || caster == null) {
                return;
            }

            renderSpikeBurst(levelRef, ground, areaRadius);
            damageArea(levelRef, caster, ground, areaRadius, damage, launch);
        });

        if (runeLevel > 0) {
            SpellAnimationScheduler.schedule(serverLevel.getServer(), CAST_DELAY_TICKS + 6, server -> {
                ServerLevel levelRef = server.getLevel(dimension);
                Player caster = server.getPlayerList().getPlayer(casterId);
                if (levelRef == null || caster == null) {
                    return;
                }

                double echoRadius = areaRadius * (0.62D + runeLevel * 0.05D);
                renderSpikeBurst(levelRef, ground, echoRadius);
                damageArea(levelRef, caster, ground, echoRadius, damage * (0.22F + runeLevel * 0.05F), launch * 0.62D);
            });
        }

        return SkillCastResult.success();
    }

    private static Vec3 castCenter(SpellTargeting.SpellHit hit) {
        Entity entity = hit.entity();
        if (entity != null && entity.isAlive()) {
            return entity.position();
        }
        return hit.location();
    }

    private static Vec3 snapToGround(ServerLevel level, Vec3 pos) {
        BlockPos.MutableBlockPos cursor = BlockPos.containing(pos.x, pos.y, pos.z).mutable();
        int minY = level.getMinY();
        int maxY = level.getMaxY() - 1;
        cursor.setY(Math.max(minY, Math.min(maxY, cursor.getY())));

        for (int i = 0; i < 14 && cursor.getY() >= minY; i++) {
            if (isSolid(level, cursor)) {
                return new Vec3(pos.x, cursor.getY() + 1.0D, pos.z);
            }
            cursor.move(Direction.DOWN);
        }
        return pos;
    }

    private static boolean isSolid(ServerLevel level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        return !state.isAir() && !state.getCollisionShape(level, pos).isEmpty();
    }

    private static void damageArea(ServerLevel level, Player caster, Vec3 center,
                                   double radius, float damage, double knockUp) {
        SpellEntityHelper.hurtEndCrystals(level, caster, center.add(0.0D, 1.0D, 0.0D), radius + 0.65D, damage);
        for (LivingEntity target : SpellArea.livingTargets(level, caster, center, radius, 2.6D)) {
            SpellDamage.magic(level, caster, target, damage);
            if (SpellControlHelper.isControlImmune(target)) {
                renderControlImmuneCrack(level, target);
                continue;
            }

            Vec3 current = target.getDeltaMovement();
            target.setDeltaMovement(current.x * 0.45D, Math.max(current.y, knockUp), current.z * 0.45D);
            target.syncVelocity = true;
        }
    }

    private static void renderWarning(ServerLevel level, Vec3 center, double radius) {
        SkillVisualEffects.play(level, SkillVisualEffects.EARTH_WARNING, center, radius);
    }

    private static void renderSpikeBurst(ServerLevel level, Vec3 center, double radius) {
        SkillVisualEffects.play(level, SkillVisualEffects.EARTH_BURST, center, radius);

        level.playSound(null, center.x, center.y, center.z,
                SoundEvents.GENERIC_EXPLODE.value(), SoundSource.PLAYERS, 0.82F, 0.68F);
        level.playSound(null, center.x, center.y, center.z,
                SoundEvents.STONE.breakSound().orElseThrow().value(), SoundSource.PLAYERS, 1.25F, 0.48F);
    }

    private static void renderControlImmuneCrack(ServerLevel level, LivingEntity target) {
        SkillVisualEffects.play(level, SkillVisualEffects.EARTH_IMMUNE,
                target.position().add(0.0D, target.getBbHeight() * 0.35D, 0.0D),
                target.getBbWidth());
    }

    private static int flatDamage(int level) {
        return 12 + level * 10;
    }

    private static double radius(int level) {
        return 1.75D + level * 0.10D;
    }

    private static double knockUp(int level) {
        return Math.min(0.72D, 0.42D + level * 0.025D);
    }

    private static String format(double value) {
        return String.format(Locale.ROOT, "%.1f", value);
    }
}
