package com.yichede.yichederrpg.skill.skills;

import com.yichede.yichederrpg.YiCheDeRPG;
import com.yichede.yichederrpg.platform.RpgDamageBridge;
import com.yichede.yichederrpg.api.Rarity;
import com.yichede.yichederrpg.api.skill.SkillCastResult;
import com.yichede.yichederrpg.skill.ActiveSkill;
import com.yichede.yichederrpg.skill.SkillCastContext;
import com.yichede.yichederrpg.skill.SpellArea;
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
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.LightningBolt;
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

public class FuriousThunderSkill extends ActiveSkill {

    private static final int PULSE_INTERVAL_TICKS = 10;

    private final List<ThunderField> activeFields = new ArrayList<>();

    public FuriousThunderSkill() {
        super(
                Identifier.fromNamespaceAndPath(YiCheDeRPG.MOD_ID, "furious_thunder"),
                Component.translatable("skill.yichederrpg.furious_thunder"),
                Rarity.EPIC,
                10,
                190,
                38,
                30.0F
        );
    }

    @Override
    public int getManaCost(int level) {
        return 38 + level * 4;
    }

    @Override
    public int getCooldown(int level) {
        return Math.max(115, 195 - level * 6);
    }

    @Override
    public Component getDescription(int level) {
        return Component.translatable(
                "skill_desc.yichederrpg.furious_thunder",
                format(duration(level) / 20.0D),
                flatPulseDamage(level),
                format(radius(level)),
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
        float damage = ctx.magicDamage(flatPulseDamage(level), 0.10D);
        activeFields.add(new ThunderField(
                serverLevel.dimension(),
                player.getUUID(),
                center,
                serverLevel.getServer().getTickCount(),
                duration(level),
                radius(level),
                damage,
                level,
                SkillRuneHooks.variantLevel(player, getStringId())
        ));

        renderCast(serverLevel, player, center);
        renderWarning(serverLevel, center, radius(level));
        SkillVisualEffects.play(serverLevel, SkillVisualEffects.THUNDER_FIELD, center, radius(level),
                (float) (2.4D + level * 0.04D), duration(level));
        serverLevel.playSound(null, center.x, center.y, center.z,
                SoundEvents.TRIDENT_THUNDER, SoundSource.PLAYERS, 0.7F, 1.35F);
        return SkillCastResult.success();
    }

    @SubscribeEvent
    public void onServerTick(ServerTickEvent.Post event) {
        if (activeFields.isEmpty()) {
            return;
        }

        MinecraftServer server = event.getServer();
        int now = server.getTickCount();
        Iterator<ThunderField> iterator = activeFields.iterator();
        while (iterator.hasNext()) {
            ThunderField field = iterator.next();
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

    private static void tickField(ServerLevel level, Player caster, ThunderField field, int now) {
        int age = now - field.startTick;
        if (age % PULSE_INTERVAL_TICKS != 0) {
            return;
        }

        strikePulse(level, caster, field);
    }

    private static void strikePulse(ServerLevel level, Player caster, ThunderField field) {
        SpellEntityHelper.hurtEndCrystals(level, caster, field.center, field.radius + 0.8D, field.pulseDamage);
        int bolts = 2 + field.skillLevel / 3 + Math.max(0, field.runeLevel);
        for (int i = 0; i < bolts; i++) {
            double angle = level.getRandom().nextDouble() * Math.PI * 2.0D;
            double distance = level.getRandom().nextDouble() * field.radius;
            Vec3 pos = field.center.add(Math.cos(angle) * distance, 0.0D, Math.sin(angle) * distance);
            spawnVisualLightning(level, pos);
        }

        double radius = field.radius + Math.max(0, field.runeLevel) * 0.16D;
        for (LivingEntity target : SpellArea.livingTargets(level, caster, field.center, radius, 4.0D)) {
            double distance = SpellArea.horizontalDistance(target.position(), field.center);
            float falloff = (float) Math.max(0.72D, 1.0D - distance / radius * 0.22D);
            SpellDamage.magic(level, caster, target, field.pulseDamage * falloff);
            SkillVisualEffects.play(level, SkillVisualEffects.THUNDER_HIT,
                    target.position().add(0.0D, target.getBbHeight() * 0.55D, 0.0D),
                    target.getBbWidth(),
                    target.getBbHeight(),
                    0);
            if (field.runeLevel > 0) {
                RpgDamageBridge.addEffect(target, new MobEffectInstance(MobEffects.SLOWNESS,
                        22 + field.runeLevel * 3, 0, false, true, true), caster);
            }
        }

        level.playSound(null, field.center.x, field.center.y, field.center.z,
                SoundEvents.LIGHTNING_BOLT_IMPACT, SoundSource.PLAYERS, 0.65F, 1.18F);
    }

    private static void renderCast(ServerLevel level, Player player, Vec3 center) {
        Vec3 origin = StaffSpellWindup.currentOrMagicCirclePose(player).center();
        SkillVisualEffects.play(level, SkillVisualEffects.THUNDER_CAST,
                origin,
                center.add(0.0D, 0.6D, 0.0D),
                1.0D,
                1.0F,
                0);
    }

    private static void renderWarning(ServerLevel level, Vec3 center, double radius) {
        SkillVisualEffects.play(level, SkillVisualEffects.THUNDER_WARNING, center, radius);
    }

    private static void spawnVisualLightning(ServerLevel level, Vec3 pos) {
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

    private static Vec3 castCenter(SpellTargeting.SpellHit hit) {
        Entity entity = hit.entity();
        if (entity != null && entity.isAlive()) {
            return entity.position().add(0.0D, entity.getBbHeight() * 0.35D, 0.0D);
        }
        return hit.location();
    }

    private static int duration(int level) {
        return 60 + level * 3;
    }

    private static double radius(int level) {
        return 3.3D + level * 0.14D;
    }

    private static int flatPulseDamage(int level) {
        return 5 + level * 5;
    }

    private static String format(double value) {
        return String.format(Locale.ROOT, "%.1f", value);
    }

    private static final class ThunderField {
        private final ResourceKey<Level> levelKey;
        private final UUID casterId;
        private final Vec3 center;
        private final int startTick;
        private final int durationTicks;
        private final double radius;
        private final float pulseDamage;
        private final int skillLevel;
        private final int runeLevel;

        private ThunderField(ResourceKey<Level> levelKey, UUID casterId, Vec3 center,
                             int startTick, int durationTicks, double radius,
                             float pulseDamage, int skillLevel, int runeLevel) {
            this.levelKey = levelKey;
            this.casterId = casterId;
            this.center = center;
            this.startTick = startTick;
            this.durationTicks = durationTicks;
            this.radius = radius;
            this.pulseDamage = pulseDamage;
            this.skillLevel = skillLevel;
            this.runeLevel = runeLevel;
        }
    }
}
