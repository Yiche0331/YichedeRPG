package com.yichede.yichederrpg.firearm;

import com.yichede.yichederrpg.accessory.EquippedWeaponHelper;
import com.yichede.yichederrpg.equipment.EquipmentSetHelper;
import com.yichede.yichederrpg.event.ItemDurabilityHandler;
import com.yichede.yichederrpg.firearm.entity.FirearmBulletEntity;
import com.yichede.yichederrpg.firearm.item.FirearmAmmoItem;
import com.yichede.yichederrpg.firearm.item.FirearmItem;
import com.yichede.yichederrpg.firearm.network.FirearmReloadProgressPacket;
import com.yichede.yichederrpg.firearm.registry.FirearmDataComponents;
import com.yichede.yichederrpg.firearm.registry.FirearmItems;
import com.yichede.yichederrpg.firearm.skill.OverchargedShotSkill;
import com.yichede.yichederrpg.firearm.skill.SpiritGunnerSkillHooks;
import com.yichede.yichederrpg.network.packet.WeaponAttackVisualPacket;
import com.yichede.yichederrpg.playeranimation.RpgPlayerAnimationBroadcaster;
import com.yichede.yichederrpg.platform.RpgNetworkBridge;
import com.yichede.yichederrpg.platform.RpgRegistryBridge;
import com.yichede.yichederrpg.skill.SpellAnimationScheduler;
import com.yichede.yichederrpg.skill.SkillVisualEffects;
import com.yichede.yichederrpg.skilltree.SkillTreeRules;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

public final class FirearmUseHandler {
    private FirearmUseHandler() {
    }

    public static void setAiming(ServerPlayer player, boolean aiming) {
        ItemStack firearm = findUsableFirearm(player, false);
        FirearmServerState.setAiming(player, aiming && !firearm.isEmpty());
    }

