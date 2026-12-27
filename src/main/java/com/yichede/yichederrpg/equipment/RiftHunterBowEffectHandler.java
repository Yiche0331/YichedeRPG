package com.yichede.yichederrpg.equipment;

import com.yichede.yichederrpg.api.RPGSystemAPI;
import com.yichede.yichederrpg.api.Rarity;
import com.yichede.yichederrpg.dungeon.DungeonEventHandler;
import com.yichede.yichederrpg.dungeon.RiftGuardianCombatRules;
import com.yichede.yichederrpg.entity.RiftWeaponEffectEntity;
import com.yichede.yichederrpg.entity.PesticideArrowEntity;
import com.yichede.yichederrpg.event.ItemDurabilityHandler;
import com.yichede.yichederrpg.platform.RpgDamageBridge;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.tick.EntityTickEvent;

import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

public class RiftHunterBowEffectHandler {
    private static final String FROST_STACKS_TAG = "yichederrpg:frostmoon_stacks";
    private static final String FROST_EXPIRE_TAG = "yichederrpg:frostmoon_expire";
    private static final String VOID_MARK_EXPIRE_TAG = "yichederrpg:void_draw_mark_expire";
    private static final String MIASMA_EXPIRE_TAG = "yichederrpg:miasma_vine_expire";
    private static final String MIASMA_NEXT_TICK_TAG = "yichederrpg:miasma_vine_next_tick";
    private static final String MIASMA_DAMAGE_TAG = "yichederrpg:miasma_vine_damage";
    private static final String MIASMA_OWNER_TAG = "yichederrpg:miasma_vine_owner";

    private final Map<UUID, Long> thunderCooldowns = new HashMap<>();
    private final Map<UUID, Long> voidCooldowns = new HashMap<>();
    private final Map<UUID, Long> dawnCooldowns = new HashMap<>();
    private boolean applyingBonusDamage;

    @SubscribeEvent(priority = EventPriority.LOW)
    public void onIncomingDamage(LivingIncomingDamageEvent event) {
        if (applyingBonusDamage || event.getEntity().level().isClientSide()) {
            return;
        }
        LivingEntity target = event.getEntity();
        float amount = event.getAmount();
        float modified = amount;
        long now = target.level().getGameTime();

        if (isPlayerProjectile(event.getSource()) && target.getPersistentData().getLongOr(VOID_MARK_EXPIRE_TAG, 0L) > now) {
            modified *= 1.08F;
            riftEffect(target, RiftWeaponEffectEntity.VOID_DRAW, 0.55F, 12);
        }

        AttackContext context = resolveContext(event.getSource());
        if (context == null) {
            if (Float.compare(modified, amount) != 0) {
                event.setAmount(modified);
            }
            return;
        }

        if (context.variant() == RiftHunterBowHelper.Variant.BLOODTHORN_NIGHT
                && target.getHealth() <= target.getMaxHealth() * 0.35F) {
            modified *= 1.18F;
            riftEffect(target, RiftWeaponEffectEntity.BLOODTHORN, 0.7F, 14);
        } else if (context.variant() == RiftHunterBowHelper.Variant.DAWNSTAR_PIERCER
                && isBossOrElite(target)) {
            modified *= 1.12F;
            riftEffect(target, RiftWeaponEffectEntity.DAWNSTAR, 0.75F, 14);
        }

        if (Float.compare(modified, amount) != 0) {
            event.setAmount(modified);
        }
    }

    @SubscribeEvent
    public void onDamagePost(LivingDamageEvent.Post event) {
        if (applyingBonusDamage || event.getEntity().level().isClientSide()) {
            return;
        }
        AttackContext context = resolveContext(event.getSource());
        if (context == null) {
            return;
        }
        LivingEntity target = event.getEntity();
        float damage = event.getHealthDamage();
        if (damage <= 0.0F) {
            return;
        }

        switch (context.variant()) {
            case FROSTMOON_STRING -> handleFrostmoon(context, target, damage);
            case THUNDERFEATHER -> handleThunderfeather(context, target, damage);
            case BLOODTHORN_NIGHT -> handleBloodthorn(context, target, damage);
            case VOID_DRAW -> handleVoidDraw(context, target);
            case MIASMA_VINE -> handleMiasmaVine(context, target, damage);
            case DAWNSTAR_PIERCER -> handleDawnstar(context, target, damage);
        }
    }

