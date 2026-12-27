package com.yichede.yichederrpg.skill.skills;

import com.yichede.yichederrpg.YiCheDeRPG;
import com.yichede.yichederrpg.platform.RpgDamageBridge;
import com.yichede.yichederrpg.api.Rarity;
import com.yichede.yichederrpg.api.skill.SkillCastResult;
import com.yichede.yichederrpg.skill.ActiveSkill;
import com.yichede.yichederrpg.skill.FrozenMobHandler;
import com.yichede.yichederrpg.skill.SkillCastContext;
import com.yichede.yichederrpg.skill.SpellArea;
import com.yichede.yichederrpg.skill.SpellControlHelper;
import com.yichede.yichederrpg.skill.SpellDamage;
import com.yichede.yichederrpg.skill.SpellEntityHelper;
import com.yichede.yichederrpg.skill.SpellTargeting;
import com.yichede.yichederrpg.skill.StaffSpellWindup;
import com.yichede.yichederrpg.skill.SkillVisualEffects;
import com.yichede.yichederrpg.skill.rune.SkillRuneHooks;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

public class BlizzardSkill extends ActiveSkill {

    private static final int PULSE_INTERVAL_TICKS = 10;
    private static final double VISUAL_HEIGHT = 6.1D;

    private final List<BlizzardField> activeFields = new ArrayList<>();

    public BlizzardSkill() {
        super(
                Identifier.fromNamespaceAndPath(YiCheDeRPG.MOD_ID, "blizzard_spell"),
                Component.translatable("skill.yichederrpg.blizzard_spell"),
                Rarity.EPIC,
                10,
                210,
                42,
                30.0F
        );
    }

    @Override
    public int getManaCost(int level) {
        return 52 + level * 5;
    }

    @Override
    public int getCooldown(int level) {
        return Math.max(160, 260 - level * 7);
    }