    public static void shoot(ServerPlayer player) {
        ItemStack stack = findUsableFirearm(player, true);
        if (stack.isEmpty() || !(stack.getItem() instanceof FirearmItem firearm)) {
            return;
        }
        FirearmItem.ensureDefaultComponents(stack);
        ServerLevel level = player.level();
        long gameTime = level.getGameTime();
        if (FirearmServerState.isReloading(player, gameTime)) {
            com.yichede.yichederrpg.platform.RpgPlayerBridge.sendClientMessage(player, Component.translatable("message.yichederrpg.firearm.reloading"), true);
            return;
        }
        if (!FirearmServerState.isShotReady(player, gameTime)) {
            FirearmServerState.bufferShot(player, stack, gameTime);
            return;
        }
        FirearmServerState.cancelBufferedShot(player);

        int loaded = stack.getOrDefault(FirearmDataComponents.LOADED_AMMO.get(), 0);
        String ammoId = stack.getOrDefault(FirearmDataComponents.LOADED_AMMO_ID.get(), "");
        if (loaded <= 0 || ammoId.isBlank()) {
            com.yichede.yichederrpg.platform.RpgPlayerBridge.sendClientMessage(player, Component.translatable("message.yichederrpg.firearm.empty_magazine"), true);
            level.playSound(null, player.blockPosition(), SoundEvents.DISPENSER_FAIL, SoundSource.PLAYERS, 0.45F, 1.35F);
            FirearmServerState.setNextShotTick(player, gameTime + 6);
            return;
        }

        FirearmAmmoItem ammo = FirearmAmmoHelper.ammoItem(ammoId);
        float velocityMultiplier = ammo == null ? 1.0F : ammo.velocityMultiplier();
        float growth = FirearmCombatRules.growthPerShot(firearm.magazineSize(), firearm.cooldownTicks(),
                firearm.reloadTicks(), itemId(stack));
        float growthPerPellet = FirearmCombatRules.perPellet(growth, firearm.pelletCount());
        float damage = firearm.baseDamage() + (ammo == null ? 0.0F : ammo.damageBonus() * growthPerPellet);
        int pierce = firearm.basePierce() + (ammo == null ? 0 : ammo.pierceBonus());
        int overchargedLevel = FirearmServerState.consumeOverchargedLevel(player);
        if (overchargedLevel > 0) {
            float beforeOvercharge = damage;
            damage *= OverchargedShotSkill.damageMultiplier(overchargedLevel);
            damage = SkillTreeRules.adjustBonusDamage(player, SpiritGunnerSkillHooks.OVERCHARGED_SHOT, beforeOvercharge, damage);
            pierce += 1;
        }

        boolean aiming = FirearmServerState.isAiming(player);
        RandomSource random = level.getRandom();
        float spread = SpiritGunnerSkillHooks.modifySpread(player, firearm.spread(aiming));
        int pellets = firearm.pelletCount();
        float weaponExplosionRadius = firearm.explosionRadius();
        float ammoSplashRadius = ammo == null ? 0.0F : ammo.splashRadius();
        float explosionRadius = Math.max(weaponExplosionRadius, ammoSplashRadius);
        boolean ammoDrivenExplosion = weaponExplosionRadius <= 0.0F && ammoSplashRadius > 0.0F;
        float explosionDamageMultiplier = ammoDrivenExplosion
                ? ammo.splashDamageMultiplier() / Math.max(1, pellets)
                : 1.0F;
        boolean safeSplash = ammoDrivenExplosion && ammo.safeSplash();
        double aimRange = Math.max(8.0D, firearm.velocity() * velocityMultiplier * firearm.maxLifeTicks());
        Vec3 muzzle = FirearmTrajectory.muzzle(player, stack);
        Vec3 baseDirection = FirearmTrajectory.zeroedDirection(player, muzzle,
                firearm.velocity() * velocityMultiplier, firearm.gravity(), firearm.maxLifeTicks());
        // Reuse the built-in short spirit-bullet flash, once per shot (not once per pellet).
        SkillVisualEffects.playLine(level, SkillVisualEffects.SPIRIT_GUNNER_MUZZLE_FAN,
                muzzle, muzzle.add(baseDirection.scale(0.28D)), 0.18D);
        if (overchargedLevel > 0) {
            SkillVisualEffects.play(level, SkillVisualEffects.OVERCHARGED_SHOT_RELEASE, muzzle,
                    muzzle.add(baseDirection.scale(Math.min(6.0D, aimRange))), 0.9D,
                    0.82F + overchargedLevel * 0.07F, 0);
        }
        for (int i = 0; i < pellets; i++) {
            float pelletSpread = pellets > 1 ? spread * firearm.pelletSpreadMultiplier() : spread;
            Vec3 direction = applySpread(baseDirection, pelletSpread, random);

            FirearmBulletEntity bullet = new FirearmBulletEntity(level, player, damage, firearm.gravity(),
                    firearm.maxLifeTicks(), pierce, ammoId, explosionRadius, firearm.headshotMultiplier(),
                    explosionDamageMultiplier, safeSplash);
            bullet.setGrowthPerPellet(growthPerPellet);
            bullet.setPos(muzzle.x, muzzle.y, muzzle.z);
            bullet.setDeltaMovement(direction.scale(firearm.velocity() * velocityMultiplier));
            level.addFreshEntity(bullet);
        }

        stack.set(FirearmDataComponents.LOADED_AMMO.get(), loaded - 1);
        damageFirearm(stack, player);
        FirearmServerState.setNextShotTick(player, gameTime + firearm.cooldownTicks());

        int visualTicks = shotVisualTicks(firearm);
        WeaponAttackVisualPacket.refreshActive(player);
        RpgPlayerAnimationBroadcaster.playFirearmShotAnimation(player, visualTicks);

        playShotSound(level, player, firearm, random);
        RpgNetworkBridge.sendToPlayer(player, new com.yichede.yichederrpg.firearm.network.FirearmRecoilPacket(
                SpiritGunnerSkillHooks.modifyRecoil(player, firearm.recoilPitch()),
                SpiritGunnerSkillHooks.modifyRecoil(player, firearm.recoilYaw())));
    }

