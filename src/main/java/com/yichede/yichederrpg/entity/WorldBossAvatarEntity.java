package com.yichede.yichederrpg.entity;

import com.yichede.yichederrpg.effect.BossVisuals;

import com.geckolib.animatable.GeoEntity;
import com.geckolib.animatable.instance.AnimatableInstanceCache;
import com.geckolib.animatable.manager.AnimatableManager;
import com.geckolib.animation.AnimationController;
import com.geckolib.animation.RawAnimation;
import com.geckolib.util.GeckoLibUtil;
import com.yichede.yichederrpg.platform.RpgDamageBridge;
import com.yichede.yichederrpg.registry.ModEntities;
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
import net.minecraft.world.entity.EntitySpawnReason;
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

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;

public class WorldBossAvatarEntity extends Monster implements GeoEntity {
    private static final String DISPLAY_NAME = "\u754c\u738b\u5206\u8eab\u00b7\u842c\u8c61\u528d\u541b";
    private static final RawAnimation IDLE = RawAnimation.begin().thenLoop("animation.yichederrpg.world_boss_avatar.idle");
    private static final RawAnimation WALK = RawAnimation.begin().thenLoop("animation.yichederrpg.world_boss_avatar.walk");
    private static final RawAnimation ATTACK = RawAnimation.begin().thenPlay("animation.yichederrpg.world_boss_avatar.attack");
    private static final RawAnimation CAST = RawAnimation.begin().thenPlay("animation.yichederrpg.world_boss_avatar.cast");
    private static final RawAnimation ULTIMATE = RawAnimation.begin().thenPlay("animation.yichederrpg.world_boss_avatar.ultimate");
    private static final DustParticleOptions GOLD = new DustParticleOptions(0xFFD45A, 1.35F);
    private static final DustParticleOptions VIOLET = new DustParticleOptions(0xB16CFF, 1.30F);
    private static final DustParticleOptions CYAN = new DustParticleOptions(0x55E9FF, 1.25F);

    private final ServerBossEvent bossEvent = new ServerBossEvent(
            UUID.randomUUID(), displayName(1), BossEvent.BossBarColor.PURPLE, BossEvent.BossBarOverlay.PROGRESS);
    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    private final List<UUID> cloneIds = new ArrayList<>();
    private UUID eventId;
    private UUID ownerBossId;
    private int bossLevel = 1;
    private int participantCount = 1;
    private int phase = 1;
    private int abilityCooldown = 70;
    private int phaseTicks;
    private int pendingTicks;
    private Ability pendingAbility = Ability.NONE;
    private Vec3 pendingCenter = Vec3.ZERO;
    private UUID pendingTarget;
    private double soloHealthBase = 1200.0D;
    private double soloDamageBase = 10.0D;
    private boolean eventBoss;
    private boolean clone;
    private int cloneRole;

