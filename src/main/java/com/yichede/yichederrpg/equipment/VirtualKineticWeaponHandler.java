package com.yichede.yichederrpg.equipment;

import com.mojang.datafixers.util.Either;
import com.yichede.yichederrpg.YiCheDeRPG;
import com.yichede.yichederrpg.accessory.EquippedWeaponHelper;
import com.yichede.yichederrpg.event.ItemDurabilityHandler;
import com.yichede.yichederrpg.network.packet.SyncVisibleWeaponPacket;
import com.yichede.yichederrpg.network.packet.SyncWeaponAttackVisualPacket;
import com.yichede.yichederrpg.network.packet.WeaponAttackVisualPacket;
import com.yichede.yichederrpg.platform.RpgNetworkBridge;
import net.minecraft.advancements.triggers.CriteriaTriggers;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.protocol.game.ClientboundSetEntityMotionPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.stats.Stats;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.boss.enderdragon.EnderDragonPart;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.AttackRange;
import net.minecraft.world.item.component.KineticWeapon;
import net.minecraft.world.item.component.PiercingWeapon;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@EventBusSubscriber(modid = YiCheDeRPG.MOD_ID)
public final class VirtualKineticWeaponHandler {
    private static final Map<UUID, UseState> ACTIVE = new HashMap<>();
    private static final int VISUAL_REFRESH_TICKS = 40;

    private VirtualKineticWeaponHandler() {
    }

    public static void start(ServerPlayer player) {
        ItemStack weapon = getUsableKineticWeapon(player);
        KineticWeapon kinetic = weapon.get(DataComponents.KINETIC_WEAPON);
        if (weapon.isEmpty() || kinetic == null) {
            stop(player);
            return;
        }

        long now = player.level().getGameTime();
        UseState state = ACTIVE.computeIfAbsent(player.getUUID(), ignored -> new UseState(now));
        state.refreshStartIfWeaponChanged(now, weapon);
        kinetic.makeSound(player);
        refreshVisual(player, state, false);
    }

    public static void stop(ServerPlayer player) {
        if (player == null) {
            return;
        }
        ACTIVE.remove(player.getUUID());
        RpgNetworkBridge.sendToTrackingAndSelf(
                player,
                new SyncWeaponAttackVisualPacket(player.getUUID(), 0, false));
    }

