package com.yichede.yichederrpg.equipment;

import com.yichede.yichederrpg.api.equipment.AffixInstance;
import com.yichede.yichederrpg.accessory.EquippedWeaponHelper;
import com.yichede.yichederrpg.event.ItemDurabilityHandler;
import com.yichede.yichederrpg.platform.RpgDamageBridge;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.entity.projectile.arrow.Arrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;

import java.util.ArrayList;
import java.util.List;

@SuppressWarnings("nullness")
public class EquipmentAffixEffectHandler {

    private static final String BLOOD_DRAIN = "yichederrpg:blood_drain";
    private static final String STORM_STRIKE = "yichederrpg:storm_strike";
    private static final String SOOTHING_GUARD = "yichederrpg:soothing_guard";
    private static final String BOW_VOLLEY = "yichederrpg:bow_volley";
    private static final String MULTISHOT_TAG = "yichederrpg:multishot_affix";
    private static final EquipmentSlot[] ARMOR_SLOTS = {
            EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET
    };
    private static final String STORM_WRATH = "yichederrpg:storm_wrath";
    private static final String SOOTHING_GUARD_PLUS = "yichederrpg:soothing_guard_plus";
    private static final String BOW_HAILSTORM = "yichederrpg:bow_hailstorm";
    private static final String ARCANE_LEECH = "yichederrpg:arcane_leech";

    private final EquipmentAPIImpl equipmentAPI;

    public EquipmentAffixEffectHandler(EquipmentAPIImpl equipmentAPI) {
        this.equipmentAPI = equipmentAPI;
    }

    @SubscribeEvent
    public void onLivingDamagePost(LivingDamageEvent.Post event) {
        if (event.getEntity().level().isClientSide()) {
            return;
        }

        handleEntityAttack(event);
        handlePlayerDefense(event);
    }

    private void handleEntityAttack(LivingDamageEvent.Post event) {
        DamageSource source = event.getSource();
        Entity attackerEntity = source.getEntity();
        if (!(attackerEntity instanceof LivingEntity attacker)) {
            return;
        }
        if (attacker.level().isClientSide()) {
            return;
        }

        ItemStack weapon = attacker instanceof Player player ? EquippedWeaponHelper.getPrimaryWeapon(player) : attacker.getMainHandItem();
        if (weapon.isEmpty()) {
            return;
        }
        if (ItemDurabilityHandler.isBroken(weapon)) {
            return;
        }

        List<AffixInstance> affixes = equipmentAPI.getAffixes(weapon);
        if (affixes.isEmpty()) {
            return;
        }

        LivingEntity target = event.getEntity();
        double damage = event.getHealthDamage();
        RandomSource random = attacker.getRandom();

        for (AffixInstance inst : affixes) {
            String affixId = inst.affixId();
            double value = inst.effectiveValue();
            if (BLOOD_DRAIN.equals(affixId)) {
                applyLifeSteal(attacker, damage, value);
            } else if (ARCANE_LEECH.equals(affixId)) {
                if (random.nextDouble() < value) {
                    applyLifeSteal(attacker, damage, 0.35);
                }
            } else if (STORM_STRIKE.equals(affixId) || STORM_WRATH.equals(affixId)) {
                applyStormEffect(attacker, target, value, random);
            } else if ((BOW_VOLLEY.equals(affixId) || BOW_HAILSTORM.equals(affixId)) &&
                    source.getDirectEntity() instanceof AbstractArrow arrow) {
                if (arrow.getPersistentData().getBooleanOr(MULTISHOT_TAG, false)) {
                    continue;
                }
                if (random.nextDouble() < value) {
                    int shots = BOW_HAILSTORM.equals(affixId) ? 2 : 1;
                    for (int i = 0; i < shots; i++) {
                        spawnExtraArrow(attacker, target, damage, arrow);
                    }
                }
            }
        }
    }

    private void handlePlayerDefense(LivingDamageEvent.Post event) {
        Entity defenderEntity = event.getEntity();
        if (!(defenderEntity instanceof Player defender)) {
            return;
        }
        if (defender.level().isClientSide()) {
            return;
        }

        List<AffixInstance> armorAffixes = collectArmorAffixes(defender);
        if (armorAffixes.isEmpty()) {
            return;
        }

        RandomSource random = defender.getRandom();
        double damage = event.getHealthDamage();
        for (AffixInstance inst : armorAffixes) {
            double value = inst.effectiveValue();
            if (SOOTHING_GUARD.equals(inst.affixId())) {
                applySoothingGuard(defender, damage, value, random, false);
            } else if (SOOTHING_GUARD_PLUS.equals(inst.affixId())) {
                applySoothingGuard(defender, damage, value, random, true);
            }
        }
    }

