package com.yichede.yichederrpg.entity;

import com.yichede.yichederrpg.platform.RpgDamageBridge;
import com.yichede.yichederrpg.registry.ModEntities;
import com.yichede.yichederrpg.nest.NestEventManager;
import com.yichede.yichederrpg.skill.SkillVisualEffects;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EntitySpawnReason;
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

public class NestEliteEntity extends Monster implements GeoEntity {
    public static final int BRUTE = 0;
    public static final int VOID_CASTER = 1;
    public static final int STORM_HUNTER = 2;
    public static final int FROST_GOLEM = 3;

    private static final DustParticleOptions WARNING = new DustParticleOptions(net.minecraft.util.ARGB.colorFromFloat(1.0F, 1.0F, 0.03F, 0.02F) & 0xFFFFFF, 1.45F);
    private static final DustParticleOptions WARNING_EDGE = new DustParticleOptions(net.minecraft.util.ARGB.colorFromFloat(1.0F, 1.0F, 0.20F, 0.03F) & 0xFFFFFF, 1.75F);
    private static final DustParticleOptions VOID_DUST = new DustParticleOptions(net.minecraft.util.ARGB.colorFromFloat(1.0F, 0.45F, 0.04F, 0.85F) & 0xFFFFFF, 1.35F);
    private static final DustParticleOptions STORM_DUST = new DustParticleOptions(net.minecraft.util.ARGB.colorFromFloat(1.0F, 0.25F, 0.72F, 1.0F) & 0xFFFFFF, 1.35F);
    private static final DustParticleOptions FROST_DUST = new DustParticleOptions(net.minecraft.util.ARGB.colorFromFloat(1.0F, 0.62F, 0.92F, 1.0F) & 0xFFFFFF, 1.4F);
    private static final RawAnimation IDLE = RawAnimation.begin().thenLoop("animation.yichederrpg.nest_elite.idle");
    private static final RawAnimation WALK = RawAnimation.begin().thenLoop("animation.yichederrpg.nest_elite.walk");
    private static final RawAnimation ATTACK = RawAnimation.begin().thenPlay("animation.yichederrpg.nest_elite.attack");
    private static final EntityDataAccessor<Integer> VARIANT =
            SynchedEntityData.defineId(NestEliteEntity.class, EntityDataSerializers.INT);
    private static final int VOID_MINION_CAP = 5;
    private static final int VOID_MINIONS_PER_CAST = 1;

    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    private int abilityCooldown = 70;
    private PendingAbility pendingAbility = PendingAbility.NONE;
    private Vec3 pendingOrigin = Vec3.ZERO;
    private Vec3 pendingDirection = Vec3.ZERO;
    private int pendingTicks = 0;
    private boolean spawnVisualPlayed;
    private boolean enragedVisualPlayed;

    public NestEliteEntity(EntityType<? extends Monster> type, Level level) {
        super(type, level);
        this.xpReward = 0;
        setPersistenceRequired();
    }

