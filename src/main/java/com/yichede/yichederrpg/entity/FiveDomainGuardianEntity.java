package com.yichede.yichederrpg.entity;

import com.yichede.yichederrpg.effect.BossVisuals;

import com.yichede.yichederrpg.fivedomain.FiveDomainBossManager;
import com.yichede.yichederrpg.boss.*;
import com.yichede.yichederrpg.platform.RpgDamageBridge;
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
import org.joml.Vector3f;
import com.geckolib.animatable.GeoEntity;
import com.geckolib.animatable.instance.AnimatableInstanceCache;
import com.geckolib.animatable.manager.AnimatableManager;
import com.geckolib.animation.AnimationController;
import com.geckolib.animation.RawAnimation;
import com.geckolib.util.GeckoLibUtil;

import java.util.List;
import java.util.UUID;

public class FiveDomainGuardianEntity extends Monster implements GeoEntity {
    public static final String GUARDIAN_TAG = "yichederrpg:five_domain_guardian";

    private static final RawAnimation IDLE = RawAnimation.begin().thenLoop("animation.yichederrpg.five_domain_guardian.idle");
    private static final RawAnimation WALK = RawAnimation.begin().thenLoop("animation.yichederrpg.five_domain_guardian.walk");
    private static final RawAnimation ATTACK = RawAnimation.begin().thenPlay("animation.yichederrpg.five_domain_guardian.attack");
    private static final EntityDataAccessor<Integer> DOMAIN =
            SynchedEntityData.defineId(FiveDomainGuardianEntity.class, EntityDataSerializers.INT);
    private static final DustParticleOptions WARNING = new DustParticleOptions(net.minecraft.util.ARGB.colorFromFloat(1.0F, 1.0F, 0.08F, 0.02F) & 0xFFFFFF, 1.5F);
    private static final DustParticleOptions PLAINS_DUST = new DustParticleOptions(net.minecraft.util.ARGB.colorFromFloat(1.0F, 0.30F, 0.95F, 0.34F) & 0xFFFFFF, 1.25F);
    private static final DustParticleOptions SNOW_DUST = new DustParticleOptions(net.minecraft.util.ARGB.colorFromFloat(1.0F, 0.65F, 0.92F, 1.0F) & 0xFFFFFF, 1.35F);
    private static final DustParticleOptions DESERT_DUST = new DustParticleOptions(net.minecraft.util.ARGB.colorFromFloat(1.0F, 1.0F, 0.80F, 0.28F) & 0xFFFFFF, 1.25F);
    private static final DustParticleOptions NETHER_DUST = new DustParticleOptions(net.minecraft.util.ARGB.colorFromFloat(1.0F, 1.0F, 0.18F, 0.04F) & 0xFFFFFF, 1.4F);
    private static final DustParticleOptions END_DUST = new DustParticleOptions(net.minecraft.util.ARGB.colorFromFloat(1.0F, 0.72F, 0.24F, 1.0F) & 0xFFFFFF, 1.4F);

    private final ServerBossEvent bossEvent = new ServerBossEvent(
            UUID.randomUUID(),
            Component.literal("五域守衛"),
            BossEvent.BossBarColor.PURPLE,
            BossEvent.BossBarOverlay.PROGRESS
    );

    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    private int bossLevel = 1;
    private int abilityCooldown = 60;
    private boolean domainLocked;
    private int pendingTicks;
    private Vec3 pendingCenter = Vec3.ZERO;
    private DomainAbility pendingAbility = DomainAbility.NONE;

