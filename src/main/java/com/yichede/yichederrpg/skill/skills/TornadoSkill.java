package com.yichede.yichederrpg.skill.skills;

import com.yichede.yichederrpg.YiCheDeRPG;
import com.yichede.yichederrpg.platform.RpgDamageBridge;
import com.yichede.yichederrpg.api.Rarity;
import com.yichede.yichederrpg.api.skill.SkillCastResult;
import com.yichede.yichederrpg.skill.ActiveSkill;
import com.yichede.yichederrpg.skill.SkillCastContext;
import com.yichede.yichederrpg.skill.SpellArea;
import com.yichede.yichederrpg.skill.SpellControlHelper;
import com.yichede.yichederrpg.skill.SpellDamage;
import com.yichede.yichederrpg.skill.SpellEntityHelper;
import com.yichede.yichederrpg.skill.SpellTargeting;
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

public class TornadoSkill extends ActiveSkill {

    private final List<TornadoInstance> activeTornadoes = new ArrayList<>();

    public TornadoSkill() {
        super(
                Identifier.fromNamespaceAndPath(YiCheDeRPG.MOD_ID, "tornado_spell"),
                Component.translatable("skill.yichederrpg.tornado_spell"),
                Rarity.EPIC,
                10,
                160,
                30,
                28.0F
        );
    }

    @Override
    public int getManaCost(int level) {
        return 36 + level * 4;
    }

    @Override
    public int getCooldown(int level) {
        return Math.max(125, 210 - level * 7);
    }

    @Override
    public Component getDescription(int level) {
        return Component.translatable(
                "skill_desc.yichederrpg.tornado_spell",
                flatPulseDamage(level),
                format(radius(level)),
                format(duration(level) / 20.0D),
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
        Vec3 center = hit.target() != null && hit.target().isAlive()
                ? hit.target().position()
                : hit.location();
        float damage = ctx.magicDamage(flatPulseDamage(level), 0.08D);
        activeTornadoes.add(new TornadoInstance(
                serverLevel.dimension(),
                player.getUUID(),
                center,
                serverLevel.getServer().getTickCount(),
                duration(level),
                radius(level),
                lift(level),
                damage,
                level,
                SkillRuneHooks.variantLevel(player, getStringId())
        ));

        renderSpawn(serverLevel, center);
        SkillVisualEffects.play(serverLevel, SkillVisualEffects.TORNADO_FIELD, center, radius(level),
                (float) (5.2D + level * 0.10D), duration(level));
        serverLevel.playSound(null, center.x, center.y, center.z, SoundEvents.PHANTOM_FLAP, SoundSource.PLAYERS, 1.0F, 0.55F);
        return SkillCastResult.success();
    }

    @SubscribeEvent
    public void onServerTick(ServerTickEvent.Post event) {
        if (activeTornadoes.isEmpty()) {
            return;
        }

        MinecraftServer server = event.getServer();
        int now = server.getTickCount();
        Iterator<TornadoInstance> iterator = activeTornadoes.iterator();
        while (iterator.hasNext()) {
            TornadoInstance tornado = iterator.next();
            if (now - tornado.startTick > tornado.durationTicks) {
                iterator.remove();
                continue;
            }

            ServerLevel level = server.getLevel(tornado.levelKey);
            Player caster = server.getPlayerList().getPlayer(tornado.casterId);
            if (level == null || caster == null) {
                iterator.remove();
                continue;
            }

            tickTornado(level, caster, tornado, now);
        }
    }

    private static void tickTornado(ServerLevel level, Player caster, TornadoInstance tornado, int now) {
        int age = now - tornado.startTick;
        if (age % 20 == 0) {
            level.playSound(null, tornado.center.x, tornado.center.y, tornado.center.z,
                    SoundEvents.PHANTOM_FLAP, SoundSource.PLAYERS, 0.55F, 0.45F);
        }

        if (age % 10 == 0) {
            SpellEntityHelper.hurtEndCrystals(level, caster, tornado.center, tornado.radius + 0.75D, tornado.pulseDamage);
        }

        double radius = tornado.radius + Math.max(0, tornado.runeLevel) * 0.18D;
        for (LivingEntity target : SpellArea.livingTargets(level, caster, tornado.center, radius, 7.0D)) {
            if (age % 10 == 0) {
                SpellDamage.magic(level, caster, target, tornado.pulseDamage);
            }

            if (SpellControlHelper.isControlImmune(target)) {
                renderImmuneSwirl(level, target);
                continue;
            }

            Vec3 toCenter = new Vec3(tornado.center.x - target.getX(), 0.0D, tornado.center.z - target.getZ());
            Vec3 pull = toCenter.lengthSqr() > 0.01D
                    ? toCenter.normalize().scale(0.12D + tornado.skillLevel * 0.006D)
                    : Vec3.ZERO;
            Vec3 current = target.getDeltaMovement();
            double spinX = -pull.z * 0.65D;
            double spinZ = pull.x * 0.65D;
            target.setDeltaMovement(
                    current.x * 0.45D + pull.x + spinX,
                    Math.max(current.y, tornado.liftSpeed + Math.max(0, tornado.runeLevel) * 0.018D),
                    current.z * 0.45D + pull.z + spinZ
            );
            target.syncVelocity = true;
            if (tornado.runeLevel > 0) {
                RpgDamageBridge.addEffect(target, new MobEffectInstance(MobEffects.WEAKNESS,
                        22 + tornado.runeLevel * 4, 0, false, true, true), caster);
            }
        }
    }

    private static void renderSpawn(ServerLevel level, Vec3 center) {
        SkillVisualEffects.play(level, SkillVisualEffects.TORNADO_SPAWN, center, 1.0D);
    }

    private static void renderImmuneSwirl(ServerLevel level, LivingEntity target) {
        SkillVisualEffects.play(level, SkillVisualEffects.TORNADO_IMMUNE,
                target.position().add(0.0D, target.getBbHeight() * 0.65D, 0.0D),
                target.getBbWidth(),
                target.getBbHeight(),
                0);
    }

    private static int duration(int level) {
        return 60 + level * 4;
    }

    private static double radius(int level) {
        return 2.4D + level * 0.08D;
    }

    private static double lift(int level) {
        return Math.min(0.32D, 0.12D + level * 0.012D);
    }

    private static int flatPulseDamage(int level) {
        return 3 + level * 3;
    }

    private static String format(double value) {
        return String.format(Locale.ROOT, "%.1f", value);
    }

    private static final class TornadoInstance {
        private final ResourceKey<Level> levelKey;
        private final UUID casterId;
        private final Vec3 center;
        private final int startTick;
        private final int durationTicks;
        private final double radius;
        private final double liftSpeed;
        private final float pulseDamage;
        private final int skillLevel;
        private final int runeLevel;

        private TornadoInstance(ResourceKey<Level> levelKey, UUID casterId, Vec3 center,
                                int startTick, int durationTicks, double radius,
                                double liftSpeed, float pulseDamage, int skillLevel, int runeLevel) {
            this.levelKey = levelKey;
            this.casterId = casterId;
            this.center = center;
            this.startTick = startTick;
            this.durationTicks = durationTicks;
            this.radius = radius;
            this.liftSpeed = liftSpeed;
            this.pulseDamage = pulseDamage;
            this.skillLevel = skillLevel;
            this.runeLevel = runeLevel;
        }
    }
}
