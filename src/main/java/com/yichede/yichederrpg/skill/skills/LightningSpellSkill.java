package com.yichede.yichederrpg.skill.skills;

import com.yichede.yichederrpg.YiCheDeRPG;
import com.yichede.yichederrpg.api.Rarity;
import com.yichede.yichederrpg.api.skill.SkillCastResult;
import com.yichede.yichederrpg.skill.ActiveSkill;
import com.yichede.yichederrpg.skill.SkillCastContext;
import com.yichede.yichederrpg.skill.SpellAnimationScheduler;
import com.yichede.yichederrpg.skill.SpellArea;
import com.yichede.yichederrpg.skill.SpellDamage;
import com.yichede.yichederrpg.skill.SpellEntityHelper;
import com.yichede.yichederrpg.skill.SpellTargeting;
import com.yichede.yichederrpg.skill.StaffSpellWindup;
import com.yichede.yichederrpg.skill.SkillVisualEffects;
import com.yichede.yichederrpg.skill.rune.SkillRuneHooks;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

import java.util.Comparator;
import java.util.HashSet;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;

public class LightningSpellSkill extends ActiveSkill {

    private static final String SHOCK_UNTIL_KEY = "yichederrpg:lightning_spell_shock_until";
    private static final int CAST_DELAY_TICKS = 10;

    public LightningSpellSkill() {
        super(
                Identifier.fromNamespaceAndPath(YiCheDeRPG.MOD_ID, "lightning_spell"),
                Component.translatable("skill.yichederrpg.lightning_spell"),
                Rarity.EPIC,
                10,
                140,
                24,
                30.0F
        );
    }

    @Override
    public int getManaCost(int level) {
        return 24 + level * 3;
    }

    @Override
    public int getCooldown(int level) {
        return Math.max(80, 150 - level * 5);
    }