    public FiveDomainGuardianEntity(EntityType<? extends Monster> type, Level level) {
        super(type, level);
        this.xpReward = 0;
        this.getPersistentData().putBoolean(GUARDIAN_TAG, true);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 850.0D)
                .add(Attributes.ATTACK_DAMAGE, 18.0D)
                .add(Attributes.MOVEMENT_SPEED, 0.26D)
                .add(Attributes.FOLLOW_RANGE, 56.0D)
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.82D)
                .add(Attributes.ARMOR, 18.0D);
    }

    public void configureBossStats(int level) {
        bossLevel = BossBalance.level(level);
        BossEncounterRules.configure(this, BossBalance.Profile.FIVE_DOMAIN, bossLevel, 1, 1);
        setAttribute(Attributes.KNOCKBACK_RESISTANCE, 0.85D);
        setHealth(getMaxHealth());
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new FloatGoal(this));
        this.goalSelector.addGoal(2, new MeleeAttackGoal(this, 1.03D, true));
        this.goalSelector.addGoal(7, new WaterAvoidingRandomStrollGoal(this, 0.75D));
        this.goalSelector.addGoal(8, new LookAtPlayerGoal(this, Player.class, 18.0F));
        this.goalSelector.addGoal(9, new RandomLookAroundGoal(this));
        this.targetSelector.addGoal(1, new HurtByTargetGoal(this));
        this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DOMAIN, 0);
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide() || !(level() instanceof ServerLevel level) || !isAlive()) {
            return;
        }

        bossEvent.setProgress(Math.clamp(getHealth() / Math.max(1.0F, getMaxHealth()), 0.0F, 1.0F));
        if (BossControlRules.active(this)) {
            BossVisuals.cancel(this);
            pendingAbility = DomainAbility.NONE;
            abilityCooldown = Math.max(40, abilityCooldown);
            return;
        }
        if (!domainLocked && tickCount % 100 == 0) {
            setDomain((getDomain() + 1) % 5);
            level.playSound(null, blockPosition(), SoundEvents.BEACON_POWER_SELECT, SoundSource.HOSTILE, 0.9F, 0.7F + getDomain() * 0.08F);
        }

        if (tickCount % 25 == 0) {
            renderAura(level);
        }

        LivingEntity target = getTarget();
        if (pendingAbility != DomainAbility.NONE) {
            tickPendingAbility(level);
            return;
        }
        if (target == null || !target.isAlive()) {
            abilityCooldown = Math.max(20, abilityCooldown - 1);
            return;
        }
        if (--abilityCooldown <= 0) {
            startAbility(level, target);
        }
    }

    @Override
    public boolean doHurtTarget(ServerLevel level, net.minecraft.world.entity.Entity target) {
        boolean hurt = super.doHurtTarget(level, target);
        if (hurt && target instanceof LivingEntity living) {
            switch (getDomain()) {
                case 1 -> RpgDamageBridge.addEffect(living, new MobEffectInstance(MobEffects.SLOWNESS, 55, 0), this);
                case 3 -> RpgDamageBridge.extendFireTicks(living, 80);
                case 4 -> RpgDamageBridge.addEffect(living, new MobEffectInstance(MobEffects.WEAKNESS, 60, 0), this);
                default -> {
                    }
            }
            triggerAnim("main", "attack");
        }
        return hurt;
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>("main", 5, state -> {
            if (state.isMoving()) {
                return state.setAndContinue(WALK);
            }
            return state.setAndContinue(IDLE);
        }).triggerableAnim("attack", ATTACK));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return cache;
    }

    @Override
    public void die(DamageSource source) {
        super.die(source);
        if (!level().isClientSide()) {
            FiveDomainBossManager.onGuardianDefeated(this);
        }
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
        output.putInt("Domain", getDomain());
        output.putInt("BossLevel", bossLevel);
        output.putInt("AbilityCooldown", abilityCooldown);
        output.putBoolean("DomainLocked", domainLocked);
    }

    @Override
    public void readAdditionalSaveData(ValueInput input) {
        super.readAdditionalSaveData(input);
        setDomain(input.getIntOr("Domain", getDomain()));
        bossLevel = BossBalance.level(input.getIntOr("BossLevel", bossLevel));
        abilityCooldown = Math.max(20, input.getIntOr("AbilityCooldown", abilityCooldown));
        domainLocked = input.getBooleanOr("DomainLocked", domainLocked);
    }

    public int getDomain() {
        return entityData.get(DOMAIN);
    }

    public void setDomain(int domain) {
        entityData.set(DOMAIN, Math.clamp(domain, 0, 4));
    }

    public int getBossLevel() {
        return bossLevel;
    }

    private void setAttribute(net.minecraft.core.Holder<net.minecraft.world.entity.ai.attributes.Attribute> attribute, double value) {
        var instance = getAttribute(attribute);
        if (instance != null) {
            instance.setBaseValue(value);
        }
    }

    private void startAbility(ServerLevel level, LivingEntity target) {
        pendingCenter = target.position();
        pendingTicks = warningTicks();
        pendingAbility = switch (getDomain()) {
            case 0 -> DomainAbility.PLAINS_ROOTS;
            case 1 -> DomainAbility.SNOW_PRISON;
            case 2 -> DomainAbility.DESERT_CROSS;
            case 3 -> DomainAbility.NETHER_ERUPTION;
            default -> DomainAbility.END_RIFT;
        };
        BossVisuals.warning(this, "cast", "five" + (pendingAbility.ordinal() - 1), "box", pendingCenter, Vec3.ZERO, abilityRadius(), 0, pendingTicks);
        abilityCooldown = 86 + random.nextInt(45);
        level.playSound(null, blockPosition(), SoundEvents.WARDEN_SONIC_CHARGE, SoundSource.HOSTILE, 0.72F, 1.1F);
    }

    private void tickPendingAbility(ServerLevel level) {
        pendingTicks--;
        if (pendingTicks > 0) {
            return;
        }
        resolveAbility(level);
        pendingAbility = DomainAbility.NONE;
    }

    private void resolveAbility(ServerLevel level) {
        BossVisuals.cancel(this);
        double radius = abilityRadius();
        BossVisuals.impact(this, "five" + (pendingAbility.ordinal() - 1), pendingCenter, pendingCenter, radius);
        List<Player> players = playersNear(level, pendingCenter, radius, 4.5D);
        switch (pendingAbility) {
            case PLAINS_ROOTS -> {
                boolean landed = false;
                for (Player player : players) {
                    landed |= damage(player, 0.95F);
                    RpgDamageBridge.addEffect(player, new MobEffectInstance(MobEffects.SLOWNESS, 80, 1), this);
                }
                // One heal per cast, only after actual health damage; dodges/shields deny healing.
                RpgDamageBridge.heal(this, BossBalance.rootHealing(getMaxHealth(), landed));
                level.playSound(null, blockPosition(), SoundEvents.GRASS.breakSound().orElseThrow().value(), SoundSource.HOSTILE, 1.0F, 0.55F);
            }
            case SNOW_PRISON -> {
                for (Player player : players) {
                    damage(player, 1.05F);
                    RpgDamageBridge.addEffect(player, new MobEffectInstance(MobEffects.SLOWNESS, 100, 2), this);
                }
                level.playSound(null, blockPosition(), SoundEvents.GLASS.breakSound().orElseThrow().value(), SoundSource.HOSTILE, 1.0F, 0.7F);
            }
            case DESERT_CROSS -> {
                for (Player player : players) {
                    damage(player, 1.0F);
                    RpgDamageBridge.addEffect(player, new MobEffectInstance(MobEffects.BLINDNESS, 70, 0), this);
                    RpgDamageBridge.knockback(player, 0.45D, getX() - player.getX(), getZ() - player.getZ());
                }
                level.playSound(null, blockPosition(), SoundEvents.SAND.breakSound().orElseThrow().value(), SoundSource.HOSTILE, 1.0F, 0.65F);
            }
            case NETHER_ERUPTION -> {
                for (Player player : players) {
                    damage(player, 1.18F);
                    RpgDamageBridge.extendFireTicks(player, 120);
                }
                level.playSound(null, blockPosition(), SoundEvents.GENERIC_EXPLODE.value(), SoundSource.HOSTILE, 0.85F, 0.8F);
            }
            case END_RIFT -> {
                for (Player player : players) {
                    damage(player, 1.10F);
                    RpgDamageBridge.addEffect(player, new MobEffectInstance(MobEffects.LEVITATION, 35, 0), this);
                    RpgDamageBridge.addEffect(player, new MobEffectInstance(MobEffects.WEAKNESS, 90, 0), this);
                }
                level.playSound(null, blockPosition(), SoundEvents.ENDERMAN_TELEPORT, SoundSource.HOSTILE, 1.0F, 0.72F);
            }
            default -> {
            }
        }
    }

    private boolean damage(Player player, float multiplier) {
        float before = player.getHealth();
        var source = pendingAbility == DomainAbility.DESERT_CROSS
                ? RpgDamageBridge.mobAttack(this) : RpgDamageBridge.magic(level(), this);
        RpgDamageBridge.hurt(player, source, Math.max(1.0F, abilityDamage(multiplier)));
        return player.getHealth() < before;
    }

    private float abilityDamage(float multiplier) {
        var attack = getAttribute(Attributes.ATTACK_DAMAGE);
        double base = attack == null ? 18.0D : attack.getValue();
        return (float) (base * multiplier);
    }

    private List<Player> playersNear(ServerLevel level, Vec3 center, double horizontalRadius, double verticalRange) {
        AABB area = new AABB(center, center).inflate(horizontalRadius, verticalRange, horizontalRadius);
        return level.getEntitiesOfClass(Player.class, area, player ->
                player.isAlive() && !player.isCreative() && !player.isSpectator()
                        && Math.abs(player.getY() - center.y) <= verticalRange);
    }

    private void renderAura(ServerLevel level) {
        DustParticleOptions dust = dustForDomain();
        level.sendParticles(dust, getX(), getY() + 1.6D, getZ(),
                22, 1.3D, 1.1D, 1.3D, 0.02D);
    }



    private DustParticleOptions dustForDomain() {
        return switch (getDomain()) {
            case 0 -> PLAINS_DUST;
            case 1 -> SNOW_DUST;
            case 2 -> DESERT_DUST;
            case 3 -> NETHER_DUST;
            default -> END_DUST;
        };
    }

    private double abilityRadius() {
        return switch (pendingAbility) {
            case PLAINS_ROOTS -> 5.2D;
            case SNOW_PRISON -> 4.8D;
            case DESERT_CROSS -> 5.8D;
            case NETHER_ERUPTION -> 4.6D;
            case END_RIFT -> 5.4D;
            default -> 4.5D;
        };
    }

    private int warningTicks() {
        return switch (getDomain()) {
            case 3 -> 34;
            case 4 -> 42;
            default -> 38;
        };
    }

    private enum DomainAbility {
        NONE,
        PLAINS_ROOTS,
        SNOW_PRISON,
        DESERT_CROSS,
        NETHER_ERUPTION,
        END_RIFT
    }
}
