package com.yichede.yichederrpg.skill.skills;

import com.yichede.yichederrpg.YiCheDeRPG;
import com.yichede.yichederrpg.api.Rarity;
import com.yichede.yichederrpg.api.skill.SkillCastResult;
import com.yichede.yichederrpg.skill.ActiveSkill;
import com.yichede.yichederrpg.skill.SkillVisualEffects;
import com.yichede.yichederrpg.skill.SpellArea;
import com.yichede.yichederrpg.skill.SpellTargeting;
import com.yichede.yichederrpg.skill.rune.SkillRuneHooks;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public class JumpSlashSkill extends ActiveSkill {
    private static final int MAX_LEVEL = 10;
    private static final int MIN_AIR_TICKS = 4;
    private static final int MAX_AIR_TICKS = 34;
    private static final int FALL_ACCEL_START_TICKS = 8;
    private static final double FALL_ACCELERATION = 0.22D;
    private static final double MAX_FALL_SPEED = -1.55D;
    private static final double IMPACT_REACH = 3.2D;
    private static final Map<UUID, LeapState> ACTIVE = new ConcurrentHashMap<>();

    public JumpSlashSkill() {
        super(
                Identifier.fromNamespaceAndPath(YiCheDeRPG.MOD_ID, "jump_slash"),
                Component.translatable("skill.yichederrpg.jump_slash"),
                Rarity.UNCOMMON,
                MAX_LEVEL,
                120,
                0,
                15.0F
        );
    }

    @Override
    public int getManaCost(int level) {
        return 0;
    }

    @Override
    public int getStaminaCost(int level) {
        return 20 + level * 2;
    }

    @Override
    public int getCooldown(int level) {
        return Math.max(85, 145 - level * 5);
    }

    @Override
    public Component getDescription(int level) {
        return Component.translatable(
                "skill_desc.yichederrpg.jump_slash",
                flatDamage(level),
                WarriorSkillHelper.format(attackScale(level)),
                WarriorSkillHelper.format(getCooldown(level) / 20.0D)
        );
    }

    @Override
    public boolean canCast(Player player, int level) {
        return !player.isPassenger() && WarriorSkillHelper.hasUsableMeleeWeapon(player);
    }

    @Override
    public SkillCastResult cast(Player player, int level) {
        if (!(player instanceof ServerPlayer serverPlayer) || !(player.level() instanceof ServerLevel serverLevel)) {
            return SkillCastResult.success();
        }

        SpellTargeting.SpellHit hit = SpellTargeting.findLookHit(player, castRange);
        LivingEntity target = hit.target();
        if (target == null || !target.isAlive()) {
            return SkillCastResult.fail(SkillCastResult.FailReason.NO_TARGET);
        }

        Vec3 from = player.position();
        Vec3 targetPos = target.position();
        Vec3 horizontal = new Vec3(targetPos.x - from.x, 0.0D, targetPos.z - from.z);
        if (horizontal.lengthSqr() < 0.01D) {
            horizontal = WarriorSkillHelper.horizontalLook(player);
        }
        Vec3 direction = horizontal.normalize();
        double stopDistance = 0.85D + target.getBbWidth() * 0.5D;
        Vec3 landNear = targetPos.subtract(direction.scale(stopDistance));
        double travel = Math.max(1.0D, WarriorSkillHelper.horizontalDistance(from, landNear));
        double speed = clamp(0.48D + travel * 0.16D, 0.72D, 1.48D);
        double lift = clamp(0.48D + travel * 0.055D, 0.64D, 1.08D);

        serverPlayer.setDeltaMovement(direction.scale(speed).add(0.0D, lift, 0.0D));
        serverPlayer.syncVelocity = true;
        serverPlayer.fallDistance = 0.0F;
        ACTIVE.put(serverPlayer.getUUID(), new LeapState(
                serverLevel.dimension(),
                target.getUUID(),
                Math.max(1, Math.min(MAX_LEVEL, level)),
                SkillRuneHooks.variantLevel(player, getStringId()),
                serverPlayer.tickCount
        ));

        SkillVisualEffects.playLine(serverLevel, SkillVisualEffects.JUMP_SLASH_LEAP,
                from.add(0.0D, 0.55D, 0.0D),
                targetPos.add(0.0D, target.getBbHeight() * 0.45D, 0.0D),
                Math.max(1.0D, travel));
        serverLevel.playSound(null, player.getX(), player.getY(), player.getZ(),
                SoundEvents.TRIDENT_RIPTIDE_1, SoundSource.PLAYERS, 0.65F, 1.45F);
        return SkillCastResult.success();
    }

    @SubscribeEvent
    public void onPlayerTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || !(player.level() instanceof ServerLevel serverLevel)) {
            return;
        }

        LeapState state = ACTIVE.get(player.getUUID());
        if (state == null) {
            return;
        }

        if (!player.isAlive() || player.isPassenger() || !serverLevel.dimension().equals(state.dimension())) {
            ACTIVE.remove(player.getUUID());
            return;
        }

        int age = player.tickCount - state.startTick();
        player.fallDistance = 0.0F;
        if (age >= FALL_ACCEL_START_TICKS && !player.onGround()) {
            Vec3 motion = player.getDeltaMovement();
            double nextY = Math.max(MAX_FALL_SPEED, motion.y - FALL_ACCELERATION);
            player.setDeltaMovement(motion.x, nextY, motion.z);
            player.syncVelocity = true;
            player.syncVelocity = true;
        }
        if (age < MIN_AIR_TICKS) {
            return;
        }
        if (!player.onGround() && age < MAX_AIR_TICKS) {
            return;
        }

        ACTIVE.remove(player.getUUID());
        Entity entity = serverLevel.getEntity(state.targetId());
        if (!(entity instanceof LivingEntity target) || !SpellTargeting.isValidTarget(target, player)) {
            renderImpact(serverLevel, player.position(), player);
            return;
        }

        Vec3 impact = player.position();
        if (target.distanceToSqr(impact) <= IMPACT_REACH * IMPACT_REACH) {
            float damage = WarriorSkillHelper.physicalDamage(player, flatDamage(state.level()), attackScale(state.level()));
            WarriorSkillHelper.damage(serverLevel, player, target, damage);
            if (state.runeLevel() > 0) {
                double radius = 1.55D + state.runeLevel() * 0.25D;
                for (LivingEntity nearby : SpellArea.livingTargets(serverLevel, player, target.position(), radius, 2.2D, 4 + state.runeLevel())) {
                    if (nearby != target) {
                        WarriorSkillHelper.damage(serverLevel, player, nearby, damage * (0.26F + state.runeLevel() * 0.04F));
                    }
                }
                SkillVisualEffects.play(serverLevel, SkillVisualEffects.GROUND_CLEAVE_IMPACT,
                        target.position(), radius, 0.85F, 0);
            }
            renderImpact(serverLevel, target.position().add(0.0D, target.getBbHeight() * 0.35D, 0.0D), player);
        } else {
            renderImpact(serverLevel, impact, player);
        }
    }

    @SubscribeEvent
    public void onPlayerLoggedOut(PlayerEvent.PlayerLoggedOutEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            ACTIVE.remove(player.getUUID());
        }
    }

    private static void renderImpact(ServerLevel level, Vec3 impact, Player player) {
        SkillVisualEffects.play(level, SkillVisualEffects.JUMP_SLASH_IMPACT, impact,
                WarriorSkillHelper.horizontalLook(player), 1.75D, 1.25F, 0);
        level.playSound(null, impact.x, impact.y, impact.z,
                SoundEvents.PLAYER_ATTACK_STRONG, SoundSource.PLAYERS, 0.9F, 0.82F);
        level.playSound(null, player.getX(), player.getY(), player.getZ(),
                SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.PLAYERS, 0.75F, 1.08F);
    }

    private static int flatDamage(int level) {
        return 12 + level * 6;
    }

    private static double attackScale(int level) {
        return 0.54D + level * 0.035D;
    }

    private static double clamp(double value, double min, double max) {
        return Math.max(min, Math.min(max, value));
    }

    private record LeapState(ResourceKey<Level> dimension, UUID targetId, int level, int runeLevel, int startTick) {
    }
}
