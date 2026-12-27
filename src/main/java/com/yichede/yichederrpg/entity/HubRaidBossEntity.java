package com.yichede.yichederrpg.entity;

import com.yichede.yichederrpg.effect.BossVisuals;

import com.geckolib.animatable.GeoEntity;
import com.geckolib.animatable.instance.AnimatableInstanceCache;
import com.geckolib.animatable.manager.AnimatableManager;
import com.geckolib.animation.AnimationController;
import com.geckolib.animation.RawAnimation;
import com.geckolib.util.GeckoLibUtil;
import com.yichede.yichederrpg.platform.RpgDamageBridge;
import com.yichede.yichederrpg.registry.ModParticles;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.Comparator;
import java.util.List;
import java.util.UUID;

public class HubRaidBossEntity extends Monster implements GeoEntity {
    private static final String DISPLAY_NAME = "\u9748\u6f6e\u7834\u754c\u8005";
    private static final RawAnimation IDLE = RawAnimation.begin().thenLoop("animation.yichederrpg.hub_raid_boss.idle");
    private static final RawAnimation WALK = RawAnimation.begin().thenLoop("animation.yichederrpg.hub_raid_boss.walk");
    private static final RawAnimation ATTACK = RawAnimation.begin().thenPlay("animation.yichederrpg.hub_raid_boss.attack");
    private static final RawAnimation CAST = RawAnimation.begin().thenPlay("animation.yichederrpg.hub_raid_boss.cast");
    private static final RawAnimation SLAM = RawAnimation.begin().thenPlay("animation.yichederrpg.hub_raid_boss.slam");
    private static final EntityDataAccessor<Boolean> ENRAGED =
            SynchedEntityData.defineId(HubRaidBossEntity.class, EntityDataSerializers.BOOLEAN);
    private static final DustParticleOptions WARNING_DUST = new DustParticleOptions(0xFF4B88, 1.55F);
    private static final DustParticleOptions WARNING_EDGE_DUST = new DustParticleOptions(0xF4E3FF, 1.9F);
    private static final DustParticleOptions RIFT_DUST = new DustParticleOptions(0x8E3BFF, 1.45F);
    private static final DustParticleOptions TIDE_DUST = new DustParticleOptions(0x36E9FF, 1.35F);
    private static final DustParticleOptions GOLD_DUST = new DustParticleOptions(0xFFD16B, 1.25F);

    private final ServerBossEvent bossEvent = new ServerBossEvent(
            UUID.randomUUID(),
            displayName(1),
            BossEvent.BossBarColor.PURPLE,
            BossEvent.BossBarOverlay.PROGRESS
    );
    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    private int bossLevel = 1;
    private int abilityCooldown = 95;
    private int pendingTicks;
    private PendingAbility pendingAbility = PendingAbility.NONE;
    private Vec3 pendingCenter = Vec3.ZERO;
    private Vec3 pendingDirection = new Vec3(0.0D, 0.0D, 1.0D);
    private boolean spawnVisualPlayed;

