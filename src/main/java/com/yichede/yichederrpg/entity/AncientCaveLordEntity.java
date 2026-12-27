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
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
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

public class AncientCaveLordEntity extends Monster implements GeoEntity {
    private static final String DISPLAY_NAME = "\u7384\u589f\u5e9c\u4e3b\u6b98\u9b42";
    private static final RawAnimation IDLE = RawAnimation.begin().thenLoop("animation.yichederrpg.ancient_cave_lord.idle");
    private static final RawAnimation WALK = RawAnimation.begin().thenLoop("animation.yichederrpg.ancient_cave_lord.walk");
    private static final RawAnimation ATTACK = RawAnimation.begin().thenPlay("animation.yichederrpg.ancient_cave_lord.attack");
    private static final RawAnimation CAST = RawAnimation.begin().thenPlay("animation.yichederrpg.ancient_cave_lord.cast");
    private static final RawAnimation SLAM = RawAnimation.begin().thenPlay("animation.yichederrpg.ancient_cave_lord.slam");
    private static final DustParticleOptions GOLD_WARNING = new DustParticleOptions(0xFFD66B, 1.45F);
    private static final DustParticleOptions CYAN_WARNING = new DustParticleOptions(0x63F3FF, 1.30F);
    private static final double VOID_STEP_DODGE_RADIUS = 2.8D;

    private final ServerBossEvent bossEvent = new ServerBossEvent(
            UUID.randomUUID(), displayName(1), BossEvent.BossBarColor.YELLOW, BossEvent.BossBarOverlay.PROGRESS);
    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    private int bossLevel = 1;
    private int participantCount = 1;
    private int abilityCooldown = 72;
    private int pendingTicks;
    private Ability pendingAbility = Ability.NONE;
    private Vec3 pendingCenter = Vec3.ZERO;
    private UUID pendingTarget;
    private double soloHealthBase;
    private double soloDamageBase;
    private boolean spawnVisualPlayed;

