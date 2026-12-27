package com.yichede.yichederrpg.equipment;

import com.yichede.yichederrpg.dungeon.DungeonEventHandler;
import com.yichede.yichederrpg.dungeon.RiftGuardianCombatRules;
import com.yichede.yichederrpg.accessory.EquippedWeaponHelper;
import com.yichede.yichederrpg.entity.RiftWeaponEffectEntity;
import com.yichede.yichederrpg.event.ItemDurabilityHandler;
import com.yichede.yichederrpg.registry.ModDataComponents;
import com.yichede.yichederrpg.platform.RpgItemDataBridge;
import com.yichede.yichederrpg.skill.FrozenMobHandler;
import com.yichede.yichederrpg.skill.SpellControlHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.item.CrossbowItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TridentItem;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;

public class RiftGuardianWeaponEffectHandler {
    private static final String BLOODTRACE_STACKS_TAG = "yichederrpg:bloodtrace_stacks";
    private static final String NIGHTCROW_COUNTER_UNTIL_TAG = "yichederrpg:nightcrow_counter_until";
    private static final String SOULBREAKER_COOLDOWN_TAG = "yichederrpg:soulbreaker_cooldown";
    private static final long NIGHTCROW_COUNTER_TICKS = 100L;
    private static final long SOULBREAKER_COOLDOWN_TICKS = 60L;

    private boolean applyingAreaDamage;