    public HubRaidBossEntity(EntityType<? extends Monster> type, Level level) {
        super(type, level);
        this.xpReward = 0;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 175.0D)
                .add(Attributes.ATTACK_DAMAGE, 9.0D)
                .add(Attributes.MOVEMENT_SPEED, 0.245D)
                .add(Attributes.FOLLOW_RANGE, 64.0D)
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.9D)
                .add(Attributes.ARMOR, 18.0D);
    }

    public static Component displayName(int level) {
        return Component.literal("Lv." + Math.max(1, level) + " " + DISPLAY_NAME)
                .withStyle(ChatFormatting.DARK_PURPLE, ChatFormatting.BOLD);
    }

    public void configureRaidBoss(int level) {
        bossLevel = com.yichede.yichederrpg.boss.BossBalance.level(level);
        com.yichede.yichederrpg.boss.BossEncounterRules.configure(this,
                com.yichede.yichederrpg.boss.BossBalance.Profile.RAID, bossLevel, 1, 1);
        abilityCooldown = Math.max(55, 105 - bossLevel / 4);
        bossEvent.setName(displayName(bossLevel));
        setCustomName(displayName(bossLevel));
        setCustomNameVisible(true);
    }

    public boolean isEnraged() {
        return entityData.get(ENRAGED);
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new FloatGoal(this));
        this.goalSelector.addGoal(2, new MeleeAttackGoal(this, 1.0D, true));
        this.goalSelector.addGoal(7, new WaterAvoidingRandomStrollGoal(this, 0.72D));
        this.goalSelector.addGoal(8, new LookAtPlayerGoal(this, Player.class, 24.0F));
        this.goalSelector.addGoal(9, new RandomLookAroundGoal(this));
        this.targetSelector.addGoal(1, new HurtByTargetGoal(this));
        this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(ENRAGED, false);
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide() || !(level() instanceof ServerLevel level) || !isAlive()) {
            return;
        }

        bossEvent.setProgress(Math.clamp(getHealth() / Math.max(1.0F, getMaxHealth()), 0.0F, 1.0F));
        if (com.yichede.yichederrpg.boss.BossControlRules.active(this)) {
            BossVisuals.cancel(this);
            pendingAbility = PendingAbility.NONE;
            abilityCooldown = Math.max(40, abilityCooldown);
            return;
        }
        tickBossVisuals(level);

        if (pendingAbility != PendingAbility.NONE) {
            tickPendingAbility(level);
            return;
        }

        LivingEntity target = selectAbilityTarget(level);
        if (target == null) {
            abilityCooldown = Math.max(30, abilityCooldown - 1);
            return;
        }
        if (--abilityCooldown <= 0) {
            startAbility(level, target);
        }
    }

    @Override
    public boolean doHurtTarget(ServerLevel level, Entity target) {
        boolean hurt = super.doHurtTarget(level, target);
        if (hurt) {
            triggerAnim("main", "attack");
            Vec3 center = target.position().add(0.0D, target.getBbHeight() * 0.45D, 0.0D);
            level.sendParticles(ModParticles.RPG_HEAVY_SLASH.get(), center.x, center.y, center.z,
                    18, 0.55D, 0.45D, 0.55D, 0.03D);
            if (target instanceof LivingEntity living) {
                RpgDamageBridge.addEffect(living, new MobEffectInstance(MobEffects.WEAKNESS, 50, 0), this);
            }
        }
        return hurt;
    }

    @Override
    public void die(DamageSource source) {
        if (!level().isClientSide() && level() instanceof ServerLevel level) {
            Vec3 center = visualCenter();
            level.sendParticles(ModParticles.RPG_SPATIAL_RIFT.get(), center.x, center.y, center.z,
                    90, 1.9D, 1.1D, 1.9D, 0.08D);
            level.sendParticles(ParticleTypes.END_ROD, center.x, center.y, center.z,
                    42, 1.2D, 0.9D, 1.2D, 0.04D);
            level.playSound(null, blockPosition(), SoundEvents.BEACON_DEACTIVATE, SoundSource.HOSTILE, 1.2F, 0.65F);
            bossEvent.removeAllPlayers();
        }
        super.die(source);
    }

    @Override
    public void startSeenByPlayer(ServerPlayer player) {
        super.startSeenByPlayer(player);
        bossEvent.addPlayer(player);
    }

    @Override
    public void stopSeenByPlayer(ServerPlayer player) {
        super.stopSeenByPlayer(player);
        bossEvent.removePlayer(player);
    }

    @Override
    public boolean removeWhenFarAway(double distanceToClosestPlayer) {
        return false;
    }

    @Override
    public void remove(RemovalReason reason) {
        super.remove(reason);
        if (!level().isClientSide()) {
            bossEvent.removeAllPlayers();
        }
    }

    @Override
    public void addAdditionalSaveData(ValueOutput output) {
        super.addAdditionalSaveData(output);
        output.putInt("BossLevel", bossLevel);
        output.putInt("AbilityCooldown", abilityCooldown);
        output.putBoolean("Enraged", isEnraged());
        output.putBoolean("SpawnVisualPlayed", spawnVisualPlayed);
    }

    @Override
    public void readAdditionalSaveData(ValueInput input) {
        super.readAdditionalSaveData(input);
        bossLevel = com.yichede.yichederrpg.boss.BossBalance.level(input.getIntOr("BossLevel", bossLevel));
        abilityCooldown = Math.max(30, input.getIntOr("AbilityCooldown", abilityCooldown));
        entityData.set(ENRAGED, input.getBooleanOr("Enraged", false));
        spawnVisualPlayed = input.getBooleanOr("SpawnVisualPlayed", false);
        bossEvent.setName(displayName(bossLevel));
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>("main", 5, state -> {
            if (state.isMoving()) {
                return state.setAndContinue(WALK);
            }
            return state.setAndContinue(IDLE);
        }).triggerableAnim("attack", ATTACK)
                .triggerableAnim("cast", CAST)
                .triggerableAnim("slam", SLAM));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return cache;
    }

    private void tickBossVisuals(ServerLevel level) {
        if (!spawnVisualPlayed) {
            spawnVisualPlayed = true;
            Vec3 center = visualCenter();
            level.sendParticles(ModParticles.RPG_SPATIAL_RIFT.get(), center.x, center.y, center.z,
                    80, 1.35D, 1.0D, 1.35D, 0.07D);
            level.sendParticles(ParticleTypes.REVERSE_PORTAL, center.x, center.y, center.z,
                    95, 1.6D, 1.2D, 1.6D, 0.08D);
            level.playSound(null, blockPosition(), SoundEvents.RESPAWN_ANCHOR_DEPLETE.value(), SoundSource.HOSTILE, 1.0F, 0.62F);
        }

        if (tickCount % 18 == 0) {
            renderAura(level);
        }

        if (!isEnraged() && getHealth() <= getMaxHealth() * 0.5F) {
            entityData.set(ENRAGED, true);
            abilityCooldown = Math.min(abilityCooldown, 28);
            Vec3 center = visualCenter();
            level.sendParticles(ModParticles.RPG_CURSE_MOTE.get(), center.x, center.y, center.z,
                    130, 2.0D, 1.4D, 2.0D, 0.11D);
            level.sendParticles(ModParticles.RPG_GOLDEN_SPARK.get(), center.x, center.y + 0.25D, center.z,
                    50, 1.4D, 1.0D, 1.4D, 0.04D);
            level.playSound(null, blockPosition(), SoundEvents.WARDEN_ROAR, SoundSource.HOSTILE, 1.05F, 0.78F);
        }
    }

    private void renderAura(ServerLevel level) {
        Vec3 center = visualCenter();
        int points = isEnraged() ? 18 : 12;
        double radius = isEnraged() ? 1.7D : 1.25D;
        double spin = tickCount * 0.18D;
        for (int i = 0; i < points; i++) {
            double angle = spin + i * Math.PI * 2.0D / points;
            double y = center.y + Math.sin(spin + i * 0.7D) * 0.75D;
            double x = center.x + Math.cos(angle) * radius;
            double z = center.z + Math.sin(angle) * radius;
            level.sendParticles(i % 3 == 0 ? GOLD_DUST : i % 2 == 0 ? TIDE_DUST : RIFT_DUST,
                    x, y, z, 1, 0.015D, 0.02D, 0.015D, 0.0D);
        }
        level.sendParticles(ModParticles.RPG_SPATIAL_RIFT.get(), center.x, center.y, center.z,
                isEnraged() ? 10 : 6, 0.85D, 0.65D, 0.85D, 0.025D);
    }

    private LivingEntity selectAbilityTarget(ServerLevel level) {
        LivingEntity target = getTarget();
        if (target instanceof Player player && validPlayerTarget(player) && distanceToSqr(player) <= 32.0D * 32.0D) {
            return player;
        }
        AABB area = getBoundingBox().inflate(30.0D, 8.0D, 30.0D);
        return level.getEntitiesOfClass(Player.class, area, this::validPlayerTarget).stream()
                .min(Comparator.comparingDouble(this::distanceToSqr))
                .orElse(null);
    }

    private boolean validPlayerTarget(Player player) {
        return player.isAlive() && !player.isCreative() && !player.isSpectator();
    }

    private void startAbility(ServerLevel level, LivingEntity target) {
        double distance = horizontalDistance(position(), target.position());
        if (distance > 10.0D && random.nextFloat() < 0.58F) {
            pendingAbility = PendingAbility.RIFT_LANCE;
            pendingTicks = isEnraged() ? 24 : 30;
            pendingCenter = visualCenter();
            pendingDirection = horizontalDirection(position(), target.position());
            triggerAnim("main", "cast");
            level.playSound(null, blockPosition(), SoundEvents.WARDEN_SONIC_CHARGE, SoundSource.HOSTILE, 0.92F, 0.9F);
        } else if (random.nextFloat() < (isEnraged() ? 0.66F : 0.48F)) {
            pendingAbility = PendingAbility.TIDE_SLAM;
            pendingTicks = isEnraged() ? 30 : 38;
            pendingCenter = position();
            pendingDirection = horizontalDirection(position(), target.position());
            triggerAnim("main", "slam");
            level.playSound(null, blockPosition(), SoundEvents.TRIAL_SPAWNER_AMBIENT_OMINOUS, SoundSource.HOSTILE, 0.95F, 0.65F);
        } else {
            pendingAbility = PendingAbility.GRAVITY_WELL;
            pendingTicks = isEnraged() ? 34 : 44;
            pendingCenter = target.position();
            pendingDirection = horizontalDirection(position(), target.position());
            triggerAnim("main", "cast");
            level.playSound(null, blockPosition(), SoundEvents.BEACON_POWER_SELECT, SoundSource.HOSTILE, 0.85F, 0.58F);
        }
        sendCastWarning();
        abilityCooldown = (isEnraged() ? 68 : 92) + random.nextInt(isEnraged() ? 28 : 42);
    }

    private void tickPendingAbility(ServerLevel level) {
        if (pendingAbility == PendingAbility.TIDE_SLAM) {
            pendingCenter = position();
        }
        if (pendingTicks % 4 == 0 || pendingTicks <= 1) sendCastWarning();
        if (pendingAbility == PendingAbility.GRAVITY_WELL) pullPlayersToward(level, pendingCenter, 4.8D, 0.035D);

        pendingTicks--;
        if (pendingTicks > 0) {
            return;
        }

        resolvePendingAbility(level);
        pendingAbility = PendingAbility.NONE;
    }

    private void sendCastWarning() {
        boolean lance = pendingAbility == PendingAbility.RIFT_LANCE;
        boolean slam = pendingAbility == PendingAbility.TIDE_SLAM;
        Vec3 ground = lance ? new Vec3(pendingCenter.x, getY(), pendingCenter.z) : pendingCenter;
        BossVisuals.warning(this, "cast", lance ? "raid_lance" : slam ? "raid_slam" : "raid_gravity",
                lance ? "line" : "box", ground, pendingDirection, lance ? 1.35 : slam ? 6.2 : 4.8,
                lance ? 18 : 0, pendingTicks);
    }

    private void resolvePendingAbility(ServerLevel level) {
        BossVisuals.cancel(this);
        if (pendingAbility == PendingAbility.RIFT_LANCE) {
            Vec3 start = pendingCenter;
            Vec3 end = pendingCenter.add(pendingDirection.scale(18.0D));
            BossVisuals.impact(this, "raid_lance", start, end, 1.35);
            damageLine(level, start, pendingDirection, 18.0D, 1.35D, 0.54F);
            level.playSound(null, blockPosition(), SoundEvents.WARDEN_SONIC_BOOM, SoundSource.HOSTILE, 0.82F, 1.05F);
        } else if (pendingAbility == PendingAbility.TIDE_SLAM) {
            BossVisuals.impact(this, "raid_slam", pendingCenter, pendingCenter, 6.2);
            damageCircle(level, pendingCenter, 6.2D, 0.62F, true, MobEffects.SLOWNESS, 70, 1);
            level.playSound(null, blockPosition(), SoundEvents.GENERIC_EXPLODE.value(), SoundSource.HOSTILE, 0.9F, 0.72F);
        } else if (pendingAbility == PendingAbility.GRAVITY_WELL) {
            BossVisuals.impact(this, "raid_gravity", pendingCenter, pendingCenter, 4.8);
            damageCircle(level, pendingCenter, 4.8D, 0.46F, false, MobEffects.LEVITATION, 34, 0);
            level.playSound(null, pendingCenter.x, pendingCenter.y, pendingCenter.z,
                    SoundEvents.ENDERMAN_TELEPORT, SoundSource.HOSTILE, 0.9F, 0.62F);
        }
    }

    private void damageCircle(ServerLevel level, Vec3 center, double radius, float multiplier, boolean knockUp,
                              net.minecraft.core.Holder<net.minecraft.world.effect.MobEffect> effect,
                              int effectTicks, int amplifier) {
        for (Player player : playersNear(level, center, radius, 5.0D)) {
            RpgDamageBridge.hurt(player, knockUp ? RpgDamageBridge.mobAttack(this)
                    : RpgDamageBridge.magic(level, this), abilityDamage(multiplier));
            if (effect != null) {
                RpgDamageBridge.addEffect(player, new MobEffectInstance(effect, effectTicks, amplifier), this);
            }
            if (knockUp) {
                Vec3 push = player.position().subtract(center);
                if (push.lengthSqr() < 0.01D) {
                    push = pendingDirection;
                }
                push = new Vec3(push.x, 0.0D, push.z).normalize().scale(0.48D);
                player.setDeltaMovement(player.getDeltaMovement().add(push.x, 0.42D, push.z));
                player.syncVelocity = true;
            }
        }
    }

    private void damageLine(ServerLevel level, Vec3 origin, Vec3 direction, double range, double width, float multiplier) {
        AABB area = new AABB(origin, origin.add(direction.scale(range))).inflate(width + 1.0D, 4.0D, width + 1.0D);
        for (Player player : level.getEntitiesOfClass(Player.class, area, this::validPlayerTarget)) {
            Vec3 delta = player.position().add(0.0D, player.getBbHeight() * 0.5D, 0.0D).subtract(origin);
            double forward = delta.x * direction.x + delta.z * direction.z;
            if (forward < 0.0D || forward > range) {
                continue;
            }
            Vec3 closest = origin.add(direction.scale(forward));
            if (horizontalDistance(player.position(), closest) > width) {
                continue;
            }
            RpgDamageBridge.hurt(player, RpgDamageBridge.magic(level, this), abilityDamage(multiplier));
            RpgDamageBridge.addEffect(player, new MobEffectInstance(MobEffects.WEAKNESS, 85, 1), this);
            RpgDamageBridge.knockback(player, 0.55D, getX() - player.getX(), getZ() - player.getZ());
        }
    }

    private void pullPlayersToward(ServerLevel level, Vec3 center, double radius, double strength) {
        for (Player player : playersNear(level, center, radius, 5.0D)) {
            Vec3 pull = center.subtract(player.position());
            if (pull.lengthSqr() < 0.01D) {
                continue;
            }
            pull = new Vec3(pull.x, 0.0D, pull.z).normalize().scale(strength * (isEnraged() ? 1.4D : 1.0D));
            player.setDeltaMovement(player.getDeltaMovement().add(pull.x, 0.015D, pull.z));
            player.syncVelocity = true;
        }
    }

    private List<Player> playersNear(ServerLevel level, Vec3 center, double horizontalRadius, double verticalRange) {
        AABB area = new AABB(center, center).inflate(horizontalRadius, verticalRange, horizontalRadius);
        return level.getEntitiesOfClass(Player.class, area, player ->
                validPlayerTarget(player) && Math.abs(player.getY() - center.y) <= verticalRange);
    }

    private float abilityDamage(float multiplier) {
        var attack = getAttribute(Attributes.ATTACK_DAMAGE);
        double base = attack == null ? 12.0D : attack.getValue();
        return Math.max(1.0F, (float) (base * multiplier));
    }







    private Vec3 visualCenter() {
        return position().add(0.0D, getBbHeight() * 0.50D, 0.0D);
    }

    private static Vec3 horizontalDirection(Vec3 from, Vec3 to) {
        Vec3 direction = new Vec3(to.x - from.x, 0.0D, to.z - from.z);
        if (direction.lengthSqr() < 0.001D) {
            return new Vec3(0.0D, 0.0D, 1.0D);
        }
        return direction.normalize();
    }

    private static double horizontalDistance(Vec3 a, Vec3 b) {
        double dx = a.x - b.x;
        double dz = a.z - b.z;
        return Math.sqrt(dx * dx + dz * dz);
    }

    private enum PendingAbility {
        NONE,
        RIFT_LANCE,
        TIDE_SLAM,
        GRAVITY_WELL
    }
}
