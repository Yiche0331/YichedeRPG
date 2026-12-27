package com.yichede.yichederrpg.skill.skills;

import com.yichede.yichederrpg.dungeon.DungeonAPI;
import com.yichede.yichederrpg.YiCheDeRPG;
import com.yichede.yichederrpg.api.Rarity;
import com.yichede.yichederrpg.api.RPGSystemAPI;
import com.yichede.yichederrpg.api.skill.SkillCastResult;
import com.yichede.yichederrpg.skill.ActiveSkill;
import com.yichede.yichederrpg.skill.SkillVisualEffects;
import com.yichede.yichederrpg.skill.SpellAnimationScheduler;
import com.yichede.yichederrpg.skill.SpellArea;
import com.yichede.yichederrpg.skill.SpellDamage;
import com.yichede.yichederrpg.skill.SpellTargeting;
import com.yichede.yichederrpg.skill.rune.SkillRuneHooks;
import java.util.Comparator;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.network.chat.Component;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.Relative;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import java.util.Set;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingKnockBackEvent;
import net.neoforged.neoforge.event.level.ExplosionKnockbackEvent;

/** A scheduled sixteen-hit melee art with bounded target tracking. */
public class StarburstStreamSkill extends ActiveSkill {
    private static final int HIT_COUNT = 16;
    private static final int HIT_INTERVAL_TICKS = 3;
    private static final double RETARGET_RADIUS = 6.0D;
    private static final double MAX_SEQUENCE_RANGE = 11.0D;
    private static final float CAST_DAMAGE_MULTIPLIER = 0.20F;
    private static final float EXECUTE_HEALTH_RATIO = 0.05F;
    private static final Map<UUID, UUID> ACTIVE_CASTS = new ConcurrentHashMap<>();

    public StarburstStreamSkill() {
        super(
                Identifier.fromNamespaceAndPath(YiCheDeRPG.MOD_ID, "starburst_stream"),
                Component.translatable("skill.yichederrpg.starburst_stream"),
                Rarity.LEGENDARY,
                10,
                800,
                0,
                8.0F
        );
    }

    @Override
    public int getManaCost(int level) {
        return 0;
    }

    @Override
    public int getStaminaCost(int level) {
        return 58 + Math.max(0, level - 1) * 2;
    }

    @Override
    public int getCooldown(int level) {
        return Math.max(620, 800 - Math.max(0, level - 1) * 20);
    }

    @Override
    public Component getDescription(int level) {
        return Component.translatable(
                "skill_desc.yichederrpg.starburst_stream",
                HIT_COUNT,
                WarriorSkillHelper.format(totalAttackScale(level)),
                WarriorSkillHelper.format(getCooldown(level) / 20.0D)
        );
    }

    @Override
    public boolean canCast(Player player, int level) {
        return WarriorSkillHelper.hasUsableMeleeWeapon(player) && !ACTIVE_CASTS.containsKey(player.getUUID());
    }

    public static boolean isCasting(Player player) {
        return player != null && ACTIVE_CASTS.containsKey(player.getUUID());
    }