    public static void reload(ServerPlayer player) {
        ItemStack stack = findUsableFirearm(player, true);
        if (stack.isEmpty() || !(stack.getItem() instanceof FirearmItem firearm)) {
            return;
        }
        FirearmItem.ensureDefaultComponents(stack);
        long gameTime = player.level().getGameTime();
        if (FirearmServerState.isReloading(player, gameTime)) {
            com.yichede.yichederrpg.platform.RpgPlayerBridge.sendClientMessage(player, Component.translatable("message.yichederrpg.firearm.reloading"), true);
            return;
        }
        int loaded = stack.getOrDefault(FirearmDataComponents.LOADED_AMMO.get(), 0);
        if (loaded >= firearm.magazineSize()) {
            com.yichede.yichederrpg.platform.RpgPlayerBridge.sendClientMessage(player, Component.translatable("message.yichederrpg.firearm.magazine_full"), true);
            return;
        }

        String currentAmmoId = stack.getOrDefault(FirearmDataComponents.LOADED_AMMO_ID.get(), "");
        ItemStack ammoStack = FirearmAmmoHelper.findAmmo(player, loaded > 0 ? currentAmmoId : "");
        if (ammoStack.isEmpty()) {
            com.yichede.yichederrpg.platform.RpgPlayerBridge.sendClientMessage(player, Component.translatable("message.yichederrpg.firearm.no_ammo"), true);
            return;
        }

        int reloadTicks = firearm.reloadTicks();
        long finishTick = gameTime + reloadTicks;
        String firearmId = itemId(stack);
        FirearmServerState.startReload(player, finishTick, firearmId);
        FirearmServerState.setNextShotTick(player, finishTick + 1);
        sendReloadProgress(player, reloadTicks);
        com.yichede.yichederrpg.platform.RpgPlayerBridge.sendClientMessage(player, Component.translatable("message.yichederrpg.firearm.reload_started",
                        String.format(java.util.Locale.ROOT, "%.1f", reloadTicks / 20.0D))
                .withStyle(ChatFormatting.AQUA), true);
        player.level().playSound(null, player.blockPosition(), SoundEvents.CROSSBOW_LOADING_START.value(),
                SoundSource.PLAYERS, 0.55F, 1.15F);
        SpellAnimationScheduler.schedule(player.level().getServer(), reloadTicks, server -> {
            ServerPlayer currentPlayer = server.getPlayerList().getPlayer(player.getUUID());
            if (currentPlayer != null) {
                finishReload(currentPlayer, finishTick, firearmId);
            }
        });
    }