    @SubscribeEvent(priority = EventPriority.LOW)
    public void onIncomingDamage(LivingIncomingDamageEvent event) {
        if (event.getEntity().level().isClientSide()) {
            return;
        }
        handleNightcrowEvasion(event);
        if (event.getAmount() <= 0.0F) {
            return;
        }

        AttackContext context = resolveContext(event.getSource());
        if (context == null) {
            return;
        }

        String weaponId = getWeaponId(context.weapon());
        if (weaponId.isBlank()) {
            return;
        }

        float amount = event.getAmount();
        boolean ranged = context.ranged();
        LivingEntity target = event.getEntity();
        boolean magic = isMagicDamage(event.getSource());

        switch (weaponId) {
            case RiftGuardianWeaponHelper.RIFT_JUDICATOR -> {
                if (!ranged && context.attacker().getRandom().nextDouble() < 0.20) {
                    event.setAmount(amount * 1.80F);
                    riftEffect(target, RiftWeaponEffectEntity.RIFT_JUDICATOR, 1.05F, 18);
                    burst(target, SoundEvents.ENCHANTMENT_TABLE_USE, 0.7F, 1.25F);
                }
            }
            case RiftGuardianWeaponHelper.VOID_FAULT_AXE -> {
                if (!ranged && target.getHealth() > target.getMaxHealth() * 0.5F) {
                    event.setAmount(amount * 1.12F);
                    riftEffect(target, RiftWeaponEffectEntity.VOID_FAULT, 0.85F, 16);
                }
            }
            case RiftGuardianWeaponHelper.STARFALL_HUNTER_BOW -> {
                if (ranged && context.attacker().getRandom().nextDouble() < 0.25) {
                    event.setAmount(amount * 1.60F);
                    riftEffect(target, RiftWeaponEffectEntity.STARFALL, 1.05F, 18);
                    burst(target, SoundEvents.ARROW_HIT_PLAYER, 0.5F, 1.6F);
                }
            }
            case RiftGuardianWeaponHelper.RIFT_JUDGMENT_CROSSBOW -> {
                if (ranged && isBossLike(target)) {
                    event.setAmount(amount * 1.10F);
                    riftEffect(target, RiftWeaponEffectEntity.JUDGMENT, 0.95F, 18);
                    burst(target, SoundEvents.CROSSBOW_HIT, 0.7F, 0.9F);
                }
            }
            case RiftGuardianWeaponHelper.GATEBREAKER_MACE -> {
                if (!ranged && context.attacker().fallDistance > 1.5F) {
                    event.setAmount(amount * 1.30F);
                    riftEffect(target, RiftWeaponEffectEntity.GATEBREAKER, 1.25F, 22);
                    burst(target, SoundEvents.MACE_SMASH_GROUND, 0.8F, 1.0F);
                }
            }
            case RiftGuardianWeaponHelper.SHADOWSTEP_DAGGER -> {
                if (!ranged && !magic && isBackstab(context.attacker(), target)) {
                    event.setAmount(amount * 1.35F);
                    context.attacker().addEffect(new MobEffectInstance(MobEffects.SPEED, 60, 0, false, false));
                    riftEffect(target, RiftWeaponEffectEntity.SHADOWSTEP, 0.85F, 16);
                    burst(target, SoundEvents.PLAYER_ATTACK_SWEEP, 0.55F, 1.55F);
                }
            }
            case RiftGuardianWeaponHelper.VENOMFANG_DAGGER -> {
                if (!ranged && !magic) {
                    if (target.hasEffect(MobEffects.POISON)) {
                        event.setAmount(amount * 1.18F);
                        riftEffect(target, RiftWeaponEffectEntity.VENOMFANG, 0.75F, 14);
                    }
                    if (context.attacker().getRandom().nextDouble() < 0.32D) {
                        target.addEffect(new MobEffectInstance(MobEffects.POISON, 120, 1), context.attacker());
                        riftEffect(target, RiftWeaponEffectEntity.VENOMFANG, 0.95F, 18);
                        burst(target, SoundEvents.SPIDER_HURT, 0.5F, 1.35F);
                    }
                }
            }
            case RiftGuardianWeaponHelper.BLOODTRACE_DUALBLADE -> {
                if (!ranged && !magic) {
                    int stacks = target.getPersistentData().getIntOr(BLOODTRACE_STACKS_TAG, 0);
                    if (stacks >= 3) {
                        target.getPersistentData().remove(BLOODTRACE_STACKS_TAG);
                        event.setAmount(amount * 1.45F);
                        riftEffect(target, RiftWeaponEffectEntity.BLOODTRACE_BURST, 1.0F, 18);
                        burst(target, SoundEvents.PLAYER_ATTACK_CRIT, 0.7F, 0.85F);
                    } else {
                        target.getPersistentData().putInt(BLOODTRACE_STACKS_TAG, stacks + 1);
                        riftEffect(target, RiftWeaponEffectEntity.BLOODTRACE_MARK, 0.58F, 12);
                        bleedMark(target);
                    }
                }
            }
            case RiftGuardianWeaponHelper.NIGHTCROW_DAGGER -> {
                if (!ranged && !magic && consumeNightcrowCounter(context.attacker())) {
                    event.setAmount(amount * 1.65F);
                    riftEffect(target, RiftWeaponEffectEntity.NIGHTCROW_COUNTER, 0.95F, 16);
                    burst(target, SoundEvents.PHANTOM_FLAP, 0.65F, 1.45F);
                }
            }
            case RiftGuardianWeaponHelper.SOULBREAKER_STILETTO -> {
                if (!ranged && !magic && isBossLike(target) && triggerSoulbreaker(context.attacker())) {
                    event.setAmount(amount * 1.25F);
                    riftEffect(target, RiftWeaponEffectEntity.SOULBREAKER, 1.0F, 18);
                    burst(target, SoundEvents.SOUL_ESCAPE.value(), 0.7F, 1.1F);
                }
            }
            case RiftGuardianWeaponHelper.PHANTOM_FANG_DAGGER -> {
                if (!ranged && !magic) {
                    double chance = isBackstab(context.attacker(), target) ? 0.36D : 0.22D;
                    if (context.attacker().getRandom().nextDouble() < chance) {
                        event.setAmount(amount * 1.35F);
                        riftEffect(target, RiftWeaponEffectEntity.PHANTOM_FANG, 0.9F, 16);
                        burst(target, SoundEvents.ENDERMAN_TELEPORT, 0.45F, 1.75F);
                    }
                }
            }
            case RiftGuardianWeaponHelper.APPRENTICE_STAFF -> {
                if (magic) {
                    event.setAmount(amount * 1.08F);
                    riftEffect(target, RiftWeaponEffectEntity.APPRENTICE, 0.62F, 12);
                    burst(target, SoundEvents.ENCHANTMENT_TABLE_USE, 0.35F, 1.35F);
                }
            }
            case RiftGuardianWeaponHelper.PYROCORE_STAFF -> {
                if (magic) {
                    event.setAmount(target.isOnFire() ? amount * 1.18F : amount * 1.12F);
                    target.setRemainingFireTicks(Math.max(target.getRemainingFireTicks(), 100));
                    riftEffect(target, RiftWeaponEffectEntity.PYROCORE, 0.82F, 16);
                    burst(target, SoundEvents.BLAZE_SHOOT.value(), 0.55F, 1.15F);
                }
            }
            case RiftGuardianWeaponHelper.THUNDERCALL_STAFF -> {
                if (magic) {
                    event.setAmount(amount * 1.15F);
                    if (context.attacker().getRandom().nextDouble() < 0.24D) {
                        riftEffect(target, RiftWeaponEffectEntity.THUNDERCALL, 1.05F, 18);
                        visualLightning(target);
                        event.setAmount(amount * 1.30F);
                    } else {
                        riftEffect(target, RiftWeaponEffectEntity.THUNDERCALL, 0.75F, 14);
                        burst(target, SoundEvents.LIGHTNING_BOLT_IMPACT, 0.45F, 1.55F);
                    }
                }
            }
            case RiftGuardianWeaponHelper.FROSTSTAR_STAFF -> {
                if (magic) {
                    event.setAmount(amount * 1.10F);
                    target.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 80, 1), context.attacker());
                    riftEffect(target, RiftWeaponEffectEntity.FROSTSTAR, 0.85F, 16);
                    if (context.attacker().getRandom().nextDouble() < 0.16D) {
                        if (!FrozenMobHandler.applyFreeze(target, 60) && target.level() instanceof ServerLevel level) {
                            FrozenMobHandler.renderControlImmuneIce(level, target);
                        }
                    } else {
                        burst(target, SoundEvents.PLAYER_HURT_FREEZE, 0.45F, 1.55F);
                    }
                }
            }
            case RiftGuardianWeaponHelper.TEMPEST_STAFF -> {
                if (magic) {
                    event.setAmount(amount * 1.08F);
                    if (!SpellControlHelper.isControlImmune(target)) {
                        target.setDeltaMovement(target.getDeltaMovement().add(0.0D, 0.34D, 0.0D));
                        target.syncVelocity = true;
                    }
                    riftEffect(target, RiftWeaponEffectEntity.TEMPEST, 0.82F, 18);
                    burst(target, SoundEvents.ELYTRA_FLYING, 0.35F, 1.75F);
                }
            }
            case RiftGuardianWeaponHelper.ASTRAL_STAFF -> {
                if (magic) {
                    if (context.attacker().getRandom().nextDouble() < 0.25D) {
                        event.setAmount(amount * 1.35F);
                        riftEffect(target, RiftWeaponEffectEntity.ASTRAL, 1.0F, 18);
                        burst(target, SoundEvents.BEACON_POWER_SELECT, 0.65F, 1.45F);
                    } else {
                        event.setAmount(amount * 1.10F);
                        riftEffect(target, RiftWeaponEffectEntity.ASTRAL, 0.62F, 12);
                    }
                }
            }
            default -> {
                // Other dedicated weapon effects are handled after damage is applied.
            }
        }
    }

    @SubscribeEvent
    public void onDamagePost(LivingDamageEvent.Post event) {
        if (applyingAreaDamage || event.getEntity().level().isClientSide()) {
            return;
        }
        AttackContext context = resolveContext(event.getSource());
        if (context == null) {
            return;
        }
        String weaponId = getWeaponId(context.weapon());
        if (!RiftGuardianWeaponHelper.ABYSS_ECHO_TRIDENT.equals(weaponId) || context.ranged()) {
            return;
        }

        LivingEntity target = event.getEntity();
        float damage = event.getHealthDamage();
        if (damage <= 0) {
            return;
        }
        applyTridentSplash(context.attacker(), target, damage * 0.35F);
    }

    private AttackContext resolveContext(DamageSource source) {
        if (!(source.getEntity() instanceof Player player)) {
            return null;
        }
        boolean ranged = source.getDirectEntity() instanceof Projectile;
        ItemStack weapon = findWeapon(player, ranged);
        if (weapon.isEmpty() || ItemDurabilityHandler.isBroken(weapon) || !EquipmentSetHelper.canUse(player, weapon)) {
            return null;
        }
        return new AttackContext(player, weapon, ranged);
    }

    private ItemStack findWeapon(Player player, boolean ranged) {
        ItemStack equipped = EquippedWeaponHelper.getEquippedWeapon(player);
        if (isUsableDedicatedWeapon(equipped, ranged)) {
            return equipped;
        }
        ItemStack main = player.getMainHandItem();
        if (isUsableDedicatedWeapon(main, ranged)) {
            return main;
        }
        ItemStack offhand = player.getOffhandItem();
        if (isUsableDedicatedWeapon(offhand, ranged)) {
            return offhand;
        }
        return ItemStack.EMPTY;
    }

    private boolean isUsableDedicatedWeapon(ItemStack stack, boolean ranged) {
        if (stack.isEmpty() || getWeaponId(stack).isBlank()) {
            return false;
        }
        if (!ranged) {
            return true;
        }
        return stack.getItem() instanceof BowItem
                || stack.getItem() instanceof CrossbowItem
                || stack.getItem() instanceof TridentItem;
    }

    private String getWeaponId(ItemStack stack) {
        return RpgItemDataBridge.getOrDefault(stack, ModDataComponents.RIFT_GUARDIAN_WEAPON_ID, "");
    }

    private void handleNightcrowEvasion(LivingIncomingDamageEvent event) {
        if (!(event.getEntity() instanceof Player defender) || defender.isCreative() || defender.isSpectator()) {
            return;
        }
        ItemStack weapon = findHeldWeapon(defender, RiftGuardianWeaponHelper.NIGHTCROW_DAGGER);
        if (weapon.isEmpty() || ItemDurabilityHandler.isBroken(weapon) || !EquipmentSetHelper.canUse(defender, weapon)) {
            return;
        }
        if (defender.getRandom().nextDouble() >= 0.14D) {
            return;
        }
        long now = defender.level().getGameTime();
        defender.getPersistentData().putLong(NIGHTCROW_COUNTER_UNTIL_TAG, now + NIGHTCROW_COUNTER_TICKS);
        event.setAmount(0.0F);
        riftEffect(defender, RiftWeaponEffectEntity.NIGHTCROW_EVADE, 0.9F, 16);
        burst(defender, SoundEvents.PHANTOM_FLAP, 0.5F, 1.8F);
    }

    private ItemStack findHeldWeapon(Player player, String id) {
        ItemStack equipped = EquippedWeaponHelper.getEquippedWeapon(player);
        if (id.equals(getWeaponId(equipped))) {
            return equipped;
        }
        ItemStack main = player.getMainHandItem();
        if (id.equals(getWeaponId(main))) {
            return main;
        }
        ItemStack offhand = player.getOffhandItem();
        return id.equals(getWeaponId(offhand)) ? offhand : ItemStack.EMPTY;
    }

    private boolean consumeNightcrowCounter(Player attacker) {
        long now = attacker.level().getGameTime();
        long until = attacker.getPersistentData().getLongOr(NIGHTCROW_COUNTER_UNTIL_TAG, 0L);
        if (until < now) {
            return false;
        }
        attacker.getPersistentData().remove(NIGHTCROW_COUNTER_UNTIL_TAG);
        return true;
    }

    private boolean triggerSoulbreaker(Player attacker) {
        long now = attacker.level().getGameTime();
        long until = attacker.getPersistentData().getLongOr(SOULBREAKER_COOLDOWN_TAG, 0L);
        if (until > now) {
            return false;
        }
        attacker.getPersistentData().putLong(SOULBREAKER_COOLDOWN_TAG, now + SOULBREAKER_COOLDOWN_TICKS);
        return true;
    }

    private boolean isMagicDamage(DamageSource source) {
        return source.is(DamageTypes.MAGIC)
                || source.is(DamageTypes.INDIRECT_MAGIC)
                || source.is(DamageTypes.DRAGON_BREATH)
                || source.is(DamageTypes.SONIC_BOOM);
    }

    private boolean isBackstab(Player attacker, LivingEntity target) {
        Vec3 fromTargetToAttacker = attacker.position().subtract(target.position());
        if (fromTargetToAttacker.horizontalDistanceSqr() < 0.0001D) {
            return false;
        }
        Vec3 attackerDirection = new Vec3(fromTargetToAttacker.x, 0.0D, fromTargetToAttacker.z).normalize();
        Vec3 targetLook = new Vec3(target.getLookAngle().x, 0.0D, target.getLookAngle().z);
        if (targetLook.lengthSqr() < 0.0001D) {
            return false;
        }
        return targetLook.normalize().dot(attackerDirection) < -0.45D;
    }

    private void bleedMark(LivingEntity target) {
        RiftWeaponParticleEffects.play(target, RiftWeaponEffectEntity.BLOODTRACE_MARK, 0.52F);
    }

    private void visualLightning(LivingEntity target) {
        if (!(target.level() instanceof ServerLevel level)) {
            return;
        }
        LightningBolt lightning = EntityTypes.LIGHTNING_BOLT.create(level, null,
                target.blockPosition(), EntitySpawnReason.TRIGGERED, true, false);
        if (lightning != null) {
            lightning.setVisualOnly(true);
            lightning.setPos(target.getX(), target.getY(), target.getZ());
            level.addFreshEntity(lightning);
        }
    }

    private boolean isBossLike(LivingEntity target) {
        var type = target.getType();
        return target instanceof EnderDragon
                || type == EntityTypes.WITHER
                || type == EntityTypes.WARDEN
                || target.getPersistentData().getBooleanOr(DungeonEventHandler.RIFT_GUARDIAN_TAG, false)
                || RiftGuardianCombatRules.isRiftGuardian(target);
    }

    private void applyTridentSplash(Player attacker, LivingEntity target, float damage) {
        if (!(target.level() instanceof ServerLevel level)) {
            return;
        }
        riftEffect(target, RiftWeaponEffectEntity.ABYSS_ECHO, 1.15F, 20);
        applyingAreaDamage = true;
        try {
            for (LivingEntity nearby : level.getEntitiesOfClass(LivingEntity.class, target.getBoundingBox().inflate(3.0))) {
                if (nearby == attacker || nearby == target || !nearby.isAlive() || nearby instanceof Player) {
                    continue;
                }
                nearby.hurt(attacker.damageSources().playerAttack(attacker), damage);
            }
        } finally {
            applyingAreaDamage = false;
        }
        level.playSound(null, target.getX(), target.getY(), target.getZ(),
                SoundEvents.TRIDENT_THUNDER.value(), SoundSource.PLAYERS, 0.7F, 1.2F);
    }

    private void riftEffect(LivingEntity target, int effectType, float scale, int lifetimeTicks) {
        RiftWeaponParticleEffects.play(target, effectType, scale);
    }

    private void burst(LivingEntity target, net.minecraft.sounds.SoundEvent sound, float volume, float pitch) {
        if (!(target.level() instanceof ServerLevel level)) {
            return;
        }
        level.playSound(null, target.getX(), target.getY(), target.getZ(), sound, SoundSource.PLAYERS, volume, pitch);
    }

    private record AttackContext(Player attacker, ItemStack weapon, boolean ranged) {
    }
}
