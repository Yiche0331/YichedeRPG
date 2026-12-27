package com.yichede.yichederrpg.equipment;

import com.yichede.yichederrpg.api.RPGSystemAPI;
import com.yichede.yichederrpg.dungeon.DungeonEventHandler;
import com.yichede.yichederrpg.entity.RiftWeaponEffectEntity;
import com.yichede.yichederrpg.entity.WorldBossAvatarEntity;
import com.yichede.yichederrpg.firearm.item.FirearmItem;
import com.yichede.yichederrpg.hubraid.HubRaidManager;
import com.yichede.yichederrpg.nest.NestEventManager;
import com.yichede.yichederrpg.platform.RpgItemDataBridge;
import com.yichede.yichederrpg.registry.ModDataComponents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;

import java.util.UUID;

public final class WorldBossEquipmentEffectHandler {
    private static final String SWORD_STACKS = "yichederrpg:world_boss_sword_stacks";
    private static final String GUN_STACKS = "yichederrpg:world_boss_gun_stacks";
    private static final String GUN_TARGET = "yichederrpg:world_boss_gun_target";
    private static final String STAFF_CYCLE = "yichederrpg:world_boss_staff_cycle";
    private static final String SET_STACKS = "yichederrpg:world_boss_set_stacks";
    private static final String SET_COOLDOWN = "yichederrpg:world_boss_set_cooldown";

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public void onIncomingDamage(LivingIncomingDamageEvent event) {
        if (event.getEntity().level().isClientSide() || event.getAmount() <= 0.0F) {
            return;
        }
        applyArmorDefense(event);
        applyWeaponEffect(event);
        applySetOffense(event);
    }

    private void applyArmorDefense(LivingIncomingDamageEvent event) {
        if (!(event.getEntity() instanceof Player defender)
                || EquipmentSetHelper.countWorldBossPieces(defender) < 2
                || !(event.getSource().getEntity() instanceof LivingEntity attacker)
                || !isBossOrElite(attacker)) {
            return;
        }
        event.setAmount(event.getAmount() * 0.90F);
    }

    private void applyWeaponEffect(LivingIncomingDamageEvent event) {
        DamageSource source = event.getSource();
        if (!(source.getEntity() instanceof Player attacker)) {
            return;
        }
        boolean ranged = source.getDirectEntity() instanceof Projectile;
        ItemStack weapon = findWeapon(attacker, ranged);
        String weaponId = weaponId(weapon);
        if (!RiftGuardianWeaponHelper.isWorldBossWeapon(weapon)
                || !EquipmentSetHelper.canUse(attacker, weapon)) {
            return;
        }

        LivingEntity target = event.getEntity();
        float amount = event.getAmount();
        switch (weaponId) {
            case RiftGuardianWeaponHelper.MYRIAD_TRIBULATION_SWORD -> {
                if (!ranged) {
                    int stacks = attacker.getPersistentData().getIntOr(SWORD_STACKS, 0) + 1;
                    if (stacks >= 5) {
                        attacker.getPersistentData().remove(SWORD_STACKS);
                        event.setAmount(amount * 1.55F);
                        effect(target, RiftWeaponEffectEntity.RIFT_JUDICATOR, 1.10F,
                                SoundEvents.PLAYER_ATTACK_CRIT, 0.9F);
                    } else {
                        attacker.getPersistentData().putInt(SWORD_STACKS, stacks);
                        effect(target, RiftWeaponEffectEntity.BLOODTRACE_MARK, 0.56F,
                                SoundEvents.PLAYER_ATTACK_STRONG, 1.35F);
                    }
                }
            }
            case RiftGuardianWeaponHelper.WORLDBREAKER_AXE -> {
                if (!ranged && (isBossOrElite(target) || target.getHealth() > target.getMaxHealth() * 0.5F)) {
                    event.setAmount(amount * 1.28F);
                    effect(target, RiftWeaponEffectEntity.GATEBREAKER, 1.18F,
                            SoundEvents.MACE_SMASH_GROUND, 0.95F);
                }
            }
            case RiftGuardianWeaponHelper.PHANTOM_TWIN_DAGGERS -> {
                if (!ranged && isBehind(attacker, target)) {
                    event.setAmount(amount * 1.40F);
                    effect(target, RiftWeaponEffectEntity.PHANTOM_FANG, 0.92F,
                            SoundEvents.ENDERMAN_TELEPORT, 1.65F);
                }
            }
            case RiftGuardianWeaponHelper.HEAVENSTRING_BOW -> {
                if (ranged) {
                    event.setAmount(amount * 1.25F);
                    effect(target, RiftWeaponEffectEntity.STARFALL, 1.02F,
                            SoundEvents.ARROW_HIT_PLAYER, 1.55F);
                }
            }
            case RiftGuardianWeaponHelper.STARPATH_SPIRIT_GUN -> {
                if (ranged) {
                    UUID targetId = target.getUUID();
                    String previous = attacker.getPersistentData().getStringOr(GUN_TARGET, "");
                    int stacks = targetId.toString().equals(previous)
                            ? Math.min(5, attacker.getPersistentData().getIntOr(GUN_STACKS, 0) + 1)
                            : 1;
                    attacker.getPersistentData().putString(GUN_TARGET, targetId.toString());
                    attacker.getPersistentData().putInt(GUN_STACKS, stacks);
                    event.setAmount(amount * (1.0F + stacks * 0.05F));
                    effect(target, stacks >= 5 ? RiftWeaponEffectEntity.JUDGMENT : RiftWeaponEffectEntity.ASTRAL,
                            stacks >= 5 ? 1.05F : 0.58F, SoundEvents.CROSSBOW_HIT, 1.1F + stacks * 0.08F);
                }
            }
            case RiftGuardianWeaponHelper.MYRIAD_ARCANE_STAFF -> {
                if (isMagic(source)) {
                    int cycle = (attacker.getPersistentData().getIntOr(STAFF_CYCLE, -1) + 1) % 3;
                    attacker.getPersistentData().putInt(STAFF_CYCLE, cycle);
                    float multiplier = switch (cycle) {
                        case 0 -> 1.12F;
                        case 1 -> 1.16F;
                        default -> 1.20F;
                    };
                    int visual = switch (cycle) {
                        case 0 -> RiftWeaponEffectEntity.PYROCORE;
                        case 1 -> RiftWeaponEffectEntity.THUNDERCALL;
                        default -> RiftWeaponEffectEntity.FROSTSTAR;
                    };
                    event.setAmount(amount * multiplier);
                    effect(target, visual, 0.94F, SoundEvents.ENCHANTMENT_TABLE_USE, 1.25F + cycle * 0.15F);
                }
            }
            default -> {
            }
        }

    }

