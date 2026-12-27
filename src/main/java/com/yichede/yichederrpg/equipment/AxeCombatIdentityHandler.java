package com.yichede.yichederrpg.equipment;

import com.yichede.yichederrpg.api.RPGSystemAPI;
import com.yichede.yichederrpg.api.Rarity;
import com.yichede.yichederrpg.api.equipment.EquipmentType;
import com.yichede.yichederrpg.api.equipment.IEquipmentAPI;
import com.yichede.yichederrpg.accessory.EquippedWeaponHelper;
import com.yichede.yichederrpg.platform.RpgDamageBridge;
import com.yichede.yichederrpg.platform.RpgItemDataBridge;
import com.yichede.yichederrpg.registry.ModDataComponents;
import com.yichede.yichederrpg.skill.SkillVisualEffects;
import net.minecraft.core.component.DataComponents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.entity.boss.enderdragon.EnderDragonPart;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.player.AttackEntityEvent;

import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** Gives fully cooled axe basic attacks a breaker identity distinct from sword sweeping. */
public final class AxeCombatIdentityHandler {
    private static final float CHARGED_THRESHOLD = 0.90F;
    private static final float CHARGED_DAMAGE_MULTIPLIER = 1.15F;
    private static final float COLLAPSE_DAMAGE_MULTIPLIER = 1.12F;
    private static final float CLEAVE_DAMAGE_RATIO = 0.35F;
    private static final int COLLAPSE_DURATION_TICKS = 80;
    private static final int IMBALANCE_DURATION_TICKS = 100;
    private static final int SHIELD_DISABLE_TICKS = 60;
    private static final String IMBALANCE_STACKS_TAG = "yichederrpg:axe_imbalance_stacks";
    private static final String IMBALANCE_EXPIRE_TAG = "yichederrpg:axe_imbalance_expire";
    private static final String COLLAPSE_UNTIL_TAG = "yichederrpg:axe_collapse_until";
    private static final ThreadLocal<Integer> CLEAVE_DEPTH = ThreadLocal.withInitial(() -> 0);

    private final IEquipmentAPI equipmentApi;
    private final Map<UUID, PendingAttack> pendingAttacks = new HashMap<>();