    private static void finishReload(ServerPlayer player, long expectedFinishTick, String expectedFirearmId) {
        if (!FirearmServerState.finishReload(player, expectedFinishTick, expectedFirearmId)) {
            return;
        }
        sendReloadProgress(player, 0);
        ItemStack stack = findUsableFirearm(player, true);
        if (stack.isEmpty() || !(stack.getItem() instanceof FirearmItem firearm) || !itemId(stack).equals(expectedFirearmId)) {
            com.yichede.yichederrpg.platform.RpgPlayerBridge.sendClientMessage(player, Component.translatable("message.yichederrpg.firearm.reload_cancelled"), true);
            return;
        }
        FirearmItem.ensureDefaultComponents(stack);

        int loaded = stack.getOrDefault(FirearmDataComponents.LOADED_AMMO.get(), 0);
        if (loaded >= firearm.magazineSize()) {
            com.yichede.yichederrpg.platform.RpgPlayerBridge.sendClientMessage(player, Component.translatable("message.yichederrpg.firearm.magazine_full"), true);
            return;
        }

        String currentAmmoId = stack.getOrDefault(FirearmDataComponents.LOADED_AMMO_ID.get(), "");
        ItemStack ammoStack = FirearmAmmoHelper.findAmmo(player, loaded > 0 ? currentAmmoId : "");
        if (ammoStack.isEmpty()) {
            com.yichede.yichederrpg.platform.RpgPlayerBridge.sendClientMessage(player, Component.translatable("message.yichederrpg.firearm.no_ammo"), true);
            return;
        }

        String ammoId = FirearmAmmoHelper.itemId(ammoStack);
        int needed = firearm.magazineSize() - loaded;
        int inserted = player.getAbilities().instabuild
                ? needed
                : FirearmAmmoHelper.consumeAmmo(player, ammoId, needed);
        if (inserted <= 0) {
            com.yichede.yichederrpg.platform.RpgPlayerBridge.sendClientMessage(player, Component.translatable("message.yichederrpg.firearm.no_ammo"), true);
            return;
        }

        stack.set(FirearmDataComponents.LOADED_AMMO.get(), loaded + inserted);
        stack.set(FirearmDataComponents.LOADED_AMMO_ID.get(), ammoId);
        com.yichede.yichederrpg.platform.RpgPlayerBridge.sendClientMessage(player, Component.translatable("message.yichederrpg.firearm.reloaded", loaded + inserted, firearm.magazineSize())
                .withStyle(ChatFormatting.AQUA), true);
        player.level().playSound(null, player.blockPosition(), SoundEvents.CROSSBOW_LOADING_END.value(),
                SoundSource.PLAYERS, 0.7F, 1.2F);
    }

    public static ItemStack findUsableFirearm(ServerPlayer player, boolean warn) {
        if (player == null || !player.isAlive() || player.isSpectator()
                || player.containerMenu != player.inventoryMenu) {
            return ItemStack.EMPTY;
        }
        ItemStack stack = EquippedWeaponHelper.getPrimaryWeapon(player);
        if (stack.isEmpty() || !(stack.getItem() instanceof FirearmItem)) {
            return ItemStack.EMPTY;
        }
        if (ItemDurabilityHandler.isBroken(stack) || !EquipmentSetHelper.canUse(player, stack)) {
            if (warn) {
                com.yichede.yichederrpg.platform.RpgPlayerBridge.sendClientMessage(player, Component.translatable("message.yichederrpg.firearm.cannot_use"), true);
            }
            return ItemStack.EMPTY;
        }
        return stack;
    }

    private static int shotVisualTicks(FirearmItem firearm) {
        return Math.max(8, Math.min(18, firearm.cooldownTicks() + 4));
    }

    private static Vec3 applySpread(Vec3 look, float spreadDegrees, RandomSource random) {
        Vec3 forward = look.normalize();
        Vec3 reference = Math.abs(forward.y) > 0.99D ? new Vec3(1, 0, 0) : new Vec3(0, 1, 0);
        Vec3 right = forward.cross(reference).normalize();
        Vec3 up = right.cross(forward).normalize();
        double cosine = FirearmBallistics.coneCosine(Math.max(0, spreadDegrees), random.nextDouble());
        double sine = Math.sqrt(Math.max(0, 1 - cosine * cosine));
        double angle = random.nextDouble() * Math.PI * 2;
        return forward.scale(cosine).add(right.scale(sine * Math.cos(angle))).add(up.scale(sine * Math.sin(angle)));
    }

    private static void damageFirearm(ItemStack stack, ServerPlayer player) {
        if (player.getAbilities().instabuild || !stack.isDamageableItem()) {
            return;
        }
        stack.hurtAndBreak(1, player.level(), player, item -> player.onEquippedItemBroken(item, EquipmentSlot.MAINHAND));
        int maxDamage = stack.getMaxDamage();
        if (maxDamage > 0) {
            stack.setDamageValue(Math.clamp(stack.getDamageValue(), 0, maxDamage));
        }
        stack.remove(DataComponents.ENCHANTMENT_GLINT_OVERRIDE);
    }