    @SubscribeEvent(priority = EventPriority.HIGH)
    public void onIncomingDamage(LivingIncomingDamageEvent event) {
        if (!(event.getEntity() instanceof Player player)
                || !isCasting(player)
                || event.getSource().is(DamageTypes.FELL_OUT_OF_WORLD)) {
            return;
        }
        event.setAmount(event.getAmount() * CAST_DAMAGE_MULTIPLIER);
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public void onKnockback(LivingKnockBackEvent event) {
        if (event.getEntity() instanceof Player player && isCasting(player)) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public void onExplosionKnockback(ExplosionKnockbackEvent event) {
        if (event.getAffectedEntity() instanceof Player player && isCasting(player)) {
            event.setKnockbackVelocity(Vec3.ZERO);
        }
    }

    @Override
    public SkillCastResult cast(Player player, int level) {
        if (!(player instanceof ServerPlayer serverPlayer) || !(player.level() instanceof ServerLevel serverLevel)) {
            return SkillCastResult.success();
        }

        LivingEntity target = SpellTargeting.findLookHit(player, getCastRange()).target();
        if (target == null || !target.isAlive()) {
            return SkillCastResult.fail(SkillCastResult.FailReason.NO_TARGET);
        }

        UUID castId = UUID.randomUUID();
        int runeLevel = SkillRuneHooks.variantLevel(player, getStringId());
        UUID playerId = player.getUUID();
        ACTIVE_CASTS.put(playerId, castId);
        UUID initialTargetId = target.getUUID();
        TargetPreference targetPreference = TargetPreference.fromInitialTarget(target);
        for (int hit = 1; hit <= HIT_COUNT; hit++) {
            int hitIndex = hit;
            SpellAnimationScheduler.schedule(serverLevel.getServer(), (hit - 1) * HIT_INTERVAL_TICKS,
                    server -> performHit(serverPlayer, serverLevel, playerId, castId, initialTargetId,
                            targetPreference, level, runeLevel, hitIndex));
        }
        return SkillCastResult.success();
    }

    private void performHit(ServerPlayer originalPlayer, ServerLevel originalLevel, UUID playerId, UUID castId,
                            UUID initialTargetId, TargetPreference targetPreference,
                            int skillLevel, int runeLevel, int hitIndex) {
        ServerPlayer player = originalLevel.getServer().getPlayerList().getPlayer(playerId);
        if (player == null || !player.isAlive() || player.level() != originalLevel
                || !castId.equals(ACTIVE_CASTS.get(playerId))) {
            finish(playerId, castId);
            return;
        }
        if (!WarriorSkillHelper.hasUsableMeleeWeapon(player)) {
            finish(playerId, castId);
            return;
        }

        LivingEntity target = resolveTarget(originalLevel, player, initialTargetId, targetPreference, runeLevel);
        if (target == null || !isWithinSequenceRange(player, target)) {
            finish(playerId, castId);
            return;
        }

        teleportAroundTarget(originalLevel, player, target, hitIndex);
        player.swing((hitIndex & 1) == 0 ? InteractionHand.OFF_HAND : InteractionHand.MAIN_HAND, net.minecraft.world.item.component.SwingAnimation.DEFAULT, true);
        float damage = WarriorSkillHelper.physicalDamage(player, 0, attackScale(skillLevel, hitIndex));
        boolean hurt = SpellDamage.physicalBonus(originalLevel, player, target, damage, 1);
        if (hurt) {
            Vec3 center = target.position().add(0.0D, target.getBbHeight() * 0.52D, 0.0D);
            Vec3 direction = target.position().subtract(player.position());
            int effect = hitIndex == HIT_COUNT
                    ? SkillVisualEffects.STARBURST_STREAM_FINISHER
                    : SkillVisualEffects.STARBURST_STREAM_SLASH;
            SkillVisualEffects.play(originalLevel, effect, center, direction,
                    Math.max(1.0D, target.getBbWidth() + 0.65D), hitIndex, 0);
            playHitSound(originalLevel, target, hitIndex);
            if (hitIndex == HIT_COUNT) {
                executeLowHealthMonster(player, target, targetPreference);
                if (runeLevel > 0) {
                    damageRuneFinisher(originalLevel, player, target, targetPreference, damage, runeLevel);
                }
                Vec3 knockback = horizontal(direction).scale(0.65D).add(0.0D, 0.18D, 0.0D);
                target.setDeltaMovement(target.getDeltaMovement().add(knockback));
                target.syncVelocity = true;
            }
        }

        if (hitIndex >= HIT_COUNT || !target.isAlive()) {
            if (hitIndex >= HIT_COUNT) {
                finish(playerId, castId);
            }
        }
    }

    private static void executeLowHealthMonster(ServerPlayer player, LivingEntity target,
                                                TargetPreference targetPreference) {
        if (!target.isAlive()
                || targetPreference != TargetPreference.HOSTILE
                || target.getHealth() / Math.max(1.0F, target.getMaxHealth()) >= EXECUTE_HEALTH_RATIO) {
            return;
        }
        target.setHealth(0.0F);
        target.die(player.damageSources().playerAttack(player));
    }

    private static LivingEntity resolveTarget(ServerLevel level, ServerPlayer player, UUID initialTargetId,
                                              TargetPreference targetPreference, int runeLevel) {
        if (level.getEntity(initialTargetId) instanceof LivingEntity initial
                && initial.isAlive()
                && isWithinSequenceRange(player, initial)) {
            return initial;
        }
        double retargetRadius = RETARGET_RADIUS + Math.max(0, runeLevel) * 1.25D;
        return SpellArea.livingTargets(level, player, player.position(), retargetRadius, 4.0D, 64).stream()
                .filter(targetPreference::accepts)
                .min(Comparator.comparingDouble(player::distanceToSqr))
                .orElse(null);
    }

    private static void damageRuneFinisher(ServerLevel level, ServerPlayer player, LivingEntity primary,
                                           TargetPreference targetPreference, float primaryDamage, int runeLevel) {
        double radius = 2.4D + runeLevel * 0.35D;
        float echoDamage = Math.max(1.0F, primaryDamage * (0.32F + runeLevel * 0.04F));
        int hits = 0;
        for (LivingEntity nearby : SpellArea.livingTargets(level, player, primary.position(), radius, 2.8D, 64)) {
            if (nearby == primary || !targetPreference.accepts(nearby)
                    || !SpellDamage.physicalBonus(level, player, nearby, echoDamage, 1)) {
                continue;
            }
            Vec3 center = nearby.position().add(0.0D, nearby.getBbHeight() * 0.5D, 0.0D);
            SkillVisualEffects.play(level, SkillVisualEffects.STARBURST_STREAM_FINISHER, center,
                    nearby.position().subtract(player.position()), Math.max(0.9D, nearby.getBbWidth() + 0.45D),
                    HIT_COUNT, 0);
            if (++hits >= 3 + runeLevel) {
                break;
            }
        }
    }

    private static void teleportAroundTarget(ServerLevel level, ServerPlayer player, LivingEntity target,
                                             int hitIndex) {
        Vec3 from = player.position();
        double radius = Math.min(2.6D, Math.max(1.15D, target.getBbWidth() * 0.5D + 0.9D));
        double baseAngle = Math.toRadians((hitIndex - 1) * 137.507764D);
        double[] heightOffsets = {0.0D, 0.5D, -0.5D, 1.0D};
        for (int angleAttempt = 0; angleAttempt < 8; angleAttempt++) {
            double angleOffset = angleAttempt == 0 ? 0.0D
                    : Math.toRadians(((angleAttempt + 1) / 2) * 22.5D * (angleAttempt % 2 == 0 ? -1.0D : 1.0D));
            double angle = baseAngle + angleOffset;
            for (double heightOffset : heightOffsets) {
                Vec3 candidate = new Vec3(
                        target.getX() + Math.cos(angle) * radius,
                        target.getY() + heightOffset,
                        target.getZ() + Math.sin(angle) * radius
                );
                if (!DungeonAPI.allowsStep(player, candidate.x, candidate.y, candidate.z)) continue;
                Vec3 movement = candidate.subtract(from);
                if (!level.noCollision(player, player.getBoundingBox().move(movement))) {
                    continue;
                }
                BlockPos feet = BlockPos.containing(candidate.x, candidate.y, candidate.z);
                if (!level.getWorldBorder().isWithinBounds(feet)) {
                    continue;
                }

                float yaw = (float) (Math.toDegrees(Math.atan2(
                        target.getZ() - candidate.z,
                        target.getX() - candidate.x)) - 90.0D);
                player.teleportTo(level, candidate.x, candidate.y, candidate.z,
                        Set.<Relative>of(), yaw, player.getXRot(), false);
                player.setDeltaMovement(Vec3.ZERO);
                player.fallDistance = 0.0F;
                player.syncVelocity = true;
                SkillVisualEffects.play(level, SkillVisualEffects.STARBURST_STREAM_STEP,
                        from.add(0.0D, player.getBbHeight() * 0.5D, 0.0D),
                        candidate.add(0.0D, player.getBbHeight() * 0.5D, 0.0D),
                        0.75D, hitIndex, 0);
                return;
            }
        }
    }

    private static Vec3 horizontal(Vec3 direction) {
        Vec3 horizontal = new Vec3(direction.x, 0.0D, direction.z);
        return horizontal.lengthSqr() < 0.0001D ? Vec3.ZERO : horizontal.normalize();
    }

    private static boolean isWithinSequenceRange(ServerPlayer player, LivingEntity target) {
        double x = Math.max(target.getBoundingBox().minX, Math.min(player.getX(), target.getBoundingBox().maxX));
        double y = Math.max(target.getBoundingBox().minY, Math.min(player.getY(), target.getBoundingBox().maxY));
        double z = Math.max(target.getBoundingBox().minZ, Math.min(player.getZ(), target.getBoundingBox().maxZ));
        return player.distanceToSqr(x, y, z) <= MAX_SEQUENCE_RANGE * MAX_SEQUENCE_RANGE;
    }

    private enum TargetPreference {
        HOSTILE,
        PASSIVE,
        OTHER;

        private static TargetPreference fromInitialTarget(LivingEntity target) {
            MobCategory category = target.getType().getCategory();
            if (isHostile(target)) {
                return HOSTILE;
            }
            if (isPassiveCategory(category)) {
                return PASSIVE;
            }
            return OTHER;
        }

        private boolean accepts(LivingEntity target) {
            MobCategory category = target.getType().getCategory();
            return switch (this) {
                case HOSTILE -> isHostile(target);
                case PASSIVE -> isPassiveCategory(category) && !isHostile(target);
                case OTHER -> false;
            };
        }

        private static boolean isHostile(LivingEntity target) {
            return target.getType().getCategory() == MobCategory.MONSTER
                    || RPGSystemAPI.getMonsterAPI()
                            .map(api -> api.isRPGMonster(target) || api.isBoss(target))
                            .orElse(false);
        }

        private static boolean isPassiveCategory(MobCategory category) {
            return category == MobCategory.CREATURE
                    || category == MobCategory.AMBIENT
                    || category == MobCategory.AXOLOTLS
                    || category == MobCategory.UNDERGROUND_WATER_CREATURE
                    || category == MobCategory.WATER_CREATURE
                    || category == MobCategory.WATER_AMBIENT;
        }
    }

    private static void playHitSound(ServerLevel level, LivingEntity target, int hitIndex) {
        boolean finisher = hitIndex == HIT_COUNT;
        level.playSound(null, target.getX(), target.getY(), target.getZ(),
                finisher ? SoundEvents.PLAYER_ATTACK_STRONG : SoundEvents.PLAYER_ATTACK_SWEEP,
                SoundSource.PLAYERS,
                finisher ? 1.35F : 0.72F,
                finisher ? 0.72F : 1.12F + (hitIndex % 4) * 0.08F);
    }

    private static double attackScale(int level, int hitIndex) {
        double levelBonus = Math.max(0, level - 1) * 0.008D;
        if (hitIndex == HIT_COUNT) {
            return 1.72D + levelBonus * 3.0D;
        }
        if (hitIndex == HIT_COUNT - 1) {
            return 0.76D + levelBonus * 2.0D;
        }
        return 0.38D + levelBonus;
    }

    private static double totalAttackScale(int level) {
        return attackScale(level, HIT_COUNT) + attackScale(level, HIT_COUNT - 1)
                + attackScale(level, 1) * (HIT_COUNT - 2);
    }

    private static void finish(UUID playerId, UUID castId) {
        ACTIVE_CASTS.remove(playerId, castId);
    }
}