    private void applySetOffense(LivingIncomingDamageEvent event) {
        if (!(event.getSource().getEntity() instanceof Player attacker)
                || EquipmentSetHelper.countWorldBossPieces(attacker) < 4
                || !isBossOrElite(event.getEntity())) {
            return;
        }
        applyFourPiece(attacker, event.getEntity(), event);
    }

    private void applyFourPiece(Player attacker, LivingEntity target, LivingIncomingDamageEvent event) {
        long now = attacker.level().getGameTime();
        if (attacker.getPersistentData().getLongOr(SET_COOLDOWN, 0L) > now) {
            return;
        }
        int stacks = attacker.getPersistentData().getIntOr(SET_STACKS, 0) + 1;
        if (stacks < 5) {
            attacker.getPersistentData().putInt(SET_STACKS, stacks);
            return;
        }
        attacker.getPersistentData().remove(SET_STACKS);
        attacker.getPersistentData().putLong(SET_COOLDOWN, now + 160L);
        event.setAmount(event.getAmount() * 1.35F);
        effect(target, RiftWeaponEffectEntity.ASTRAL, 1.25F, SoundEvents.BEACON_POWER_SELECT, 1.45F);
    }

    private ItemStack findWeapon(Player player, boolean ranged) {
        ItemStack main = player.getMainHandItem();
        if (isMatchingWeapon(main, ranged)) {
            return main;
        }
        ItemStack offhand = player.getOffhandItem();
        return isMatchingWeapon(offhand, ranged) ? offhand : ItemStack.EMPTY;
    }

    private boolean isMatchingWeapon(ItemStack stack, boolean ranged) {
        if (stack.isEmpty() || !RiftGuardianWeaponHelper.isWorldBossWeapon(stack)) {
            return false;
        }
        return !ranged || stack.getItem() instanceof BowItem || stack.getItem() instanceof FirearmItem;
    }

    private String weaponId(ItemStack stack) {
        return RpgItemDataBridge.getOrDefault(stack, ModDataComponents.RIFT_GUARDIAN_WEAPON_ID, "");
    }

    private boolean isMagic(DamageSource source) {
        return source.is(DamageTypes.MAGIC)
                || source.is(DamageTypes.INDIRECT_MAGIC)
                || source.is(DamageTypes.DRAGON_BREATH)
                || source.is(DamageTypes.SONIC_BOOM);
    }

    private boolean isBehind(Player attacker, LivingEntity target) {
        var direction = attacker.position().subtract(target.position());
        if (direction.horizontalDistanceSqr() < 0.0001D) {
            return false;
        }
        var targetLook = target.getLookAngle().multiply(1.0D, 0.0D, 1.0D);
        return targetLook.lengthSqr() > 0.0001D
                && targetLook.normalize().dot(direction.multiply(1.0D, 0.0D, 1.0D).normalize()) < -0.45D;
    }

    private boolean isBossOrElite(LivingEntity target) {
        return target instanceof WorldBossAvatarEntity
                || target instanceof EnderDragon
                || target.getType() == EntityTypes.WITHER
                || target.getType() == EntityTypes.WARDEN
                || RPGSystemAPI.getMonsterAPI().map(api -> api.isBoss(target)).orElse(false)
                || target.getPersistentData().getBooleanOr(DungeonEventHandler.RIFT_GUARDIAN_TAG, false)
                || target.getPersistentData().getBooleanOr(NestEventManager.ELITE_TAG, false)
                || target.getPersistentData().getBooleanOr(HubRaidManager.BOSS_TAG, false);
    }

    private void effect(LivingEntity target, int effectId, float scale,
                        net.minecraft.sounds.SoundEvent sound, float pitch) {
        RiftWeaponParticleEffects.play(target, effectId, scale);
        if (target.level() instanceof ServerLevel level) {
            level.playSound(null, target.getX(), target.getY(), target.getZ(), sound,
                    SoundSource.PLAYERS, 0.65F, pitch);
        }
    }
}