    public WorldBossAvatarEntity(EntityType<? extends Monster> type, Level level) {
        super(type, level);
        xpReward = 0;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 1200.0D)
                .add(Attributes.ATTACK_DAMAGE, 10.0D)
                .add(Attributes.MOVEMENT_SPEED, 0.29D)
                .add(Attributes.FOLLOW_RANGE, 80.0D)
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.96D)
                .add(Attributes.ARMOR, 24.0D);
    }

    public static Component displayName(int level) {
        return Component.literal("Lv." + Math.max(1, level) + " " + DISPLAY_NAME)
                .withStyle(ChatFormatting.DARK_PURPLE, ChatFormatting.BOLD);
    }

    public void configureEventBoss(UUID eventUuid, int level, int participants) {
        eventId = eventUuid;
        eventBoss = true;
        clone = false;
        bossLevel = com.yichede.yichederrpg.boss.BossBalance.level(level);
        participantCount = Math.max(1, participants);
        com.yichede.yichederrpg.boss.BossEncounterRules.configure(this,
                com.yichede.yichederrpg.boss.BossBalance.Profile.WORLD, bossLevel, 1, 1);
        soloHealthBase = com.yichede.yichederrpg.boss.BossBalance.health(com.yichede.yichederrpg.boss.BossBalance.Profile.WORLD, bossLevel);
        soloDamageBase = com.yichede.yichederrpg.boss.BossBalance.attack(com.yichede.yichederrpg.boss.BossBalance.Profile.WORLD, bossLevel);
        applyStats(false);
        setHealth(getMaxHealth());
        setPersistenceRequired();
        bossEvent.setName(displayName(bossLevel));
        setCustomName(displayName(bossLevel));
        setCustomNameVisible(true);
    }

    private void configureClone(WorldBossAvatarEntity owner, int role, Vec3 position) {
        eventId = owner.eventId;
        ownerBossId = owner.getUUID();
        eventBoss = false;
        clone = true;
        cloneRole = role;
        bossLevel = owner.bossLevel;
        com.yichede.yichederrpg.boss.BossEncounterRules.configure(this,
                com.yichede.yichederrpg.boss.BossBalance.Profile.WORLD, bossLevel, 0.12, role == 0 ? 0.82 : 0.68);
        soloHealthBase = owner.soloHealthBase * 0.12D;
        soloDamageBase = owner.soloDamageBase * (role == 0 ? 0.82D : 0.68D);
        participantCount = owner.participantCount;
        applyStats(false);
        setHealth(getMaxHealth());
        setPersistenceRequired();
        setCustomName(Component.literal(switch (role) {
            case 0 -> "\u842c\u8c61\u9b54\u5f71\u00b7\u528d";
            case 1 -> "\u842c\u8c61\u9b54\u5f71\u00b7\u5f26";
            default -> "\u842c\u8c61\u9b54\u5f71\u00b7\u8853";
        }).withStyle(ChatFormatting.LIGHT_PURPLE));
        setCustomNameVisible(true);
        snapTo(position.x, position.y, position.z, role * 120.0F, 0.0F);
    }

    public UUID eventId() { return eventId; }

    public boolean isEventBoss() {
        return eventBoss && !clone;
    }

    public WorldBossAvatarEntity encounterOwner() {
        if (!clone) return this;
        if (level() instanceof ServerLevel level && ownerBossId != null
                && level.getEntity(ownerBossId) instanceof WorldBossAvatarEntity owner) return owner;
        return null;
    }

    public boolean isClone() {
        return clone;
    }

    public int cloneRole() {
        return cloneRole;
    }

    public int phase() {
        return phase;
    }

    public void scaleParticipantsUpTo(int participants) {
        int updated = Math.max(participantCount, participants);
        if (updated == participantCount) {
            return;
        }
        float ratio = getHealth() / Math.max(1.0F, getMaxHealth());
        participantCount = updated;
        applyStats(true);
        setHealth(Math.max(1.0F, getMaxHealth() * ratio));
    }

    public void resetEncounter() {
        phase = 1;
        phaseTicks = 0;
        abilityCooldown = 70;
        pendingAbility = Ability.NONE;
        pendingTarget = null;
        discardClones();
        removeAllEffects();
        setHealth(getMaxHealth());
        setTarget(null);
        getNavigation().stop();
        if (level() instanceof ServerLevel level) {
            Vec3 center = position().add(0.0D, getBbHeight() * 0.55D, 0.0D);
            level.sendParticles(ModParticles.RPG_SPATIAL_RIFT.get(), center.x, center.y, center.z,
                    72, 1.6D, 1.2D, 1.6D, 0.08D);
        }
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(2, new MeleeAttackGoal(this, 1.08D, true));
        goalSelector.addGoal(7, new WaterAvoidingRandomStrollGoal(this, 0.78D));
        goalSelector.addGoal(8, new LookAtPlayerGoal(this, Player.class, 32.0F));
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
        if (com.yichede.yichederrpg.boss.BossControlRules.active(this)) {
            BossVisuals.cancel(this);
            pendingAbility = Ability.NONE;
            abilityCooldown = Math.max(40, abilityCooldown);
            return;
        }
        if (clone) {
            tickClone(level);
            return;
        }

        bossEvent.setProgress(Math.clamp(getHealth() / Math.max(1.0F, getMaxHealth()), 0.0F, 1.0F));
        phaseTicks++;
        updatePhase(level);
        tickAura(level);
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
            level.sendParticles(ModParticles.RPG_HEAVY_SLASH.get(), target.getX(), target.getY() + 1.0D, target.getZ(),
                    18, 0.65D, 0.75D, 0.65D, 0.04D);
        }
        return hurt;
    }

    private void updatePhase(ServerLevel level) {
        float ratio = getHealth() / Math.max(1.0F, getMaxHealth());
        if (phase == 1 && ratio <= 0.70F) {
            phase = 2;
            phaseTicks = 0;
            spawnClones(level);
            announcePhase(level, "message.yichederrpg.world_boss_phase_two");
        } else if (phase <= 2 && ratio <= 0.35F) {
            phase = 3;
            phaseTicks = 0;
            discardClones();
            announcePhase(level, "message.yichederrpg.world_boss_phase_three");
        } else if (phase == 2 && phaseTicks >= 35 * 20) {
            mergeClones(level);
            phaseTicks = 0;
        }
    }

    private void startAbility(ServerLevel level, LivingEntity target) {
        if (phase == 1) {
            int choice = Math.floorMod(tickCount / 20 + bossLevel, 3);
            pendingAbility = choice == 0 ? Ability.FAN_SLASH : choice == 1 ? Ability.VOID_PURSUIT : Ability.MELEE_COMBO;
        } else if (phase == 2) {
            pendingAbility = phaseTicks % 160 < 80 ? Ability.SHADOW_SWAP : Ability.MIRAGE_SHOCKWAVE;
        } else {
            int choice = Math.floorMod(tickCount / 16 + participantCount, 3);
            pendingAbility = choice == 0 ? Ability.SWORD_RAIN : choice == 1 ? Ability.FARTHEST_MARK : Ability.HEAVENLY_CALAMITY;
        }
        pendingTarget = target.getUUID();
        pendingCenter = target.position();
        pendingTicks = switch (pendingAbility) {
            case MELEE_COMBO, VOID_PURSUIT -> 20;
            case FAN_SLASH, SHADOW_SWAP -> 28;
            case MIRAGE_SHOCKWAVE, SWORD_RAIN, FARTHEST_MARK -> 36;
            case HEAVENLY_CALAMITY -> 64;
            default -> 20;
        };
        renderWarning(level);
        getNavigation().stop();
        triggerAnim("main", pendingAbility == Ability.HEAVENLY_CALAMITY ? "ultimate" : "cast");
        level.playSound(null, blockPosition(), SoundEvents.ENCHANTMENT_TABLE_USE, SoundSource.HOSTILE, 1.2F, 0.62F);
    }

    private void tickPendingAbility(ServerLevel level) {
        pendingTicks--;
        if (pendingTicks % 4 == 0 || pendingTicks <= 1) renderWarning(level);
        if (pendingTicks > 0) {
            return;
        }
        BossVisuals.cancel(this);
        switch (pendingAbility) {
            case MELEE_COMBO -> executeMeleeCombo(level);
            case FAN_SLASH -> executeFanSlash(level);
            case VOID_PURSUIT -> executeVoidPursuit(level);
            case SHADOW_SWAP -> executeShadowSwap(level);
            case MIRAGE_SHOCKWAVE -> executeMirageShockwave(level);
            case SWORD_RAIN -> executeSwordRain(level);
            case FARTHEST_MARK -> executeFarthestMark(level);
            case HEAVENLY_CALAMITY -> executeHeavenlyCalamity(level);
            default -> {
            }
        }
        pendingAbility = Ability.NONE;
        pendingTarget = null;
        float healthRatio = getHealth() / Math.max(1.0F, getMaxHealth());
        abilityCooldown = healthRatio <= 0.10F ? 32 : phase == 3 ? 44 : 58;
    }

    private void renderWarning(ServerLevel level) {
        String shape = "mark", style = "world_sword";
        Vec3 center = pendingCenter, direction = pendingCenter.subtract(position());
        double radius = 0.6, length = 0;
        switch (pendingAbility) {
            case FAN_SLASH -> { shape = "cone"; center = position(); radius = 0.58; length = 13; }
            case MIRAGE_SHOCKWAVE -> { shape = "box"; center = position(); radius = 7.5; style = "raid_slam"; }
            case SWORD_RAIN -> { shape = "cross"; radius = 1.6; length = 10; style = "world_rain"; direction = Vec3.ZERO; }
            case HEAVENLY_CALAMITY -> { shape = "calamity"; center = position(); radius = 30; length = 3.2; style = "world_calamity"; }
            case FARTHEST_MARK -> {
                Player target = playersNear(level, position(), 40.0D).stream().max(Comparator.comparingDouble(this::distanceToSqr)).orElse(null);
                if (target != null) center = target.position();
            }
            case SHADOW_SWAP -> { center = position(); style = "world_clone"; }
            case VOID_PURSUIT, MELEE_COMBO -> {
                Player target = targetPlayer(level); if (target != null) center = target.position();
                style = pendingAbility == Ability.VOID_PURSUIT ? "world_clone" : "world_sword";
            }
            default -> { return; }
        }
        BossVisuals.warning(this, "cast", style, shape, center, direction, radius, length, pendingTicks);
    }

    private void executeMeleeCombo(ServerLevel level) {
        Player target = targetPlayer(level);
        if (target == null) return;
        BossVisuals.impact(this, "world_sword", target.position(), target.position(), 2);
        teleportBehind(target);
        for (int i = 0; i < 3; i++) {
            hurtCapped(level, target, 0.55F, 0.13F, true);
        }
    }

    private void executeFanSlash(ServerLevel level) {
        Vec3 forward = pendingCenter.subtract(position());
        forward = new Vec3(forward.x, 0.0D, forward.z).normalize();
        BossVisuals.impact(this, "world_sword", position(), position().add(forward.scale(13)), 13);
        for (Player player : playersNear(level, position(), 13.0D)) {
            if (isInFrontCone(player.position(), forward, 0.58D)) {
                hurtCapped(level, player, 1.05F, 0.24F, true);
            }
        }
    }

    private void executeVoidPursuit(ServerLevel level) {
        Player target = targetPlayer(level);
        if (target == null) return;
        BossVisuals.impact(this, "world_clone", position(), target.position(), 2);
        teleportBehind(target);
        hurtCapped(level, target, 1.20F, 0.28F, true);
    }

    private void executeShadowSwap(ServerLevel level) {
        List<WorldBossAvatarEntity> clones = livingClones(level);
        if (clones.isEmpty()) return;
        WorldBossAvatarEntity chosen = clones.get(level.getRandom().nextInt(clones.size()));
        Vec3 old = position();
        BossVisuals.impact(this, "world_clone", old, chosen.position(), 3);
        teleportTo(chosen.getX(), chosen.getY(), chosen.getZ());
        chosen.teleportTo(old.x, old.y, old.z);
    }

    private void executeMirageShockwave(ServerLevel level) {
        BossVisuals.impact(this, "raid_slam", position(), position(), 7.5);
        mergeClones(level);
        for (Player player : playersNear(level, position(), 7.5D)) {
            hurtCapped(level, player, 1.05F, 0.22F);
            RpgDamageBridge.knockback(player, 0.75D, getX() - player.getX(), getZ() - player.getZ());
        }
        spawnClones(level);
    }

    private void executeSwordRain(ServerLevel level) {
        for (Player player : playersNear(level, pendingCenter, 10.0D)) {
            if (Math.abs(player.getX() - pendingCenter.x) < 1.6D || Math.abs(player.getZ() - pendingCenter.z) < 1.6D) {
                hurtCapped(level, player, 0.95F, 0.20F, true);
            }
        }
        BossVisuals.impact(this, "world_rain", pendingCenter, pendingCenter, 10);
    }

    private void executeFarthestMark(ServerLevel level) {
        Player target = playersNear(level, position(), 40.0D).stream()
                .max(Comparator.comparingDouble(this::distanceToSqr)).orElse(null);
        if (target == null) return;
        Vec3 mark = target.position();
        BossVisuals.impact(this, "cave_rune", mark, mark, 2.6);
        teleportTo(mark.x + 2.0D, mark.y, mark.z);
        hurtCapped(level, target, 1.10F, 0.24F);
    }

    private void executeHeavenlyCalamity(ServerLevel level) {
        BossVisuals.impact(this, "world_calamity", position(), position(), 30);
        List<Vec3> safeZones = safeZones();
        for (Player player : playersNear(level, position(), 30.0D)) {
            boolean safe = safeZones.stream().anyMatch(zone -> horizontalDistanceSqr(zone, player.position()) <= 3.2D * 3.2D);
            if (!safe) {
                hurtCapped(level, player, 1.45F, 0.38F);
                RpgDamageBridge.addEffect(player, new MobEffectInstance(MobEffects.SLOWNESS, 60, 1), this);
            }
        }
        level.playSound(null, blockPosition(), SoundEvents.LIGHTNING_BOLT_THUNDER, SoundSource.HOSTILE, 1.5F, 0.62F);
    }

    private void tickClone(ServerLevel level) {
        Entity owner = ownerBossId == null ? null : level.getEntity(ownerBossId);
        if (!(owner instanceof WorldBossAvatarEntity boss) || !boss.isAlive() || boss.phase != 2) {
            discard();
            return;
        }
        if (tickCount % (cloneRole == 0 ? 54 : 42) != 0) {
            return;
        }
        Player target = playersNear(level, position(), 45.0D).stream()
                .min(Comparator.comparingDouble(this::distanceToSqr)).orElse(null);
        if (target == null) return;
        if (cloneRole == 0) {
            teleportBehind(target);
            hurtCapped(level, target, 0.62F, 0.13F, true);
        } else if (cloneRole == 1) {
            renderLine(level, position().add(0.0D, 1.3D, 0.0D), target.position().add(0.0D, 1.0D, 0.0D), CYAN);
            hurtCapped(level, target, 0.54F, 0.11F, true);
        } else {
            renderCircle(level, target.position(), 2.8D, VIOLET);
            hurtCapped(level, target, 0.58F, 0.12F);
            RpgDamageBridge.addEffect(target, new MobEffectInstance(MobEffects.WEAKNESS, 50, 0), this);
        }
    }

    private void spawnClones(ServerLevel level) {
        discardClones();
        for (int role = 0; role < 3; role++) {
            WorldBossAvatarEntity cloneEntity = ModEntities.WORLD_BOSS_AVATAR.get().create(level, EntitySpawnReason.EVENT);
            if (cloneEntity == null) continue;
            double angle = Math.PI * 2.0D * role / 3.0D;
            Vec3 position = position().add(Math.cos(angle) * 5.5D, 0.0D, Math.sin(angle) * 5.5D);
            cloneEntity.configureClone(this, role, position);
            level.addFreshEntity(cloneEntity);
            cloneIds.add(cloneEntity.getUUID());
        }
    }

    private void mergeClones(ServerLevel level) {
        for (WorldBossAvatarEntity cloneEntity : livingClones(level)) {
            Vec3 from = cloneEntity.position().add(0.0D, 1.0D, 0.0D);
            renderLine(level, from, position().add(0.0D, 1.4D, 0.0D), VIOLET);
            cloneEntity.discard();
        }
        cloneIds.clear();
        level.playSound(null, blockPosition(), SoundEvents.RESPAWN_ANCHOR_DEPLETE.value(), SoundSource.HOSTILE, 1.2F, 0.7F);
    }

    private void discardClones() {
        if (!(level() instanceof ServerLevel level)) {
            cloneIds.clear();
            return;
        }
        livingClones(level).forEach(Entity::discard);
        cloneIds.clear();
    }

    private List<WorldBossAvatarEntity> livingClones(ServerLevel level) {
        List<WorldBossAvatarEntity> clones = new ArrayList<>();
        for (UUID id : List.copyOf(cloneIds)) {
            if (level.getEntity(id) instanceof WorldBossAvatarEntity cloneEntity && cloneEntity.isAlive()) {
                clones.add(cloneEntity);
            }
        }
        return clones;
    }

    private void applyStats(boolean preserveHealth) {
        float ratio = preserveHealth ? getHealth() / Math.max(1.0F, getMaxHealth()) : 1.0F;
        AttributeInstance health = getAttribute(Attributes.MAX_HEALTH);
        AttributeInstance damage = getAttribute(Attributes.ATTACK_DAMAGE);
        if (health != null) {
            health.setBaseValue(soloHealthBase * com.yichede.yichederrpg.boss.BossBalance.partyMultiplier(
                    com.yichede.yichederrpg.boss.BossBalance.Profile.WORLD, participantCount));
        }
        if (damage != null) {
            damage.setBaseValue(soloDamageBase);
        }
        if (preserveHealth) {
            setHealth(Math.max(1.0F, getMaxHealth() * ratio));
        }
    }

    private void announcePhase(ServerLevel level, String key) {
        Component message = Component.translatable(key).withStyle(ChatFormatting.LIGHT_PURPLE, ChatFormatting.BOLD);
        playersNear(level, position(), 48.0D).forEach(player ->
                com.yichede.yichederrpg.platform.RpgPlayerBridge.sendClientMessage(player, message, false));
        level.sendParticles(ModParticles.RPG_SPATIAL_RIFT.get(), getX(), getY() + 1.5D, getZ(),
                84, 1.8D, 1.5D, 1.8D, 0.08D);
    }

    private LivingEntity selectTarget(ServerLevel level) {
        LivingEntity current = getTarget();
        if (validTarget(current)) {
            return current;
        }
        Player nearest = playersNear(level, position(), 56.0D).stream()
                .min(Comparator.comparingDouble(this::distanceToSqr)).orElse(null);
        setTarget(nearest);
        return nearest;
    }

    private Player targetPlayer(ServerLevel level) {
        Entity entity = pendingTarget == null ? null : level.getEntity(pendingTarget);
        return entity instanceof Player player && validTarget(player) ? player : null;
    }

    private List<Player> playersNear(ServerLevel level, Vec3 center, double radius) {
        return level.getEntitiesOfClass(Player.class, new AABB(center, center).inflate(radius, 16.0D, radius), this::validTarget);
    }

    private boolean validTarget(LivingEntity entity) {
        return entity instanceof Player player && player.isAlive() && !player.isCreative() && !player.isSpectator();
    }

    private void hurtCapped(ServerLevel level, Player player, float multiplier, float maxHealthRatio) {
        hurtCapped(level, player, multiplier, maxHealthRatio, false);
    }

    private void hurtCapped(ServerLevel level, Player player, float multiplier, float maxHealthRatio, boolean physical) {
        AttributeInstance attack = getAttribute(Attributes.ATTACK_DAMAGE);
        float raw = (float) ((attack == null ? 10.0D : attack.getValue()) * multiplier);
        float cap = Math.max(4.0F, player.getMaxHealth() * maxHealthRatio);
        RpgDamageBridge.hurt(player, physical ? RpgDamageBridge.mobAttack(this)
                : RpgDamageBridge.magic(level, this), Math.min(raw, cap));
    }

    private void teleportBehind(Player target) {
        Vec3 look = target.getLookAngle();
        Vec3 horizontal = new Vec3(look.x, 0.0D, look.z);
        if (horizontal.lengthSqr() < 0.001D) horizontal = new Vec3(0.0D, 0.0D, 1.0D);
        Vec3 position = target.position().subtract(horizontal.normalize().scale(1.8D));
        teleportTo(position.x, position.y, position.z);
        lookAt(target, 180.0F, 180.0F);
    }

    private boolean isInFrontCone(Vec3 point, Vec3 forward, double minimumDot) {
        Vec3 to = point.subtract(position());
        Vec3 horizontal = new Vec3(to.x, 0.0D, to.z);
        return horizontal.lengthSqr() <= 13.0D * 13.0D
                && horizontal.lengthSqr() > 0.001D
                && horizontal.normalize().dot(forward) >= minimumDot;
    }

    private void renderCircle(ServerLevel level, Vec3 center, double radius, DustParticleOptions color) {
        BossVisuals.impact(this, "cave_rune", center, center, radius);
    }





    private List<Vec3> safeZones() {
        Vec3 base = position();
        return List.of(base.add(7.5D, 0.0D, 7.5D), base.add(-7.5D, 0.0D, -7.5D));
    }

    private void renderLine(ServerLevel level, Vec3 start, Vec3 end, DustParticleOptions color) {
        BossVisuals.impact(this, "world_clone", start, end, 2);
    }

    private void tickAura(ServerLevel level) {
        if (tickCount % 10 == 0) {
            level.sendParticles(phase == 3 ? ModParticles.RPG_SWORD_GLINT.get() : ModParticles.RPG_GOLDEN_SPARK.get(),
                    getX(), getY() + getBbHeight() * 0.55D, getZ(),
                    phase == 3 ? 8 : 4, 0.8D, 1.1D, 0.8D, 0.03D);
            level.sendParticles(ParticleTypes.ENCHANT, getX(), getY() + 1.1D, getZ(),
                    4, 0.8D, 0.9D, 0.8D, 0.02D);
        }
    }

    private static double horizontalDistanceSqr(Vec3 a, Vec3 b) {
        double dx = a.x - b.x;
        double dz = a.z - b.z;
        return dx * dx + dz * dz;
    }

    @Override
    public void die(DamageSource source) {
        if (!level().isClientSide() && level() instanceof ServerLevel level) {
            if (!clone) {
                discardClones();
                bossEvent.removeAllPlayers();
                level.sendParticles(ModParticles.RPG_GOLDEN_SPARK.get(), getX(), getY() + 1.5D, getZ(),
                        120, 2.4D, 1.8D, 2.4D, 0.10D);
            } else if (ownerBossId != null && level.getEntity(ownerBossId) instanceof WorldBossAvatarEntity owner) {
                owner.hurtServer(level, level.damageSources().magic(), Math.max(1.0F, owner.getMaxHealth() * 0.025F));
            }
        }
        super.die(source);
    }

    @Override
    public void startSeenByPlayer(ServerPlayer player) {
        super.startSeenByPlayer(player);
        if (!clone) bossEvent.addPlayer(player);
    }

    @Override
    public void stopSeenByPlayer(ServerPlayer player) {
        super.stopSeenByPlayer(player);
        if (!clone) bossEvent.removePlayer(player);
    }

    @Override
    public boolean removeWhenFarAway(double distanceToClosestPlayer) {
        return false;
    }

    @Override
    public void remove(RemovalReason reason) {
        super.remove(reason);
        if (!level().isClientSide() && !clone) {
            bossEvent.removeAllPlayers();
        }
    }

    @Override
    public void addAdditionalSaveData(ValueOutput output) {
        super.addAdditionalSaveData(output);
        if (eventId != null) output.putString("EventId", eventId.toString());
        if (ownerBossId != null) output.putString("OwnerBossId", ownerBossId.toString());
        output.putInt("BossLevel", bossLevel);
        output.putInt("Participants", participantCount);
        output.putInt("Phase", phase);
        output.putDouble("SoloHealthBase", soloHealthBase);
        output.putDouble("SoloDamageBase", soloDamageBase);
        output.putBoolean("EventBoss", eventBoss);
        output.putBoolean("Clone", clone);
        output.putInt("CloneRole", cloneRole);
    }

    @Override
    public void readAdditionalSaveData(ValueInput input) {
        super.readAdditionalSaveData(input);
        eventId = readUuid(input.getStringOr("EventId", ""));
        ownerBossId = readUuid(input.getStringOr("OwnerBossId", ""));
        bossLevel = com.yichede.yichederrpg.boss.BossBalance.level(input.getIntOr("BossLevel", 1));
        participantCount = Math.max(1, input.getIntOr("Participants", 1));
        phase = Math.clamp(input.getIntOr("Phase", 1), 1, 3);
        soloHealthBase = input.getDoubleOr("SoloHealthBase", 1200.0D);
        soloDamageBase = input.getDoubleOr("SoloDamageBase", 10.0D);
        eventBoss = input.getBooleanOr("EventBoss", false);
        clone = input.getBooleanOr("Clone", false);
        cloneRole = Math.clamp(input.getIntOr("CloneRole", 0), 0, 2);
        bossEvent.setName(displayName(bossLevel));
    }

    private static UUID readUuid(String value) {
        try {
            return value.isBlank() ? null : UUID.fromString(value);
        } catch (IllegalArgumentException ignored) {
            return null;
        }
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>("main", 4, state ->
                state.setAndContinue(state.isMoving() ? WALK : IDLE))
                .triggerableAnim("attack", ATTACK)
                .triggerableAnim("cast", CAST)
                .triggerableAnim("ultimate", ULTIMATE));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return cache;
    }

    private enum Ability {
        NONE,
        MELEE_COMBO,
        FAN_SLASH,
        VOID_PURSUIT,
        SHADOW_SWAP,
        MIRAGE_SHOCKWAVE,
        SWORD_RAIN,
        FARTHEST_MARK,
        HEAVENLY_CALAMITY
    }
}