    @Override
    public Component getDescription(int level) {
        int flatDamage = flatDamage(level);
        int chains = chainCount(level);
        double cooldown = getCooldown(level) / 20.0;
        return Component.translatable(
                "skill_desc.yichederrpg.lightning_spell",
                flatDamage,
                chains,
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
        ServerLevel serverLevel = ctx.level();
        SpellTargeting.SpellHit hit = ctx.lookHit(castRange);
        Vec3 impact = hit.location();
        Entity primaryEntity = hit.entity();
        LivingEntity primary = hit.target();
        float damage = ctx.magicDamage(flatDamage(level), 0.48D);
        int runeLevel = SkillRuneHooks.variantLevel(player, getStringId());

        renderCasting(serverLevel, player, impact);
        renderWarning(serverLevel, impact);

        SpellAnimationScheduler.schedule(serverLevel.getServer(), CAST_DELAY_TICKS, server -> {
            ServerLevel levelRef = server.getLevel(serverLevel.dimension());
            Player caster = server.getPlayerList().getPlayer(player.getUUID());
            if (levelRef == null || caster == null) {
                return;
            }

            Vec3 strikePos = primaryEntity != null && primaryEntity.isAlive()
                    ? primaryEntity.position().add(0.0D, primaryEntity.getBbHeight() * 0.5D, 0.0D)
                    : impact;
            strikeArea(levelRef, caster, strikePos, primary, damage, level, runeLevel);
        });

        return SkillCastResult.success();
    }

    private static void strikeArea(ServerLevel level, Player caster, Vec3 impact,
                                   LivingEntity primary, float damage, int skillLevel, int runeLevel) {
        spawnLightning(level, impact);
        SkillVisualEffects.play(level, SkillVisualEffects.LIGHTNING_STRIKE, impact, 1.0D);
        level.playSound(null, impact.x, impact.y, impact.z, SoundEvents.LIGHTNING_BOLT_THUNDER, SoundSource.PLAYERS, 0.9F, 1.15F);

        Set<UUID> hitEntities = new HashSet<>();
        LivingEntity chainStart = null;
        SpellEntityHelper.hurtEndCrystals(level, caster, impact, 1.9D, damage);
        if (primary != null && primary.isAlive() && primary.position().distanceToSqr(impact) <= 16.0D) {
            applyLightningDamage(level, caster, primary, damage);
            hitEntities.add(primary.getUUID());
            chainStart = primary;
        }

        for (LivingEntity nearby : SpellArea.livingTargets(level, caster, impact, 1.75D, 1.75D)) {
            if (hitEntities.contains(nearby.getUUID())) {
                continue;
            }
            applyLightningDamage(level, caster, nearby, damage * 0.65F);
            hitEntities.add(nearby.getUUID());
            if (chainStart == null) {
                chainStart = nearby;
            }
        }

        int chains = chainCount(skillLevel) + Math.max(0, runeLevel);
        if (chainStart != null && chains > 0) {
            float chainDamage = runeLevel > 0 ? damage * 0.62F : damage * 0.72F;
            int delay = runeLevel > 0 ? Math.max(2, 5 - runeLevel) : 4;
            double chainRange = runeLevel > 0 ? 6.0D + runeLevel * 1.35D : 6.0D;
            chainLightning(level, caster, chainStart, hitEntities, chains, chainDamage, delay, chainRange);
        }
    }

    private static void chainLightning(ServerLevel level, Player caster, LivingEntity from,
                                       Set<UUID> hitEntities, int remaining, float damage, int delayTicks,
                                       double chainRange) {
        if (remaining <= 0 || from == null || !from.isAlive()) {
            return;
        }

        LivingEntity next = findNearestChainTarget(level, caster, from, hitEntities, chainRange);
        if (next == null) {
            return;
        }

        SpellAnimationScheduler.schedule(level.getServer(), delayTicks, server -> {
            ServerLevel levelRef = server.getLevel(level.dimension());
            Player casterRef = server.getPlayerList().getPlayer(caster.getUUID());
            if (levelRef == null || casterRef == null || !from.isAlive() || !next.isAlive()) {
                return;
            }

            Vec3 start = from.getEyePosition();
            Vec3 end = next.getEyePosition();
            drawArc(levelRef, start, end);
            applyLightningDamage(levelRef, casterRef, next, damage);
            hitEntities.add(next.getUUID());
            chainLightning(levelRef, casterRef, next, hitEntities, remaining - 1, damage * 0.72F, delayTicks, chainRange);
        });
    }

    private static LivingEntity findNearestChainTarget(ServerLevel level, Player caster, LivingEntity from,
                                                       Set<UUID> hitEntities, double chainRange) {
        return SpellArea.livingTargets(level, caster, from.position(), chainRange, chainRange)
                .stream()
                .filter(entity -> entity != from && !hitEntities.contains(entity.getUUID()))
                .min(Comparator.comparingDouble(entity -> entity.distanceToSqr(from)))
                .orElse(null);
    }

    private static void applyLightningDamage(ServerLevel level, Player caster, LivingEntity target, float damage) {
        long now = level.getGameTime();
        boolean shocked = target.getPersistentData().getLongOr(SHOCK_UNTIL_KEY, 0L) > now;
        float finalDamage = shocked ? damage * 1.10F : damage;
        SpellDamage.magic(level, caster, target, finalDamage);
        target.getPersistentData().putLong(SHOCK_UNTIL_KEY, now + 100L);
    }

    private static void renderCasting(ServerLevel level, Player player, Vec3 impact) {
        Vec3 origin = StaffSpellWindup.currentOrMagicCirclePose(player).center();
        SkillVisualEffects.play(level, SkillVisualEffects.LIGHTNING_CAST,
                origin,
                impact,
                1.0D,
                1.0F,
                0);
        level.playSound(null, player.getX(), player.getY(), player.getZ(),
                SoundEvents.TRIDENT_THUNDER, SoundSource.PLAYERS, 0.45F, 1.45F);
    }

    private static void renderWarning(ServerLevel level, Vec3 pos) {
        SkillVisualEffects.play(level, SkillVisualEffects.LIGHTNING_WARNING, pos, 1.0D);
    }

    private static void spawnLightning(ServerLevel level, Vec3 pos) {
        LightningBolt bolt = EntityTypes.LIGHTNING_BOLT.create(level, EntitySpawnReason.EVENT);
        if (bolt != null) {
            bolt.snapTo(pos.x, pos.y, pos.z);
            bolt.setVisualOnly(true);
            level.addFreshEntity(bolt);
        }
    }

    private static void drawArc(ServerLevel level, Vec3 from, Vec3 to) {
        SkillVisualEffects.playLine(level, SkillVisualEffects.LIGHTNING_ARC, from, to, 1.0D);
    }

    private static int flatDamage(int level) {
        return 14 + level * 11;
    }

    private static int chainCount(int level) {
        return 1 + level / 3;
    }

    private static String format(double value) {
        return String.format(Locale.ROOT, "%.1f", value);
    }
}