    private static void playShotSound(ServerLevel level, ServerPlayer player, FirearmItem firearm, RandomSource random) {
        double x = player.getX();
        double y = player.getY();
        double z = player.getZ();
        float pitch = firearm.soundPitch() + random.nextFloat() * (firearm.isAutomatic() ? 0.06F : 0.08F);
        level.playSound(null, x, y, z, firearm.shotSound().get(), SoundSource.PLAYERS, firearm.soundVolume(), pitch);

        if (firearm == FirearmItems.SPIRIT_PISTOL.get()) {
            level.playSound(null, x, y, z, SoundEvents.CROSSBOW_SHOOT, SoundSource.PLAYERS, 0.18F, 1.65F);
        } else if (firearm == FirearmItems.SPIRIT_REVOLVER.get()) {
            level.playSound(null, x, y, z, SoundEvents.COPPER.hitSound().orElseThrow().value(), SoundSource.PLAYERS, 0.38F, 0.62F);
            level.playSound(null, x, y, z, SoundEvents.CROSSBOW_SHOOT, SoundSource.PLAYERS, 0.22F, 0.82F);
        } else if (firearm == FirearmItems.SPIRIT_RIFLE.get()) {
            level.playSound(null, x, y, z, SoundEvents.DISPENSER_LAUNCH, SoundSource.PLAYERS, 0.22F, 1.32F);
        } else if (firearm == FirearmItems.SPIRIT_SHOTGUN.get()) {
            level.playSound(null, x, y, z, SoundEvents.FIREWORK_ROCKET_LARGE_BLAST, SoundSource.PLAYERS, 0.52F, 0.64F);
            level.playSound(null, x, y, z, SoundEvents.GENERIC_EXPLODE.value(), SoundSource.PLAYERS, 0.24F, 1.6F);
        } else if (firearm == FirearmItems.SPIRIT_SMG.get()) {
            level.playSound(null, x, y, z, SoundEvents.DISPENSER_DISPENSE, SoundSource.PLAYERS, 0.18F, 1.72F);
        } else if (firearm == FirearmItems.SPIRIT_SNIPER.get()) {
            level.playSound(null, x, y, z, SoundEvents.LIGHTNING_BOLT_IMPACT, SoundSource.PLAYERS, 0.34F, 0.82F);
            level.playSound(null, x, y, z, SoundEvents.FIREWORK_ROCKET_BLAST_FAR, SoundSource.PLAYERS, 0.32F, 0.56F);
        } else if (firearm == FirearmItems.SPIRIT_GRENADE_LAUNCHER.get()) {
            level.playSound(null, x, y, z, SoundEvents.FIREWORK_ROCKET_LAUNCH, SoundSource.PLAYERS, 0.38F, 0.55F);
            level.playSound(null, x, y, z, SoundEvents.DISPENSER_LAUNCH, SoundSource.PLAYERS, 0.28F, 0.72F);
        } else if (firearm == FirearmItems.SPIRIT_MACHINE_GUN.get()) {
            level.playSound(null, x, y, z, SoundEvents.DISPENSER_LAUNCH, SoundSource.PLAYERS, 0.25F, 0.86F);
            level.playSound(null, x, y, z, SoundEvents.COPPER.hitSound().orElseThrow().value(), SoundSource.PLAYERS, 0.16F, 1.35F);
        }
    }

    private static void sendReloadProgress(ServerPlayer player, int totalTicks) {
        RpgNetworkBridge.sendToPlayer(player, new FirearmReloadProgressPacket(Math.max(0, totalTicks)));
    }

    private static String itemId(ItemStack stack) {
        if (stack.isEmpty()) {
            return "";
        }
        Identifier id = RpgRegistryBridge.itemId(stack.getItem());
        return id == null ? "" : id.toString();
    }
}