    public NestEliteEntity(EntityType<? extends Monster> type, Level level, int variant) {
        this(type, level);
        setVariant(variant);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 140.0D)
                .add(Attributes.ATTACK_DAMAGE, 6.5D)
                .add(Attributes.MOVEMENT_SPEED, 0.29D)
                .add(Attributes.FOLLOW_RANGE, 40.0D)
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.38D)
                .add(Attributes.ARMOR, 8.0D);
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new FloatGoal(this));
        this.goalSelector.addGoal(2, new MeleeAttackGoal(this, 1.05D, true));
        this.goalSelector.addGoal(7, new WaterAvoidingRandomStrollGoal(this, 0.82D));
        this.goalSelector.addGoal(8, new LookAtPlayerGoal(this, Player.class, 12.0F));
        this.goalSelector.addGoal(9, new RandomLookAroundGoal(this));
        this.targetSelector.addGoal(1, new HurtByTargetGoal(this));
        this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(VARIANT, BRUTE);
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide()) {
            return;
        }
        if (!(level() instanceof ServerLevel level) || !isAlive()) {
            return;
        }

        tickMonsterVisuals(level);

        LivingEntity target = getTarget();
        if (target == null || !target.isAlive()) {
            abilityCooldown = Math.max(25, abilityCooldown - 1);
            return;
        }

        if (pendingAbility != PendingAbility.NONE) {
            tickPendingAbility(level, target);
            return;
        }

        if (--abilityCooldown <= 0) {
            startVariantAbility(level, target);
        }
    }

    @Override
    public boolean doHurtTarget(ServerLevel level, net.minecraft.world.entity.Entity target) {
        boolean hurt = super.doHurtTarget(level, target);
        if (hurt) {
            triggerAnim("main", "attack");
            if (target instanceof LivingEntity living) {
                if (getVariant() == FROST_GOLEM) {
                    RpgDamageBridge.addEffect(living, new MobEffectInstance(MobEffects.SLOWNESS, 50, 0), this);
                } else if (getVariant() == BRUTE) {
                    RpgDamageBridge.knockback(living, 0.45D, getX() - living.getX(), getZ() - living.getZ());
                }
            }
        }
        return hurt;
    }

    @Override
    public void addAdditionalSaveData(ValueOutput output) {
        super.addAdditionalSaveData(output);
        output.putInt("Variant", getVariant());
        output.putInt("AbilityCooldown", abilityCooldown);
        output.putBoolean("SpawnVisualPlayed", spawnVisualPlayed);
        output.putBoolean("EnragedVisualPlayed", enragedVisualPlayed);
    }

    @Override
    public void readAdditionalSaveData(ValueInput input) {
        super.readAdditionalSaveData(input);
        setVariant(input.getIntOr("Variant", getVariant()));
        abilityCooldown = input.getIntOr("AbilityCooldown", abilityCooldown);
        spawnVisualPlayed = input.getBooleanOr("SpawnVisualPlayed", false);
        enragedVisualPlayed = input.getBooleanOr("EnragedVisualPlayed", false);
        setPersistenceRequired();
    }

    @Override
    public void die(DamageSource damageSource) {
        if (!level().isClientSide() && level() instanceof ServerLevel level) {
            SkillVisualEffects.play(level, SkillVisualEffects.MONSTER_DEATH, visualCenter(), 2.0D, 1.2F, 0);
        }
        super.die(damageSource);
    }

    public int getVariant() {
        return entityData.get(VARIANT);
    }

    public void setVariant(int variant) {
        entityData.set(VARIANT, Math.clamp(variant, BRUTE, FROST_GOLEM));
        applyVariantStats();
    }

    @Override
    protected Component getTypeName() {
        return variantNameComponent();
    }

    public Component variantNameComponent() {
        return Component.translatable(switch (getVariant()) {
            case VOID_CASTER -> "entity.yichederrpg.nest_elite_void_caster";
            case STORM_HUNTER -> "entity.yichederrpg.nest_elite_storm_hunter";
            case FROST_GOLEM -> "entity.yichederrpg.nest_elite_frost_golem";
            default -> "entity.yichederrpg.nest_elite_brute";
        });
    }

    public String variantName() {
        return switch (getVariant()) {
            case VOID_CASTER -> "虛空術士";
            case STORM_HUNTER -> "風暴獵首";
            case FROST_GOLEM -> "冰封巨像";
            default -> "裂隙蠻衛";
        };
    }

    private void applyVariantStats() {
        int variant = getVariant();
        setAttribute(Attributes.MOVEMENT_SPEED, switch (variant) {
            case VOID_CASTER -> 0.25D;
            case STORM_HUNTER -> 0.34D;
            case FROST_GOLEM -> 0.21D;
            default -> 0.29D;
        });
        setAttribute(Attributes.KNOCKBACK_RESISTANCE, switch (variant) {
            case FROST_GOLEM -> 0.70D;
            case BRUTE -> 0.52D;
            default -> 0.32D;
        });
        setAttribute(Attributes.ARMOR, switch (variant) {
            case FROST_GOLEM -> 14.0D;
            case BRUTE -> 11.0D;
            case VOID_CASTER -> 6.0D;
            default -> 7.0D;
        });
    }

    private void setAttribute(net.minecraft.core.Holder<net.minecraft.world.entity.ai.attributes.Attribute> attribute, double value) {
        var instance = getAttribute(attribute);
        if (instance != null) {
            instance.setBaseValue(value);
        }
    }

    private void tickMonsterVisuals(ServerLevel level) {
        if (!spawnVisualPlayed) {
            spawnVisualPlayed = true;
            SkillVisualEffects.play(level, SkillVisualEffects.MONSTER_SPAWN, visualCenter(), 2.0D, 1.25F, 0);
        }

        if (tickCount % 30 == 0) {
            SkillVisualEffects.play(level, auraEffect(), visualCenter(), Math.max(1.0D, getBbWidth()), 1.0F, 34);
        }

        if (!enragedVisualPlayed && getHealth() <= getMaxHealth() * 0.5F) {
            enragedVisualPlayed = true;
            SkillVisualEffects.play(level, SkillVisualEffects.MONSTER_ENRAGE, visualCenter(), 2.0D, 1.35F, 0);
            level.playSound(null, blockPosition(), SoundEvents.RAVAGER_ROAR, SoundSource.HOSTILE, 0.85F, 0.8F);
        }
    }

    private int auraEffect() {
        return switch (getVariant()) {
            case VOID_CASTER -> SkillVisualEffects.MONSTER_VOID_AURA;
            case STORM_HUNTER -> SkillVisualEffects.MONSTER_STORM_AURA;
            case FROST_GOLEM -> SkillVisualEffects.MONSTER_FROST_AURA;
            default -> SkillVisualEffects.MONSTER_BRUTE_AURA;
        };
    }

    private Vec3 visualCenter() {
        return position().add(0.0D, getBbHeight() * 0.42D, 0.0D);
    }

    private void startVariantAbility(ServerLevel level, LivingEntity target) {
        pendingOrigin = position();
        pendingDirection = horizontalDirection(position(), target.position());
        pendingTicks = warningTicks();
        pendingAbility = switch (getVariant()) {
            case VOID_CASTER -> PendingAbility.VOID_PRISON;
            case STORM_HUNTER -> PendingAbility.STORM_MARK;
            case FROST_GOLEM -> PendingAbility.FROST_RING;
            default -> PendingAbility.BRUTE_CLEAVE;
        };
        triggerAnim("main", "attack");
        level.playSound(null, blockPosition(), SoundEvents.WITHER_SHOOT, SoundSource.HOSTILE, 0.7F, 1.35F);
        abilityCooldown = nextCooldown();
        playAbilityWarning(level, target);
    }

    private void playAbilityWarning(ServerLevel level, LivingEntity target) {
        if (pendingAbility == PendingAbility.BRUTE_CLEAVE) {
            SkillVisualEffects.play(level, SkillVisualEffects.MONSTER_BRUTE_WARNING,
                    pendingOrigin, pendingDirection, 8.5D, 1.0F, pendingTicks);
        } else if (pendingAbility == PendingAbility.VOID_PRISON) {
            SkillVisualEffects.play(level, SkillVisualEffects.MONSTER_VOID_WARNING,
                    target.position(), 3.4D, 1.0F, pendingTicks);
        } else if (pendingAbility == PendingAbility.STORM_MARK) {
            SkillVisualEffects.play(level, SkillVisualEffects.MONSTER_STORM_WARNING,
                    target.position(), 2.6D, 1.0F, pendingTicks);
        } else if (pendingAbility == PendingAbility.FROST_RING) {
            SkillVisualEffects.play(level, SkillVisualEffects.MONSTER_FROST_WARNING,
                    position(), 5.2D, 1.0F, pendingTicks);
        }
    }

    private void tickPendingAbility(ServerLevel level, LivingEntity target) {
        pendingTicks--;
        if (pendingAbility == PendingAbility.BRUTE_CLEAVE) {
            renderConeWarning(level, pendingOrigin, pendingDirection, 8.5D, Math.cos(Math.toRadians(42.0D)));
        } else if (pendingAbility == PendingAbility.VOID_PRISON) {
            renderCircleWarning(level, target.position(), 3.4D, VOID_DUST);
            pendingOrigin = target.position();
        } else if (pendingAbility == PendingAbility.STORM_MARK) {
            renderCircleWarning(level, target.position(), 2.6D, STORM_DUST);
            pendingOrigin = target.position();
        } else if (pendingAbility == PendingAbility.FROST_RING) {
            renderRingWarning(level, position(), 5.2D, FROST_DUST);
            pendingOrigin = position();
        }

        if (pendingTicks > 0) {
            return;
        }

        resolvePendingAbility(level);
        pendingAbility = PendingAbility.NONE;
    }

    private void resolvePendingAbility(ServerLevel level) {
        if (pendingAbility == PendingAbility.BRUTE_CLEAVE) {
            SkillVisualEffects.play(level, SkillVisualEffects.MONSTER_BRUTE_IMPACT,
                    pendingOrigin, pendingDirection, 8.5D, 1.15F, 0);
            damageCone(level, pendingOrigin, pendingDirection, 8.5D, Math.cos(Math.toRadians(42.0D)), 1.18F, true);
            level.sendParticles(ParticleTypes.SONIC_BOOM, pendingOrigin.x, pendingOrigin.y + 0.9D, pendingOrigin.z,
                    1, 0.0D, 0.0D, 0.0D, 0.0D);
            level.playSound(null, blockPosition(), SoundEvents.ANVIL_LAND, SoundSource.HOSTILE, 0.85F, 0.65F);
        } else if (pendingAbility == PendingAbility.VOID_PRISON) {
            SkillVisualEffects.play(level, SkillVisualEffects.MONSTER_VOID_IMPACT, pendingOrigin, 3.4D, 1.05F, 0);
            damageCircle(level, pendingOrigin, 3.4D, 0.95F, false, MobEffects.SLOWNESS, 70, 1);
            summonVoidMinions(level);
            level.sendParticles(ParticleTypes.REVERSE_PORTAL, pendingOrigin.x, pendingOrigin.y + 0.8D, pendingOrigin.z,
                    80, 2.0D, 0.8D, 2.0D, 0.08D);
            level.playSound(null, pendingOrigin.x, pendingOrigin.y, pendingOrigin.z,
                    SoundEvents.ENDERMAN_TELEPORT, SoundSource.HOSTILE, 0.9F, 0.7F);
        } else if (pendingAbility == PendingAbility.STORM_MARK) {
            SkillVisualEffects.play(level, SkillVisualEffects.MONSTER_STORM_IMPACT, pendingOrigin, 2.6D, 1.05F, 0);
            damageCircle(level, pendingOrigin, 2.6D, 1.05F, false, MobEffects.WEAKNESS, 60, 0);
            LightningBoltVisual.spawn(level, pendingOrigin);
            level.playSound(null, pendingOrigin.x, pendingOrigin.y, pendingOrigin.z,
                    SoundEvents.TRIDENT_THUNDER.value(), SoundSource.HOSTILE, 0.85F, 1.2F);
            leapAwayFromTarget();
        } else if (pendingAbility == PendingAbility.FROST_RING) {
            SkillVisualEffects.play(level, SkillVisualEffects.MONSTER_FROST_IMPACT, pendingOrigin, 5.2D, 1.1F, 0);
            damageRing(level, pendingOrigin, 2.0D, 5.2D, 1.0F);
            level.sendParticles(ParticleTypes.SNOWFLAKE, pendingOrigin.x, pendingOrigin.y + 0.35D, pendingOrigin.z,
                    120, 4.0D, 0.25D, 4.0D, 0.05D);
            level.playSound(null, pendingOrigin.x, pendingOrigin.y, pendingOrigin.z,
                    SoundEvents.GLASS.breakSound().orElseThrow().value(), SoundSource.HOSTILE, 0.95F, 0.75F);
        }
    }

    private void damageCircle(ServerLevel level, Vec3 center, double radius, float multiplier, boolean knockUp,
                              net.minecraft.core.Holder<net.minecraft.world.effect.MobEffect> effect,
                              int effectTicks, int amplifier) {
        for (Player player : playersNear(level, center, radius, 4.0D)) {
            RpgDamageBridge.hurt(player, RpgDamageBridge.mobAttack(this), abilityDamage(multiplier));
            if (effect != null) {
                RpgDamageBridge.addEffect(player, new MobEffectInstance(effect, effectTicks, amplifier), this);
            }
            if (knockUp) {
                player.setDeltaMovement(player.getDeltaMovement().add(0.0D, 0.35D, 0.0D));
                player.syncVelocity = true;
            }
        }
    }

    private void damageRing(ServerLevel level, Vec3 center, double innerRadius, double outerRadius, float multiplier) {
        for (Player player : playersNear(level, center, outerRadius, 4.0D)) {
            double horizontal = horizontalDistance(player.position(), center);
            if (horizontal < innerRadius || horizontal > outerRadius + 0.6D) {
                continue;
            }
            RpgDamageBridge.hurt(player, RpgDamageBridge.mobAttack(this), abilityDamage(multiplier));
            RpgDamageBridge.addEffect(player, new MobEffectInstance(MobEffects.SLOWNESS, 70, 1), this);
        }
    }

    private void damageCone(ServerLevel level, Vec3 origin, Vec3 direction, double range, double angleCos, float multiplier, boolean knockUp) {
        for (Player player : playersNear(level, origin, range + 1.0D, 4.0D)) {
            Vec3 delta = new Vec3(player.getX() - origin.x, 0.0D, player.getZ() - origin.z);
            double distance = delta.length();
            if (distance <= 0.001D || distance > range) {
                continue;
            }
            if (delta.normalize().dot(direction) < angleCos) {
                continue;
            }
            RpgDamageBridge.hurt(player, RpgDamageBridge.mobAttack(this), abilityDamage(multiplier));
            if (knockUp) {
                Vec3 push = delta.normalize().scale(0.42D);
                player.setDeltaMovement(player.getDeltaMovement().add(push.x, 0.42D, push.z));
                player.syncVelocity = true;
            }
        }
    }

    private float abilityDamage(float multiplier) {
        var attack = getAttribute(Attributes.ATTACK_DAMAGE);
        double base = attack == null ? 8.0D : attack.getValue();
        return Math.max(1.0F, (float) (base * multiplier));
    }

    private List<Player> playersNear(ServerLevel level, Vec3 center, double horizontalRadius, double verticalRange) {
        AABB area = new AABB(center, center).inflate(horizontalRadius, verticalRange, horizontalRadius);
        return level.getEntitiesOfClass(Player.class, area, player ->
                player.isAlive() && !player.isCreative() && !player.isSpectator()
                        && Math.abs(player.getY() - center.y) <= verticalRange);
    }

    private void summonVoidMinions(ServerLevel level) {
        int existing = level.getEntitiesOfClass(Monster.class, getBoundingBox().inflate(18.0D),
                mob -> mob != this && mob.getTarget() == getTarget()).size();
        if (existing >= VOID_MINION_CAP) {
            return;
        }
        for (int i = 0; i < VOID_MINIONS_PER_CAST; i++) {
            net.minecraft.world.entity.monster.Endermite minion = EntityTypes.ENDERMITE.create(level, EntitySpawnReason.MOB_SUMMONED);
            if (minion == null) {
                continue;
            }
            Vec3 offset = randomHorizontalOffset(2.0D, 4.0D);
            minion.snapTo(getX() + offset.x, getY(), getZ() + offset.z, random.nextFloat() * 360.0F, 0.0F);
            minion.setPersistenceRequired();
            String instanceId = getPersistentData().getStringOr(NestEventManager.INSTANCE_TAG, "");
            if (!instanceId.isBlank()) {
                minion.getPersistentData().putString(NestEventManager.INSTANCE_TAG, instanceId);
                minion.getPersistentData().putBoolean(NestEventManager.EVENT_MOB_TAG, true);
                minion.getPersistentData().putBoolean(NestEventManager.ARENA_MOB_TAG, true);
                minion.getPersistentData().putBoolean("yichederrpg:silent_despawn", true);
            }
            minion.setTarget(getTarget());
            level.addFreshEntity(minion);
        }
    }

    private void leapAwayFromTarget() {
        LivingEntity target = getTarget();
        if (target == null) {
            return;
        }
        Vec3 away = position().subtract(target.position());
        if (away.lengthSqr() < 0.01D) {
            return;
        }
        away = away.normalize().scale(0.75D);
        setDeltaMovement(getDeltaMovement().add(away.x, 0.18D, away.z));
        syncVelocity = true;
    }

    private void renderCircleWarning(ServerLevel level, Vec3 center, double radius, DustParticleOptions fill) {
        double y = center.y + 0.08D;
        for (double r = radius; r >= Math.max(0.75D, radius * 0.35D); r -= 0.85D) {
            int steps = Math.max(20, Mth.ceil(r * 12.0D));
            for (int i = 0; i < steps; i++) {
                double angle = Math.PI * 2.0D * i / steps;
                double x = center.x + Math.cos(angle) * r;
                double z = center.z + Math.sin(angle) * r;
                level.sendParticles(r >= radius - 0.1D ? WARNING_EDGE : fill, x, y, z, 1, 0.0D, 0.0D, 0.0D, 0.0D);
            }
        }
    }

    private void renderRingWarning(ServerLevel level, Vec3 center, double radius, DustParticleOptions fill) {
        double y = center.y + 0.08D;
        for (double r = radius - 0.8D; r <= radius; r += 0.4D) {
            int steps = Math.max(28, Mth.ceil(r * 14.0D));
            for (int i = 0; i < steps; i++) {
                double angle = Math.PI * 2.0D * i / steps;
                double x = center.x + Math.cos(angle) * r;
                double z = center.z + Math.sin(angle) * r;
                level.sendParticles(r >= radius - 0.1D ? WARNING_EDGE : fill, x, y, z, 1, 0.0D, 0.0D, 0.0D, 0.0D);
            }
        }
    }

    private void renderConeWarning(ServerLevel level, Vec3 origin, Vec3 direction, double range, double angleCos) {
        double halfAngle = Math.acos(angleCos);
        double baseAngle = Math.atan2(direction.z, direction.x);
        double y = origin.y + 0.08D;
        for (double r = 1.0D; r <= range; r += 0.85D) {
            int steps = Math.max(6, Mth.ceil(r * 4.0D));
            for (int i = 0; i <= steps; i++) {
                double t = -halfAngle + halfAngle * 2.0D * i / steps;
                double x = origin.x + Math.cos(baseAngle + t) * r;
                double z = origin.z + Math.sin(baseAngle + t) * r;
                level.sendParticles(i == 0 || i == steps ? WARNING_EDGE : WARNING, x, y, z, 1, 0.0D, 0.0D, 0.0D, 0.0D);
            }
        }
    }

    private int warningTicks() {
        return switch (getVariant()) {
            case STORM_HUNTER -> 32;
            case FROST_GOLEM -> 45;
            case VOID_CASTER -> 42;
            default -> 36;
        };
    }

    private int nextCooldown() {
        return switch (getVariant()) {
            case STORM_HUNTER -> 92 + random.nextInt(34);
            case FROST_GOLEM -> 112 + random.nextInt(42);
            case VOID_CASTER -> 104 + random.nextInt(40);
            default -> 98 + random.nextInt(38);
        };
    }

    private static Vec3 horizontalDirection(Vec3 from, Vec3 to) {
        Vec3 direction = new Vec3(to.x - from.x, 0.0D, to.z - from.z);
        if (direction.lengthSqr() < 0.001D) {
            return new Vec3(0.0D, 0.0D, 1.0D);
        }
        return direction.normalize();
    }

    private Vec3 randomHorizontalOffset(double min, double max) {
        double angle = random.nextDouble() * Math.PI * 2.0D;
        double distance = min + random.nextDouble() * (max - min);
        return new Vec3(Math.cos(angle) * distance, 0.0D, Math.sin(angle) * distance);
    }

    private static double horizontalDistance(Vec3 a, Vec3 b) {
        double dx = a.x - b.x;
        double dz = a.z - b.z;
        return Math.sqrt(dx * dx + dz * dz);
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

    private enum PendingAbility {
        NONE,
        BRUTE_CLEAVE,
        VOID_PRISON,
        STORM_MARK,
        FROST_RING
    }

    private static final class LightningBoltVisual {
        private LightningBoltVisual() {
        }

        static void spawn(ServerLevel level, Vec3 pos) {
            net.minecraft.world.entity.LightningBolt bolt = EntityTypes.LIGHTNING_BOLT.create(level, EntitySpawnReason.EVENT);
            if (bolt != null) {
                bolt.setVisualOnly(true);
                bolt.snapTo(pos.x, pos.y, pos.z);
                level.addFreshEntity(bolt);
            }
        }
    }
}