    public AncientCaveLordEntity(EntityType<? extends Monster> type, Level level) {
        super(type, level);
        this.xpReward = 0;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 220.0D)
                .add(Attributes.ATTACK_DAMAGE, 11.0D)
                .add(Attributes.MOVEMENT_SPEED, 0.255D)
                .add(Attributes.FOLLOW_RANGE, 72.0D)
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.92D)
                .add(Attributes.ARMOR, 21.0D);
    }

    public static Component displayName(int level) {
        return Component.literal("Lv." + Math.max(1, level) + " " + DISPLAY_NAME)
                .withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD);
    }

    public void configureCaveLord(int level, int participants) {
        bossLevel = com.yichede.yichederrpg.boss.BossBalance.level(level);
        // Nearby players are not combatants until they actually participate.
        participantCount = com.yichede.yichederrpg.boss.BossEncounterRules.participants(this);
        com.yichede.yichederrpg.boss.BossEncounterRules.configure(this,
                com.yichede.yichederrpg.boss.BossBalance.Profile.CAVE, bossLevel, 1, 1);
        soloHealthBase = com.yichede.yichederrpg.boss.BossBalance.health(com.yichede.yichederrpg.boss.BossBalance.Profile.CAVE, bossLevel);
        soloDamageBase = com.yichede.yichederrpg.boss.BossBalance.attack(com.yichede.yichederrpg.boss.BossBalance.Profile.CAVE, bossLevel);
        abilityCooldown = Math.max(42, 82 - bossLevel / 8);
        bossEvent.setName(displayName(bossLevel));
        setCustomName(displayName(bossLevel));
        setCustomNameVisible(true);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(2, new MeleeAttackGoal(this, 1.03D, true));
        goalSelector.addGoal(7, new WaterAvoidingRandomStrollGoal(this, 0.74D));
        goalSelector.addGoal(8, new LookAtPlayerGoal(this, Player.class, 28.0F));
        goalSelector.addGoal(9, new RandomLookAroundGoal(this));
        targetSelector.addGoal(1, new HurtByTargetGoal(this));
        targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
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
            pendingAbility = Ability.NONE;
            abilityCooldown = Math.max(40, abilityCooldown);
            return;
        }
        tickVisuals(level);
        participantCount = com.yichede.yichederrpg.boss.BossEncounterRules.participants(this);

        if (pendingAbility != Ability.NONE) {
            tickPendingAbility(level);
            return;
        }

        LivingEntity target = selectTarget(level);
        if (target != null && --abilityCooldown <= 0) {
            startAbility(level, target);
        }
    }

    @Override
    public boolean doHurtTarget(ServerLevel level, Entity target) {
        boolean hurt = super.doHurtTarget(level, target);
        if (hurt) {
            triggerAnim("main", "attack");
            Vec3 center = target.position().add(0.0D, target.getBbHeight() * 0.45D, 0.0D);
            level.sendParticles(ModParticles.RPG_SWORD_GLINT.get(), center.x, center.y, center.z,
                    14, 0.55D, 0.45D, 0.55D, 0.035D);
        }
        return hurt;
    }

    private void startAbility(ServerLevel level, LivingEntity target) {
        int choice = Math.floorMod(tickCount / 20 + bossLevel + participantCount, 3);
        pendingAbility = choice == 0 ? Ability.RUNE_BURST : choice == 1 ? Ability.SWORD_DOMAIN : Ability.VOID_STEP;
        pendingTicks = pendingAbility == Ability.SWORD_DOMAIN ? 32 : pendingAbility == Ability.RUNE_BURST ? 28 : 30;
        pendingCenter = target.position();
        pendingTarget = target.getUUID();
        BossVisuals.warning(this, "cast", pendingAbility == Ability.RUNE_BURST ? "cave_rune" : pendingAbility == Ability.SWORD_DOMAIN ? "cave_sword" : "cave_step",
                pendingAbility == Ability.VOID_STEP ? "circle" : "box", pendingCenter, Vec3.ZERO,
                pendingAbility == Ability.RUNE_BURST ? 4.8 : pendingAbility == Ability.SWORD_DOMAIN ? 6.2 : VOID_STEP_DODGE_RADIUS, 0, pendingTicks);
        getNavigation().stop();
        triggerAnim("main", pendingAbility == Ability.RUNE_BURST ? "slam" : "cast");
        level.playSound(null, blockPosition(), SoundEvents.ENCHANTMENT_TABLE_USE, SoundSource.HOSTILE, 1.1F, 0.68F);
    }

    private void tickPendingAbility(ServerLevel level) {
        pendingTicks--;
        if (pendingTicks > 0) {
            return;
        }

        BossVisuals.cancel(this);
        switch (pendingAbility) {
            case RUNE_BURST -> executeRuneBurst(level);
            case SWORD_DOMAIN -> executeSwordDomain(level);
            case VOID_STEP -> executeVoidStep(level);
            default -> {
            }
        }
        pendingAbility = Ability.NONE;
        pendingTarget = null;
        abilityCooldown = Math.max(38, 78 - bossLevel / 9 - participantCount * 2);
    }

    private void executeRuneBurst(ServerLevel level) {
        BossVisuals.impact(this, "cave_rune", pendingCenter, pendingCenter, 4.8);
        for (Player player : playersNear(level, pendingCenter, 4.8D, 4.5D)) {
            hurtWithAbilityCap(level, player, 1.20F, 0.34F);
            RpgDamageBridge.addEffect(player, new MobEffectInstance(MobEffects.SLOWNESS, 70, 1), this);
            RpgDamageBridge.knockback(player, 0.6D, getX() - player.getX(), getZ() - player.getZ());
        }
        level.playSound(null, blockPosition(), SoundEvents.GENERIC_EXPLODE.value(), SoundSource.HOSTILE, 1.0F, 0.72F);
    }

    private void executeSwordDomain(ServerLevel level) {
        BossVisuals.impact(this, "cave_sword", pendingCenter, pendingCenter, 6.2);
        for (Player player : playersNear(level, pendingCenter, 6.2D, 5.0D)) {
            hurtWithAbilityCap(level, player, 1.10F, 0.28F);
            RpgDamageBridge.addEffect(player, new MobEffectInstance(MobEffects.WEAKNESS, 90, 0), this);
        }
        level.playSound(null, blockPosition(), SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.HOSTILE, 1.4F, 0.58F);
    }

    private void executeVoidStep(ServerLevel level) {
        Entity targetEntity = pendingTarget == null ? null : level.getEntity(pendingTarget);
        if (!(targetEntity instanceof LivingEntity target) || !validPlayerTarget(target)) {
            return;
        }
        Vec3 approach = pendingCenter.subtract(position());
        Vec3 horizontalApproach = new Vec3(approach.x, 0.0D, approach.z);
        if (horizontalApproach.lengthSqr() < 0.001D) {
            horizontalApproach = new Vec3(0.0D, 0.0D, 1.0D);
        }
        Vec3 destination = pendingCenter.subtract(horizontalApproach.normalize().scale(1.8D));
        BossVisuals.impact(this, "cave_step", position(), destination, VOID_STEP_DODGE_RADIUS);
        teleportTo(destination.x, destination.y, destination.z);
        lookAt(target, 180.0F, 180.0F);
        if (target.position().distanceToSqr(pendingCenter) <= VOID_STEP_DODGE_RADIUS * VOID_STEP_DODGE_RADIUS) {
            hurtWithAbilityCap(level, (Player) target, 1.15F, 0.38F);
        }
        level.playSound(null, target.blockPosition(), SoundEvents.ENDERMAN_TELEPORT, SoundSource.HOSTILE, 1.1F, 0.72F);
    }

    private LivingEntity selectTarget(ServerLevel level) {
        LivingEntity current = getTarget();
        if (current != null && current.isAlive() && validPlayerTarget(current)) {
            return current;
        }
        return playersNear(level, position(), 64.0D, 24.0D).stream()
                .min(Comparator.comparingDouble(this::distanceToSqr))
                .orElse(null);
    }

    private void tickVisuals(ServerLevel level) {
        Vec3 center = position().add(0.0D, getBbHeight() * 0.58D, 0.0D);
        if (!spawnVisualPlayed) {
            spawnVisualPlayed = true;
            level.sendParticles(ModParticles.RPG_SPATIAL_RIFT.get(), center.x, center.y, center.z,
                    72, 1.5D, 1.2D, 1.5D, 0.08D);
            level.sendParticles(ModParticles.RPG_GOLDEN_SPARK.get(), center.x, center.y, center.z,
                    54, 1.2D, 1.0D, 1.2D, 0.06D);
            level.playSound(null, blockPosition(), SoundEvents.RESPAWN_ANCHOR_DEPLETE.value(), SoundSource.HOSTILE, 1.2F, 0.58F);
        } else if (tickCount % 16 == 0) {
            level.sendParticles(ModParticles.RPG_GOLDEN_SPARK.get(), center.x, center.y, center.z,
                    4, 0.65D, 0.9D, 0.65D, 0.015D);
            level.sendParticles(ParticleTypes.ENCHANT, center.x, center.y, center.z,
                    5, 0.75D, 0.85D, 0.75D, 0.03D);
        }
    }





    private List<Player> playersNear(ServerLevel level, Vec3 center, double horizontalRadius, double verticalRange) {
        AABB area = new AABB(center, center).inflate(horizontalRadius, verticalRange, horizontalRadius);
        return level.getEntitiesOfClass(Player.class, area, player ->
                validPlayerTarget(player) && Math.abs(player.getY() - center.y) <= verticalRange);
    }

    private boolean validPlayerTarget(LivingEntity entity) {
        return entity instanceof Player player && player.isAlive() && !player.isCreative() && !player.isSpectator();
    }

    private float abilityDamage(float multiplier) {
        AttributeInstance attack = getAttribute(Attributes.ATTACK_DAMAGE);
        double base = attack == null ? 11.0D : attack.getValue();
        return Math.max(1.0F, (float) (base * multiplier));
    }

    private void hurtWithAbilityCap(ServerLevel level, Player player, float multiplier, float maxHealthRatio) {
        float cap = Math.max(4.0F, player.getMaxHealth() * maxHealthRatio);
        float damage = Math.min(abilityDamage(multiplier), cap);
        RpgDamageBridge.hurt(player, pendingAbility == Ability.RUNE_BURST
                ? RpgDamageBridge.magic(level, this) : RpgDamageBridge.mobAttack(this), damage);
    }

    @Override
    public void die(DamageSource source) {
        if (!level().isClientSide() && level() instanceof ServerLevel level) {
            Vec3 center = position().add(0.0D, getBbHeight() * 0.55D, 0.0D);
            level.sendParticles(ModParticles.RPG_GOLDEN_SPARK.get(), center.x, center.y, center.z,
                    88, 1.8D, 1.2D, 1.8D, 0.08D);
            level.sendParticles(ModParticles.RPG_SPATIAL_RIFT.get(), center.x, center.y, center.z,
                    66, 1.5D, 1.0D, 1.5D, 0.07D);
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
        output.putInt("Participants", participantCount);
        output.putDouble("SoloHealthBase", soloHealthBase);
        output.putDouble("SoloDamageBase", soloDamageBase);
        output.putBoolean("SpawnVisualPlayed", spawnVisualPlayed);
    }

    @Override
    public void readAdditionalSaveData(ValueInput input) {
        super.readAdditionalSaveData(input);
        bossLevel = com.yichede.yichederrpg.boss.BossBalance.level(input.getIntOr("BossLevel", bossLevel));
        participantCount = Math.clamp(input.getIntOr("Participants", participantCount), 1, 8);
        soloHealthBase = input.getDoubleOr("SoloHealthBase", soloHealthBase);
        soloDamageBase = input.getDoubleOr("SoloDamageBase", soloDamageBase);
        spawnVisualPlayed = input.getBooleanOr("SpawnVisualPlayed", false);
        bossEvent.setName(displayName(bossLevel));
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>("main", 5, state ->
                state.setAndContinue(state.isMoving() ? WALK : IDLE))
                .triggerableAnim("attack", ATTACK)
                .triggerableAnim("cast", CAST)
                .triggerableAnim("slam", SLAM));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return cache;
    }

    private enum Ability {
        NONE,
        RUNE_BURST,
        SWORD_DOMAIN,
        VOID_STEP
    }
}