    @Override
    public Component getDescription(int level) {
        return Component.translatable(
                "skill_desc.yichederrpg.blizzard_spell",
                format(duration(level) / 20.0D),
                flatPulseDamage(level),
                format(radius(level)),
                Math.round(freezeChance(level) * 100.0F),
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
        float damage = ctx.magicDamage(flatPulseDamage(level), 0.08D);
        activeFields.add(new BlizzardField(
                serverLevel.dimension(),
                player.getUUID(),
                center,
                serverLevel.getServer().getTickCount(),
                duration(level),
                radius(level),
                damage,
                freezeChance(level),
                freezeDuration(level),
                level,
                SkillRuneHooks.variantLevel(player, getStringId())
        ));

        renderCast(serverLevel, player, center);
        renderWarning(serverLevel, center, radius(level));
        SkillVisualEffects.play(serverLevel, SkillVisualEffects.BLIZZARD_FIELD, center, radius(level),
                (float) (VISUAL_HEIGHT + level * 0.04D), duration(level));
        serverLevel.playSound(null, center.x, center.y, center.z,
                SoundEvents.BREEZE_SHOOT, SoundSource.PLAYERS, 0.85F, 0.62F);
        serverLevel.playSound(null, center.x, center.y, center.z,
                SoundEvents.PLAYER_HURT_FREEZE, SoundSource.PLAYERS, 0.85F, 1.18F);
        serverLevel.playSound(null, center.x, center.y, center.z,
                SoundEvents.POWDER_SNOW.breakSound().orElseThrow().value(), SoundSource.PLAYERS, 1.0F, 0.72F);
        return SkillCastResult.success();
    }

    @SubscribeEvent
    public void onServerTick(ServerTickEvent.Post event) {
        if (activeFields.isEmpty()) {
            return;
        }

        MinecraftServer server = event.getServer();
        int now = server.getTickCount();
        Iterator<BlizzardField> iterator = activeFields.iterator();
        while (iterator.hasNext()) {
            BlizzardField field = iterator.next();
            if (now - field.startTick > field.durationTicks) {
                iterator.remove();
                continue;
            }

            ServerLevel level = server.getLevel(field.levelKey);
            Player caster = server.getPlayerList().getPlayer(field.casterId);
            if (level == null || caster == null) {
                iterator.remove();
                continue;
            }

            tickField(level, caster, field, now);
        }
    }

    private static void tickField(ServerLevel level, Player caster, BlizzardField field, int now) {
        int age = now - field.startTick;
        if (age % 16 == 0) {
            level.playSound(null, field.center.x, field.center.y, field.center.z,
                    SoundEvents.BREEZE_WHIRL, SoundSource.PLAYERS, 0.72F, 0.52F);
        }
        if (age % 32 == 0) {
            level.playSound(null, field.center.x, field.center.y, field.center.z,
                    SoundEvents.POWDER_SNOW.hitSound().orElseThrow().value(), SoundSource.PLAYERS, 0.82F, 0.62F);
        }
        if (age % PULSE_INTERVAL_TICKS != 0) {
            return;
        }

        pulseBlizzard(level, caster, field);
    }

    private static void pulseBlizzard(ServerLevel level, Player caster, BlizzardField field) {
        double radius = field.radius + Math.max(0, field.runeLevel) * 0.18D;
        SpellEntityHelper.hurtEndCrystals(level, caster, field.center.add(0.0D, 1.2D, 0.0D),
                radius + 0.8D, field.pulseDamage);
        for (LivingEntity target : SpellArea.livingTargets(level, caster, field.center, radius, 6.0D)) {
            double distance = SpellArea.horizontalDistance(target.position(), field.center);
            float falloff = (float) Math.max(0.70D, 1.0D - distance / radius * 0.25D);
            SpellDamage.magic(level, caster, target, field.pulseDamage * falloff);

            if (SpellControlHelper.isControlImmune(target)) {
                FrozenMobHandler.renderControlImmuneIce(level, target);
                continue;
            }

            RpgDamageBridge.addEffect(target, new MobEffectInstance(MobEffects.SLOWNESS,
                    34 + Math.max(0, field.runeLevel) * 3,
                    field.skillLevel >= 6 || field.runeLevel > 0 ? 2 : 1, false, false), caster);
            if (level.getRandom().nextFloat() <= field.freezeChance + Math.max(0, field.runeLevel) * 0.035F) {
                FrozenMobHandler.applyFreeze(target, field.freezeDurationTicks);
            } else {
                renderChillPulse(level, target);
            }
        }
    }

    private static void renderCast(ServerLevel level, Player player, Vec3 center) {
        Vec3 origin = StaffSpellWindup.currentOrMagicCirclePose(player).center();
        SkillVisualEffects.play(level, SkillVisualEffects.BLIZZARD_CAST,
                origin,
                center.add(0.0D, 0.5D, 0.0D),
                1.0D,
                1.0F,
                0);
    }

    private static void renderWarning(ServerLevel level, Vec3 center, double radius) {
        SkillVisualEffects.play(level, SkillVisualEffects.BLIZZARD_WARNING, center, radius);
    }

    private static void renderChillPulse(ServerLevel level, LivingEntity target) {
        SkillVisualEffects.play(level, SkillVisualEffects.BLIZZARD_CHILL,
                target.position().add(0.0D, target.getBbHeight() * 0.55D, 0.0D),
                target.getBbWidth(),
                target.getBbHeight(),
                0);
    }

    private static Vec3 castCenter(SpellTargeting.SpellHit hit) {
        Entity entity = hit.entity();
        if (entity != null && entity.isAlive()) {
            return entity.position();
        }
        return hit.location();
    }

    private static int duration(int level) {
        return 60 + level * 4;
    }

    private static double radius(int level) {
        return 3.1D + level * 0.10D;
    }

    private static int flatPulseDamage(int level) {
        return 3 + level * 3;
    }

    private static float freezeChance(int level) {
        return Math.min(0.32F, 0.10F + level * 0.018F);
    }

    private static int freezeDuration(int level) {
        return 30 + level * 4;
    }

    private static String format(double value) {
        return String.format(Locale.ROOT, "%.1f", value);
    }

    private static final class BlizzardField {
        private final ResourceKey<Level> levelKey;
        private final UUID casterId;
        private final Vec3 center;
        private final int startTick;
        private final int durationTicks;
        private final double radius;
        private final float pulseDamage;
        private final float freezeChance;
        private final int freezeDurationTicks;
        private final int skillLevel;
        private final int runeLevel;

        private BlizzardField(ResourceKey<Level> levelKey, UUID casterId, Vec3 center,
                              int startTick, int durationTicks, double radius,
                              float pulseDamage, float freezeChance, int freezeDurationTicks,
                              int skillLevel, int runeLevel) {
            this.levelKey = levelKey;
            this.casterId = casterId;
            this.center = center;
            this.startTick = startTick;
            this.durationTicks = durationTicks;
            this.radius = radius;
            this.pulseDamage = pulseDamage;
            this.freezeChance = freezeChance;
            this.freezeDurationTicks = freezeDurationTicks;
            this.skillLevel = skillLevel;
            this.runeLevel = runeLevel;
        }
    }
}