    @SubscribeEvent
    public void onEntityTick(EntityTickEvent.Post event) {
        if (!(event.getEntity() instanceof LivingEntity target) || target.level().isClientSide()) {
            return;
        }
        long now = target.level().getGameTime();
        if (target.getPersistentData().getLongOr(MIASMA_EXPIRE_TAG, 0L) <= now) {
            return;
        }
        long nextTick = target.getPersistentData().getLongOr(MIASMA_NEXT_TICK_TAG, 0L);
        if (nextTick > now) {
            return;
        }

        target.getPersistentData().putLong(MIASMA_NEXT_TICK_TAG, now + 20L);
        float damage = (float) Math.max(0.5D, target.getPersistentData().getDoubleOr(MIASMA_DAMAGE_TAG, 0.0D));
        Entity owner = findMiasmaOwner(target);
        DamageSource source = owner instanceof Player player
                ? RpgDamageBridge.indirectMagic(target, player, player)
                : RpgDamageBridge.magic(target);
        applyingBonusDamage = true;
        try {
            RpgDamageBridge.hurt(target, source, damage);
        } finally {
            applyingBonusDamage = false;
        }
        if (target.level() instanceof ServerLevel level) {
            RiftWeaponParticleEffects.play(target, RiftWeaponEffectEntity.MIASMA_VINE, 0.5F);
        }
    }

    private void handleFrostmoon(AttackContext context, LivingEntity target, float damage) {
        if (context.attacker().getRandom().nextDouble() >= 0.30) {
            return;
        }
        RpgDamageBridge.addEffect(target, new MobEffectInstance(MobEffects.SLOWNESS, 50, 1), context.attacker());

        long now = target.level().getGameTime();
        if (target.getPersistentData().getLongOr(FROST_EXPIRE_TAG, 0L) <= now) {
            target.getPersistentData().putInt(FROST_STACKS_TAG, 0);
        }
        int stacks = target.getPersistentData().getIntOr(FROST_STACKS_TAG, 0) + 1;
        target.getPersistentData().putInt(FROST_STACKS_TAG, stacks);
        target.getPersistentData().putLong(FROST_EXPIRE_TAG, now + 100L);

        riftEffect(target, RiftWeaponEffectEntity.FROSTMOON, stacks >= 3 ? 1.1F : 0.75F, stacks >= 3 ? 18 : 14);
        burst(target, SoundEvents.PLAYER_HURT_FREEZE, 0.5F, 1.4F);
        if (stacks < 3) {
            return;
        }

        target.getPersistentData().putInt(FROST_STACKS_TAG, 0);
        if (!isBossLike(target)) {
            RpgDamageBridge.setFullyFrozen(target);
        }
        applyBonusDamage(context, target, damage * 0.45F, SoundEvents.GLASS.breakSound().orElseThrow().value(), 0.7F, 1.2F);
    }

    private void handleThunderfeather(AttackContext context, LivingEntity target, float damage) {
        long now = target.level().getGameTime();
        if (!cooldownReady(thunderCooldowns, context.attacker().getUUID(), now, 40L)
                || context.attacker().getRandom().nextDouble() >= 0.25) {
            return;
        }

        Set<UUID> hit = new HashSet<>();
        hit.add(target.getUUID());
        riftEffect(target, RiftWeaponEffectEntity.THUNDERFEATHER, 0.85F, 14);
        LivingEntity current = target;
        for (int i = 0; i < 3; i++) {
            Optional<LivingEntity> next = findChainTarget(context.attacker(), current, hit, 6.0);
            if (next.isEmpty()) {
                break;
            }
            LivingEntity chained = next.get();
            hit.add(chained.getUUID());
            riftEffect(chained, RiftWeaponEffectEntity.THUNDERFEATHER, 0.82F, 14);
            applyBonusDamage(context, chained, damage * 0.40F, SoundEvents.LIGHTNING_BOLT_IMPACT, 0.55F, 1.6F);
            current = chained;
        }
    }

    private void handleBloodthorn(AttackContext context, LivingEntity target, float damage) {
        RpgDamageBridge.heal(context.attacker(), Math.max(0.5F, damage * 0.03F));
        riftEffect(target, RiftWeaponEffectEntity.BLOODTHORN, 0.72F, 14);
        if (target.isDeadOrDying() && context.attacker().getRandom().nextDouble() < 0.20) {
            RPGSystemAPI.getResourceAPI().ifPresent(api -> api.restoreMana(context.attacker(), 5.0));
            riftEffect(context.attacker(), RiftWeaponEffectEntity.BLOODTHORN, 0.8F, 16);
        }
    }