    public AxeCombatIdentityHandler(IEquipmentAPI equipmentApi) {
        this.equipmentApi = equipmentApi;
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public void onAttackEntity(AttackEntityEvent event) {
        Player attacker = event.getEntity();
        if (attacker.level().isClientSide() || event.isCanceled()) {
            return;
        }
        LivingEntity target = livingTarget(event.getTarget());
        ItemStack weapon = EquippedWeaponHelper.getPrimaryWeapon(attacker);
        if (target == null || !isUsableAxe(attacker, weapon)) {
            pendingAttacks.remove(attacker.getUUID());
            return;
        }

        boolean charged = attacker.getAttackStrengthScale(0.5F) >= CHARGED_THRESHOLD;
        int refineLevel = RpgItemDataBridge.getOrDefault(weapon, ModDataComponents.REFINE_LEVEL, 0);
        pendingAttacks.put(attacker.getUUID(), new PendingAttack(
                target.getUUID(), attacker.level().getGameTime(), charged, refineLevel));
    }

    @SubscribeEvent(priority = EventPriority.LOW)
    public void onIncomingDamage(LivingIncomingDamageEvent event) {
        if (isApplyingCleave() || !(event.getSource().getEntity() instanceof Player attacker)
                || event.getSource().getDirectEntity() != attacker) {
            return;
        }
        PendingAttack pending = matchingPending(attacker, event.getEntity());
        if (pending == null) {
            return;
        }

        float multiplier = pending.charged() ? CHARGED_DAMAGE_MULTIPLIER : 1.0F;
        if (event.getEntity().getPersistentData().getLongOr(COLLAPSE_UNTIL_TAG, 0L) > attacker.level().getGameTime()) {
            multiplier *= COLLAPSE_DAMAGE_MULTIPLIER;
        }
        if (multiplier > 1.0F) {
            event.setAmount(event.getAmount() * multiplier);
        }
    }

    @SubscribeEvent(priority = EventPriority.LOW)
    public void onDamagePost(LivingDamageEvent.Post event) {
        if (isApplyingCleave() || !(event.getSource().getEntity() instanceof Player attacker)
                || event.getSource().getDirectEntity() != attacker) {
            return;
        }
        PendingAttack pending = matchingPending(attacker, event.getEntity());
        pendingAttacks.remove(attacker.getUUID());
        if (pending == null || !pending.charged() || event.getHealthDamage() <= 0.0F) {
            return;
        }

        LivingEntity target = event.getEntity();
        renderChargedImpact(attacker, target);
        disableBlocking(target);
        if (isEliteOrBoss(target)) {
            addImbalance(attacker, target, pending.refineLevel());
        } else {
            staggerOrdinaryTarget(attacker, target, event.getHealthDamage());
        }
        applyDirectionalCleave(attacker, target, event.getHealthDamage());
    }

    private PendingAttack matchingPending(Player attacker, LivingEntity target) {
        PendingAttack pending = pendingAttacks.get(attacker.getUUID());
        if (pending == null || !pending.targetId().equals(target.getUUID())
                || attacker.level().getGameTime() - pending.createdTick() > 2L) {
            return null;
        }
        ItemStack weapon = EquippedWeaponHelper.getPrimaryWeapon(attacker);
        return isUsableAxe(attacker, weapon) ? pending : null;
    }

    private boolean isUsableAxe(Player attacker, ItemStack weapon) {
        return !weapon.isEmpty()
                && equipmentApi.getEquipmentType(weapon) == EquipmentType.AXE
                && EquipmentSetHelper.canUse(attacker, weapon);
    }

    private static LivingEntity livingTarget(Entity entity) {
        if (entity instanceof EnderDragonPart part) {
            return part.parentMob;
        }
        return entity instanceof LivingEntity living ? living : null;
    }

    private static void staggerOrdinaryTarget(Player attacker, LivingEntity target, float damage) {
        if (target instanceof Mob mob) {
            mob.getNavigation().stop();
        }
        target.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 12, 2, false, false), attacker);
        double dx = target.getX() - attacker.getX();
        double dz = target.getZ() - attacker.getZ();
        target.knockback(0.55D, dx, dz, attacker.damageSources().playerAttack(attacker), damage);
    }

    private static void disableBlocking(LivingEntity target) {
        if (!(target instanceof Player defender) || !defender.isUsingItem()
                || !defender.getUseItem().has(DataComponents.BLOCKS_ATTACKS)) {
            return;
        }
        ItemStack blockingItem = defender.getUseItem().copy();
        defender.stopUsingItem();
        if (!blockingItem.isEmpty()) {
            defender.getCooldowns().addCooldown(blockingItem, SHIELD_DISABLE_TICKS);
        }
    }

    private static void addImbalance(Player attacker, LivingEntity target, int refineLevel) {
        long now = attacker.level().getGameTime();
        if (target.getPersistentData().getLongOr(IMBALANCE_EXPIRE_TAG, 0L) <= now) {
            target.getPersistentData().putInt(IMBALANCE_STACKS_TAG, 0);
        }
        int requiredStacks = refineLevel >= 15 ? 2 : 3;
        int stacks = target.getPersistentData().getIntOr(IMBALANCE_STACKS_TAG, 0) + 1;
        target.getPersistentData().putLong(IMBALANCE_EXPIRE_TAG, now + IMBALANCE_DURATION_TICKS);
        if (stacks < requiredStacks) {
            target.getPersistentData().putInt(IMBALANCE_STACKS_TAG, stacks);
            return;
        }

        target.getPersistentData().putInt(IMBALANCE_STACKS_TAG, 0);
        target.getPersistentData().putLong(COLLAPSE_UNTIL_TAG, now + COLLAPSE_DURATION_TICKS);
        if (target.level() instanceof ServerLevel level) {
            Vec3 center = target.position().add(0.0D, target.getBbHeight() * 0.5D, 0.0D);
            SkillVisualEffects.play(level, SkillVisualEffects.ARMOR_BREAK, center,
                    Math.max(1.2D, target.getBbWidth() + 0.8D));
            level.playSound(null, center.x, center.y, center.z,
                    SoundEvents.ANVIL_LAND, SoundSource.PLAYERS, 0.75F, 0.72F);
        }
    }

    private void applyDirectionalCleave(Player attacker, LivingEntity primary, float primaryDamage) {
        if (!(attacker.level() instanceof ServerLevel level)) {
            return;
        }
        Vec3 forward = primary.position().subtract(attacker.position());
        forward = new Vec3(forward.x, 0.0D, forward.z);
        if (forward.lengthSqr() < 0.0001D) {
            return;
        }
        forward = forward.normalize();
        Vec3 origin = primary.position();
        Vec3 end = origin.add(forward.scale(4.0D));
        AABB search = primary.getBoundingBox().expandTowards(forward.scale(4.0D)).inflate(1.4D, 1.5D, 1.4D);
        Vec3 direction = forward;
        List<LivingEntity> targets = level.getEntitiesOfClass(LivingEntity.class, search,
                        entity -> isCleaveTarget(attacker, primary, entity, origin, direction))
                .stream()
                .sorted(Comparator.comparingDouble(entity -> entity.distanceToSqr(primary)))
                .limit(2)
                .toList();
        if (targets.isEmpty()) {
            return;
        }

        CLEAVE_DEPTH.set(CLEAVE_DEPTH.get() + 1);
        try {
            for (LivingEntity target : targets) {
                RpgDamageBridge.hurt(target, RpgDamageBridge.playerAttack(attacker),
                        Math.max(1.0F, primaryDamage * CLEAVE_DAMAGE_RATIO));
                SkillVisualEffects.play(level, SkillVisualEffects.GROUND_CLEAVE_IMPACT,
                        target.position().add(0.0D, target.getBbHeight() * 0.45D, 0.0D),
                        Math.max(0.8D, target.getBbWidth() + 0.35D));
            }
        } finally {
            CLEAVE_DEPTH.set(Math.max(0, CLEAVE_DEPTH.get() - 1));
        }
        SkillVisualEffects.playLine(level, SkillVisualEffects.WARRIOR_LINE,
                origin.add(0.0D, 0.75D, 0.0D), end.add(0.0D, 0.75D, 0.0D), 0.9D);
    }

    private static boolean isCleaveTarget(Player attacker, LivingEntity primary, LivingEntity candidate,
                                          Vec3 origin, Vec3 forward) {
        if (candidate == primary || candidate == attacker || !candidate.isAlive()
                || candidate instanceof Player || attacker.isAlliedTo(candidate) || !isHostile(candidate)) {
            return false;
        }
        Vec3 offset = candidate.position().subtract(origin);
        Vec3 horizontal = new Vec3(offset.x, 0.0D, offset.z);
        double forwardDistance = horizontal.dot(forward);
        if (forwardDistance <= 0.15D || forwardDistance > 4.25D) {
            return false;
        }
        double lateralSqr = Math.max(0.0D, horizontal.lengthSqr() - forwardDistance * forwardDistance);
        return lateralSqr <= 1.65D * 1.65D;
    }

    private static boolean isHostile(LivingEntity target) {
        return target.getType().getCategory() == MobCategory.MONSTER
                || RPGSystemAPI.getMonsterAPI()
                        .map(api -> api.isRPGMonster(target) || api.isBoss(target))
                        .orElse(false);
    }

    private static boolean isEliteOrBoss(LivingEntity target) {
        if (target instanceof EnderDragon || target.getType() == EntityTypes.WITHER
                || target.getType() == EntityTypes.WARDEN) {
            return true;
        }
        return RPGSystemAPI.getMonsterAPI()
                .map(api -> api.isBoss(target) || (api.isRPGMonster(target)
                        && api.getRarity(target).ordinal() >= Rarity.EPIC.ordinal()))
                .orElse(false);
    }

    private static void renderChargedImpact(Player attacker, LivingEntity target) {
        if (!(target.level() instanceof ServerLevel level)) {
            return;
        }
        Vec3 center = target.position().add(0.0D, target.getBbHeight() * 0.48D, 0.0D);
        SkillVisualEffects.play(level, SkillVisualEffects.TITAN_BREAKER, center,
                Math.max(1.0D, target.getBbWidth() + 0.55D));
        level.playSound(null, center.x, center.y, center.z,
                SoundEvents.PLAYER_ATTACK_STRONG, SoundSource.PLAYERS, 0.85F, 0.78F);
    }

    public static boolean isApplyingCleave() {
        return CLEAVE_DEPTH.get() > 0;
    }

    private record PendingAttack(UUID targetId, long createdTick, boolean charged, int refineLevel) {
    }
}