    public static boolean isUsing(ServerPlayer player) {
        return player != null && ACTIVE.containsKey(player.getUUID());
    }

    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }
        UseState state = ACTIVE.get(player.getUUID());
        if (state == null) {
            return;
        }

        ItemStack weapon = getUsableKineticWeapon(player);
        KineticWeapon kinetic = weapon.get(DataComponents.KINETIC_WEAPON);
        if (weapon.isEmpty() || kinetic == null || player.isUsingItem() || player.isSpectator() || !player.isAlive()) {
            stop(player);
            return;
        }

        long now = player.level().getGameTime();
        state.refreshStartIfWeaponChanged(now, weapon);
        int usedTicks = (int) Math.max(0L, now - state.startGameTime);
        if (usedTicks >= weapon.getUseDuration(player)) {
            stop(player);
            return;
        }

        damageEntities(player, weapon, kinetic, state, usedTicks);
        if (now - state.lastVisualSyncGameTime >= VISUAL_REFRESH_TICKS) {
            refreshVisual(player, state, false);
        }
    }

    @SubscribeEvent
    public static void onPlayerLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        ACTIVE.remove(event.getEntity().getUUID());
    }

    private static ItemStack getUsableKineticWeapon(ServerPlayer player) {
        if (player == null) {
            return ItemStack.EMPTY;
        }
        ItemStack weapon = EquippedWeaponHelper.getEquippedWeapon(player);
        if (weapon.isEmpty() || !weapon.has(DataComponents.KINETIC_WEAPON)) {
            return ItemStack.EMPTY;
        }
        if (ItemDurabilityHandler.isBroken(weapon) || !EquipmentSetHelper.canUse(player, weapon)) {
            return ItemStack.EMPTY;
        }
        return weapon;
    }

    private static void damageEntities(ServerPlayer player, ItemStack weapon, KineticWeapon kinetic, UseState state, int usedTicks) {
        if (!(player.level() instanceof ServerLevel level) || usedTicks < kinetic.delayTicks()) {
            return;
        }

        int activeTicks = usedTicks - kinetic.delayTicks();
        Vec3 look = player.getLookAngle();
        double attackerSpeed = look.dot(KineticWeapon.getMotion(player));
        double baseDamage = player.getAttributeBaseValue(Attributes.ATTACK_DAMAGE);
        boolean hitAny = false;

        Either<BlockHitResult, Collection<EntityHitResult>> hits = ProjectileUtil.getHitEntitiesAlong(
                player,
                attackRange(player, weapon),
                target -> PiercingWeapon.canHitEntity(player, target),
                ClipContext.Block.COLLIDER);

        for (EntityHitResult hitResult : hits.map(blockHit -> List.<EntityHitResult>of(), entityHits -> entityHits)) {
            Entity target = hitResult.getEntity();
            if (target instanceof EnderDragonPart part) {
                target = part.parentMob;
            }

            long now = player.level().getGameTime();
            if (state.wasRecentlyStabbed(target, kinetic.contactCooldownTicks(), now)) {
                continue;
            }
            state.rememberStabbed(target, now);

            double targetSpeed = look.dot(KineticWeapon.getMotion(target));
            double relativeSpeed = Math.max(0.0D, attackerSpeed - targetSpeed);
            boolean dismount = kinetic.dismountConditions().isPresent()
                    && kinetic.dismountConditions().get().test(activeTicks, attackerSpeed, relativeSpeed, 1.0D);
            boolean knockback = kinetic.knockbackConditions().isPresent()
                    && kinetic.knockbackConditions().get().test(activeTicks, attackerSpeed, relativeSpeed, 1.0D);
            boolean damage = kinetic.damageConditions().isPresent()
                    && kinetic.damageConditions().get().test(activeTicks, attackerSpeed, relativeSpeed, 1.0D);

            if (dismount || knockback || damage) {
                float amount = (float) baseDamage + Mth.floor(relativeSpeed * kinetic.damageMultiplier());
                hitAny |= stabAttack(level, player, weapon, target, amount, damage, knockback, dismount);
            }
        }

        if (hitAny) {
            player.level().broadcastEntityEvent(player, (byte) 2);
            CriteriaTriggers.SPEAR_MOBS_TRIGGER.trigger(player, state.stabbedLivingEntities());
            syncWeaponSlot(player, weapon);
        }
    }

    private static boolean stabAttack(ServerLevel level,
                                      ServerPlayer player,
                                      ItemStack weapon,
                                      Entity target,
                                      float amount,
                                      boolean damage,
                                      boolean knockback,
                                      boolean dismount) {
        DamageSource source = weapon.getDamageSource(player);
        float enchantedAmount = EnchantmentHelper.modifyDamage(level, weapon, target, source, amount);
        Vec3 originalMovement = target.getDeltaMovement();
        boolean damaged = damage && target.hurtServer(level, source, enchantedAmount);

        if (knockback) {
            applyKnockback(level, player, weapon, target, source, originalMovement);
        }

        boolean dismounted = false;
        if (dismount && target.isPassenger()) {
            dismounted = true;
            target.stopRiding();
        }

        if (!damaged && !knockback && !dismounted) {
            return false;
        }

        if (target instanceof LivingEntity livingTarget) {
            boolean hurtsWeapon = weapon.hurtEnemy(livingTarget, player);
            if (damaged) {
                EnchantmentHelper.doPostAttackEffectsWithItemSource(level, target, source, weapon);
            }
            if (hurtsWeapon && !weapon.isEmpty()) {
                weapon.postHurtEnemy(livingTarget, player);
            }
        } else if (damaged) {
            EnchantmentHelper.doPostAttackEffectsWithItemSource(level, target, source, weapon);
        }

        player.setLastHurtMob(target);
        player.awardStat(Stats.DAMAGE_DEALT, Math.round(enchantedAmount * 10.0F));
        player.causeFoodExhaustion(0.1F);
        return true;
    }

    private static void applyKnockback(ServerLevel level,
                                       ServerPlayer player,
                                       ItemStack weapon,
                                       Entity target,
                                       DamageSource source,
                                       Vec3 originalMovement) {
        float base = (float) player.getAttributeValue(Attributes.ATTACK_KNOCKBACK);
        float knockback = EnchantmentHelper.modifyKnockback(level, weapon, target, source, base) / 2.0F;
        float total = 0.4F + knockback;
        if (total <= 0.0F) {
            return;
        }

        if (target instanceof LivingEntity livingTarget) {
            livingTarget.knockback(total, Mth.sin(player.getYRot() * (float) (Math.PI / 180.0D)),
                    -Mth.cos(player.getYRot() * (float) (Math.PI / 180.0D)), source, 0.0F);
        } else {
            target.push(
                    -Mth.sin(player.getYRot() * (float) (Math.PI / 180.0D)) * total,
                    0.1D,
                    Mth.cos(player.getYRot() * (float) (Math.PI / 180.0D)) * total);
        }

        player.setDeltaMovement(player.getDeltaMovement().multiply(0.6D, 1.0D, 0.6D));
        player.setSprinting(false);
        if (target instanceof ServerPlayer targetPlayer && target.syncVelocity) {
            targetPlayer.connection.send(new ClientboundSetEntityMotionPacket(target));
            target.syncVelocity = false;
            target.setDeltaMovement(originalMovement);
        }
    }

    private static AttackRange attackRange(ServerPlayer player, ItemStack weapon) {
        AttackRange attackRange = weapon.get(DataComponents.ATTACK_RANGE);
        return attackRange != null ? attackRange : AttackRange.defaultFor(player);
    }

    private static void syncWeaponSlot(ServerPlayer player, ItemStack weapon) {
        SyncVisibleWeaponPacket.syncTrackingAndSelf(player);
    }

    private static void refreshVisual(ServerPlayer player, UseState state, boolean playAnimation) {
        state.lastVisualSyncGameTime = player.level().getGameTime();
        SyncVisibleWeaponPacket.syncTrackingAndSelf(player);
        RpgNetworkBridge.sendToTrackingAndSelf(
                player,
                new SyncWeaponAttackVisualPacket(player.getUUID(), WeaponAttackVisualPacket.DURATION_TICKS, playAnimation));
    }

    private static final class UseState {
        private long startGameTime;
        private long lastVisualSyncGameTime;
        private ItemStack weaponSnapshot = ItemStack.EMPTY;
        private final Map<Integer, StabbedTarget> stabbedTargets = new HashMap<>();

        private UseState(long startGameTime) {
            this.startGameTime = startGameTime;
            this.lastVisualSyncGameTime = startGameTime;
        }

        private void refreshStartIfWeaponChanged(long now, ItemStack weapon) {
            if (ItemStack.isSameItem(this.weaponSnapshot, weapon)) {
                return;
            }
            this.startGameTime = now;
            this.weaponSnapshot = weapon.copy();
            this.stabbedTargets.clear();
        }

        private boolean wasRecentlyStabbed(Entity target, int cooldownTicks, long now) {
            StabbedTarget stabbedTarget = this.stabbedTargets.get(target.getId());
            return stabbedTarget != null && now - stabbedTarget.gameTime < cooldownTicks;
        }

        private void rememberStabbed(Entity target, long now) {
            this.stabbedTargets.put(target.getId(), new StabbedTarget(now, target instanceof LivingEntity));
        }

        private int stabbedLivingEntities() {
            int count = 0;
            for (StabbedTarget target : this.stabbedTargets.values()) {
                if (target.living) {
                    count++;
                }
            }
            return count;
        }
    }

    private record StabbedTarget(long gameTime, boolean living) {
    }
}