    private void handleVoidDraw(AttackContext context, LivingEntity target) {
        if (!context.fullDraw()) {
            return;
        }
        long now = target.level().getGameTime();
        if (!cooldownReady(voidCooldowns, context.attacker().getUUID(), now, 100L)) {
            return;
        }

        target.getPersistentData().putLong(VOID_MARK_EXPIRE_TAG, now + 80L);
        riftEffect(target, RiftWeaponEffectEntity.VOID_DRAW, 1.05F, 28);
        if (!(target.level() instanceof ServerLevel level)) {
            return;
        }

        for (LivingEntity nearby : level.getEntitiesOfClass(LivingEntity.class, target.getBoundingBox().inflate(4.0))) {
            if (nearby == target || nearby == context.attacker() || nearby instanceof Player || !nearby.isAlive()) {
                continue;
            }
            Vec3 pull = target.position().subtract(nearby.position());
            double length = pull.length();
            if (length <= 0.01) {
                continue;
            }
            Vec3 motion = pull.scale(0.45 / length);
            nearby.setDeltaMovement(nearby.getDeltaMovement().add(motion.x, 0.08, motion.z));
            nearby.syncVelocity = true;
        }
        burst(target, SoundEvents.ENDERMAN_TELEPORT, 0.7F, 0.8F);
    }

    private void handleMiasmaVine(AttackContext context, LivingEntity target, float damage) {
        boolean pesticide = context.pesticideAmmo();
        int duration = pesticide ? 140 : 100;
        int amplifier = pesticide ? 1 : 0;
        float perTick = (float) Math.max(1.0, Math.min(12.0,
                Math.max(damage * 0.08F, target.getMaxHealth() * 0.01F)));
        if (pesticide) {
            perTick *= 1.5F;
        }

        long now = target.level().getGameTime();
        target.getPersistentData().putLong(MIASMA_EXPIRE_TAG, Math.max(
                target.getPersistentData().getLongOr(MIASMA_EXPIRE_TAG, 0L),
                now + duration
        ));
        target.getPersistentData().putLong(MIASMA_NEXT_TICK_TAG, now + 20L);
        target.getPersistentData().putDouble(MIASMA_DAMAGE_TAG, Math.max(
                target.getPersistentData().getDoubleOr(MIASMA_DAMAGE_TAG, 0.0D),
                perTick
        ));
        target.getPersistentData().putString(MIASMA_OWNER_TAG, context.attacker().getUUID().toString());
        RpgDamageBridge.addEffect(target, new MobEffectInstance(MobEffects.POISON, duration, amplifier), context.attacker());
        riftEffect(target, RiftWeaponEffectEntity.MIASMA_VINE, pesticide ? 1.0F : 0.82F, pesticide ? 22 : 18);
        burst(target, SoundEvents.SPLASH_POTION_BREAK, 0.55F, pesticide ? 0.75F : 1.0F);
    }

    private void handleDawnstar(AttackContext context, LivingEntity target, float damage) {
        if (!context.fullDraw() || context.attacker().getRandom().nextDouble() >= 0.20) {
            return;
        }
        long now = target.level().getGameTime();
        if (!cooldownReady(dawnCooldowns, context.attacker().getUUID(), now, 60L)) {
            return;
        }
        riftEffect(target, RiftWeaponEffectEntity.DAWNSTAR, 1.05F, 18);
        applyBonusDamage(context, target, damage * 0.65F, SoundEvents.BEACON_POWER_SELECT, 0.7F, 1.7F);
    }