    private void applyLifeSteal(LivingEntity entity, double damage, double ratio) {
        if (damage <= 0 || ratio <= 0) {
            return;
        }
        float healAmount = (float) (damage * ratio);
        RpgDamageBridge.heal(entity, healAmount);
    }

    private void applySoothingGuard(Player defender, double damage, double chance,
                                    RandomSource random, boolean radiant) {
        if (chance <= 0 || random.nextDouble() >= chance) {
            return;
        }
        float multiplier = radiant ? 0.45f : 0.25f;
        float heal = (float) (Math.max(1.0, damage * multiplier));
        RpgDamageBridge.heal(defender, heal);
        if (defender.level() instanceof ServerLevel serverLevel) {
            sendHealingParticles(serverLevel, defender);
            if (radiant) {
                serverLevel.playSound(null, defender.getX(), defender.getY(), defender.getZ(),
                        SoundEvents.PLAYER_LEVELUP,
                        SoundSource.PLAYERS, 0.5F, 1.3F);
            }
        }
    }

    private void applyStormEffect(LivingEntity player, LivingEntity target, double chance, RandomSource random) {
        if (chance <= 0 || target == null) {
            return;
        }
        if (random.nextDouble() >= chance) {
            return;
        }
        if (!(player.level() instanceof ServerLevel level)) {
            return;
        }
        if (random.nextBoolean()) {
            LightningBolt lightning = EntityTypes.LIGHTNING_BOLT.create(level, null,
                    target.blockPosition(), EntitySpawnReason.TRIGGERED, true, false);
            if (lightning != null) {
                lightning.setPos(target.getX(), target.getY(), target.getZ());
                level.addFreshEntity(lightning);
            }
        } else {
            Vec3 currentMotion = target.getDeltaMovement();
            target.setDeltaMovement(currentMotion.x * 0.25, currentMotion.y * 0.85, currentMotion.z * 0.25);
            level.sendParticles(ParticleTypes.SNOWFLAKE, target.getX(), target.getY() + 1.0,
                    target.getZ(), 10, 0.2, 0.5, 0.2, 0.03);
        }
    }

    private void spawnExtraArrow(LivingEntity shooter, LivingEntity target, double damage,
                                 AbstractArrow sourceArrow) {
        if (target == null || damage <= 0) {
            return;
        }
        if (!(shooter.level() instanceof ServerLevel level)) {
            return;
        }
        Arrow extra = new Arrow(EntityTypes.ARROW, level);
        extra.setOwner(shooter);
        extra.setCritArrow(sourceArrow.isCritArrow());
        extra.getPersistentData().putBoolean(MULTISHOT_TAG, true);
        Vec3 direction = target.position().subtract(shooter.position());
        double distance = Math.sqrt(direction.x * direction.x + direction.y * direction.y + direction.z * direction.z);
        if (distance == 0) {
            distance = 0.1;
        }
        Vec3 normalized = direction.scale(1.0 / distance);
        extra.shoot(normalized.x, normalized.y, normalized.z, 1.6f, 0.0f);
        extra.setBaseDamage(damage);
        level.addFreshEntity(extra);
    }

    private List<AffixInstance> collectArmorAffixes(Player player) {
        List<AffixInstance> result = new ArrayList<>();
        for (EquipmentSlot slot : ARMOR_SLOTS) {
            ItemStack stack = player.getItemBySlot(slot);
            if (stack.isEmpty()) {
                continue;
            }
            if (ItemDurabilityHandler.isBroken(stack)) {
                continue;
            }
            result.addAll(equipmentAPI.getAffixes(stack));
        }
        return result;
    }

    private void sendHealingParticles(ServerLevel level, Player player) {
        level.sendParticles(ParticleTypes.HEART, player.getX(), player.getY() + 1.0,
                player.getZ(), 5, 0.3, 0.5, 0.3, 0.02);
    }
}