    private AttackContext resolveContext(DamageSource source) {
        if (!(source.getEntity() instanceof Player player) || !(source.getDirectEntity() instanceof Projectile projectile)) {
            return null;
        }

        ItemStack weapon = ItemStack.EMPTY;
        if (projectile instanceof AbstractArrow arrow) {
            ItemStack firedWeapon = arrow.getWeaponItem();
            if (firedWeapon != null) {
                weapon = firedWeapon;
            }
        }
        Optional<RiftHunterBowHelper.Variant> variant = RiftHunterBowHelper.getVariant(weapon);
        if (variant.isEmpty()) {
            String id = projectile.getPersistentData().getStringOr(RiftHunterBowHelper.BOW_ID_TAG, "");
            variant = RiftHunterBowHelper.getVariant(id);
        }
        if (variant.isEmpty()) {
            return null;
        }
        if (!weapon.isEmpty() && (ItemDurabilityHandler.isBroken(weapon) || !EquipmentSetHelper.canUse(player, weapon))) {
            return null;
        }

        boolean fullDraw = projectile instanceof AbstractArrow arrow && arrow.isCritArrow();
        boolean pesticideAmmo = projectile instanceof PesticideArrowEntity
                || projectile.getPersistentData().getBooleanOr(RiftHunterBowHelper.PESTICIDE_AMMO_TAG, false);
        return new AttackContext(player, projectile, weapon, variant.get(), fullDraw, pesticideAmmo);
    }

    private boolean isPlayerProjectile(DamageSource source) {
        return source.getEntity() instanceof Player && source.getDirectEntity() instanceof Projectile;
    }

    private boolean cooldownReady(Map<UUID, Long> cooldowns, UUID playerId, long now, long cooldownTicks) {
        long nextReady = cooldowns.getOrDefault(playerId, Long.MIN_VALUE);
        if (nextReady > now) {
            return false;
        }
        cooldowns.put(playerId, now + cooldownTicks);
        return true;
    }

    private Optional<LivingEntity> findChainTarget(Player attacker, LivingEntity origin, Set<UUID> alreadyHit,
                                                   double radius) {
        if (!(origin.level() instanceof ServerLevel level)) {
            return Optional.empty();
        }
        AABB area = origin.getBoundingBox().inflate(radius);
        return level.getEntitiesOfClass(LivingEntity.class, area, entity ->
                        entity.isAlive()
                                && entity != attacker
                                && !(entity instanceof Player)
                                && !alreadyHit.contains(entity.getUUID())
                                && !attacker.isAlliedTo(entity))
                .stream()
                .min(Comparator.comparingDouble(entity -> entity.distanceToSqr(origin)));
    }

    private Entity findMiasmaOwner(LivingEntity target) {
        if (!(target.level() instanceof ServerLevel level)) {
            return null;
        }
        String ownerId = target.getPersistentData().getStringOr(MIASMA_OWNER_TAG, "");
        if (ownerId.isBlank()) {
            return null;
        }
        try {
            ServerPlayer player = level.getServer().getPlayerList().getPlayer(UUID.fromString(ownerId));
            return player;
        } catch (IllegalArgumentException ignored) {
            return null;
        }
    }

    private void applyBonusDamage(AttackContext context, LivingEntity target, float amount,
                                  SoundEvent sound, float volume, float pitch) {
        if (amount <= 0.0F || !target.isAlive()) {
            return;
        }
        applyingBonusDamage = true;
        try {
            RpgDamageBridge.hurt(target,
                    RpgDamageBridge.indirectMagic(target, context.projectile(), context.attacker()), amount);
        } finally {
            applyingBonusDamage = false;
        }
        burst(target, sound, volume, pitch);
    }

    private void riftEffect(LivingEntity target, int effectType, float scale, int lifetimeTicks) {
        RiftWeaponParticleEffects.play(target, effectType, scale);
    }

    private boolean isBossOrElite(LivingEntity target) {
        if (isBossLike(target)) {
            return true;
        }
        return RPGSystemAPI.getMonsterAPI()
                .map(api -> api.getRarity(target))
                .map(rarity -> rarity.ordinal() >= Rarity.EPIC.ordinal())
                .orElse(false);
    }

    private boolean isBossLike(LivingEntity target) {
        EntityType<?> type = target.getType();
        return target instanceof EnderDragon
                || type == EntityTypes.WITHER
                || type == EntityTypes.WARDEN
                || target.getPersistentData().getBooleanOr(DungeonEventHandler.RIFT_GUARDIAN_TAG, false)
                || RiftGuardianCombatRules.isRiftGuardian(target);
    }

    private void burst(LivingEntity target, SoundEvent sound, float volume, float pitch) {
        if (!(target.level() instanceof ServerLevel level)) {
            return;
        }
        level.playSound(null, target.getX(), target.getY(), target.getZ(), sound, SoundSource.PLAYERS, volume, pitch);
    }

    private record AttackContext(Player attacker, Projectile projectile, ItemStack weapon,
                                 RiftHunterBowHelper.Variant variant, boolean fullDraw, boolean pesticideAmmo) {
    }
}
