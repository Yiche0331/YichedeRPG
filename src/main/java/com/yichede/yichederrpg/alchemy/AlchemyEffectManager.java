package com.yichede.yichederrpg.alchemy;

import com.yichede.yichederrpg.YiCheDeRPG;
import com.yichede.yichederrpg.api.RPGSystemAPI;
import com.yichede.yichederrpg.api.attribute.AttributeModifier;
import com.yichede.yichederrpg.attribute.AttributeTypes;
import com.yichede.yichederrpg.network.packet.SyncResourcesPacket;
import com.yichede.yichederrpg.platform.RpgDamageBridge;
import com.yichede.yichederrpg.registry.ModAlchemyEffects;
import com.yichede.yichederrpg.platform.RpgPlayerBridge;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.common.ClientboundCustomPayloadPacket;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.player.Player;

import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public final class AlchemyEffectManager {
    private static final String SKILL_USAGE_CARRY = "skill_usage";
    private static final int INSTANT_STATUS_TICKS = 5 * 20;
    private static final List<String> MODIFIED_ATTRIBUTES = List.of(
            AttributeTypes.MAX_HEALTH,
            AttributeTypes.DEFENSE,
            AttributeTypes.MAGIC_DEFENSE,
            AttributeTypes.MOVE_SPEED,
            AttributeTypes.ATTACK_SPEED,
            AttributeTypes.PHYSICAL_PENETRATION,
            AttributeTypes.MAGIC_PENETRATION
    );
    private static final Set<UUID> INITIALIZED_ATTRIBUTE_PLAYERS = ConcurrentHashMap.newKeySet();

    private AlchemyEffectManager() {
    }

    public static boolean isOnCooldown(Player player, AlchemyPillType type) {
        long now = player.level().getGameTime();
        return data(player).isOnCooldown(type.id(), now);
    }

    public static long cooldownRemaining(Player player, AlchemyPillType type) {
        long now = player.level().getGameTime();
        return data(player).cooldownRemaining(type.id(), now);
    }

    public static boolean applyPill(Player player, AlchemyPillType type, double multiplier) {
        if (player.level().isClientSide()) {
            return false;
        }

        AlchemyPlayerData data = data(player);
        long now = player.level().getGameTime();

        switch (type) {
            case REJUVENATION -> restoreHealth(player, multiplier);
            case MANA_RETURN -> restoreMana(player, multiplier);
            case VIGOR_RETURN -> restoreStamina(player, multiplier);
            case CLEANSING -> {
                cleanse(player);
                applyTimedEffect(player, type, multiplier, now);
            }
            default -> applyTimedEffect(player, type, multiplier, now);
        }

        if (type.hasDuration()) {
            syncDisplayEffects(player, now);
        } else {
            applyDisplayEffect(player, type, INSTANT_STATUS_TICKS);
        }

        if (type.cooldownTicks() > 0) {
            data.setCooldown(type.id(), now + type.cooldownTicks());
        }

        playUseFeedback(player, type);
        return true;
    }

    public static void tickPlayer(Player player) {
        if (player.level().isClientSide()) {
            return;
        }
        AlchemyPlayerData data = data(player);
        long now = player.level().getGameTime();
        if (INITIALIZED_ATTRIBUTE_PLAYERS.add(player.getUUID())) {
            refreshAttributeModifiers(player);
            syncDisplayEffects(player, now);
        }
        boolean removed = data.removeExpired(now);
        if (removed) {
            refreshAttributeModifiers(player);
            syncDisplayEffects(player, now);
        }

        if (player.tickCount % 10 == 0 && activeMultiplier(player, AlchemyPillType.CLEANSING) > 0) {
            cleanse(player);
        }

        if (activeMultiplier(player, AlchemyPillType.FIRE_WARD) > 0) {
            RpgDamageBridge.clearFire(player);
        }

        if (activeMultiplier(player, AlchemyPillType.WATER_WARD) > 0) {
            player.setAirSupply(player.getMaxAirSupply());
            if (player.isInWater()) {
                RpgDamageBridge.addEffect(player, new MobEffectInstance(MobEffects.WATER_BREATHING, 40, 0, false, false, true));
                RpgDamageBridge.addEffect(player, new MobEffectInstance(MobEffects.DOLPHINS_GRACE, 40, 0, false, false, true));
                RpgDamageBridge.addEffect(player, new MobEffectInstance(MobEffects.SPEED, 40, 0, false, false, true));
            }
        }

        double mystic = activeMultiplier(player, AlchemyPillType.MYSTIC_ORIGIN);
        if (mystic > 0 && now % 100L == 0) {
            periodicRestore(player, mystic);
        }
    }

    public static boolean preventLethalDamage(ServerPlayer player, net.neoforged.neoforge.event.entity.living.LivingDamageEvent.Pre event) {
        if (event.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            return false;
        }
        float incoming = event.getNewDamage() > 0 ? event.getNewDamage() : event.getOriginalDamage();
        if (incoming < player.getHealth()) {
            return false;
        }

        AlchemyPlayerData data = data(player);
        Optional<AlchemyActiveEffect> active = data.getActive(AlchemyPillType.NINE_TURN_REVIVAL.id());
        long now = player.level().getGameTime();
        if (active.isEmpty() || active.get().isExpired(now) || active.get().reviveUsed()) {
            return false;
        }

        AlchemyActiveEffect effect = active.get();
        event.setNewDamage(0.0F);
        player.setHealth(1.0F);
        double restoreRatio = 0.25D * effect.multiplier();
        RPGSystemAPI.getResourceAPI().ifPresent(api -> {
            api.heal(player, api.getMaxHealth(player) * restoreRatio);
            syncResources(api, player);
        });
        data.removeEffect(AlchemyPillType.NINE_TURN_REVIVAL.id());
        removeDisplayEffect(player, AlchemyPillType.NINE_TURN_REVIVAL);
        RpgDamageBridge.addEffect(player, new MobEffectInstance(MobEffects.RESISTANCE, 80, 4, false, true, true));
        player.level().broadcastEntityEvent(player, (byte) 35);
        com.yichede.yichederrpg.platform.RpgPlayerBridge.sendClientMessage(player, Component.literal("九轉還魂丹替你擋下了致命傷害。").withStyle(ChatFormatting.GOLD), true);
        refreshAttributeModifiers(player);
        return true;
    }

    public static boolean blocksEnvironmentalFire(Player player, DamageSource source) {
        if (activeMultiplier(player, AlchemyPillType.FIRE_WARD) <= 0) {
            return false;
        }
        boolean fireSource = source.is(DamageTypes.IN_FIRE)
                || source.is(DamageTypes.ON_FIRE)
                || source.is(DamageTypes.LAVA)
                || source.is(DamageTypes.HOT_FLOOR);
        return fireSource && source.getEntity() == null && source.getDirectEntity() == null;
    }

    public static double experienceMultiplier(Player player) {
        double active = activeMultiplier(player, AlchemyPillType.SPIRIT_GATHERING);
        return active <= 0 ? 1.0D : 1.0D + 0.20D * active;
    }

    public static int consumeSkillUsageTriggerCount(Player player) {
        double active = activeMultiplier(player, AlchemyPillType.MIND_FOCUS);
        if (active <= 0) {
            return 1;
        }
        AlchemyPlayerData data = data(player);
        double chance = 0.20D * active;
        double carry = data.getCarry(SKILL_USAGE_CARRY) + chance;
        int extra = (int) Math.floor(carry);
        data.setCarry(SKILL_USAGE_CARRY, carry - extra);
        return 1 + Math.max(0, extra);
    }

    public static int adjustSkillCost(Player player, int cost) {
        if (cost <= 0) {
            return 0;
        }
        double active = activeMultiplier(player, AlchemyPillType.MERIDIAN_GUARD);
        if (active <= 0) {
            return cost;
        }
        double reduction = Math.min(0.60D, 0.12D * active);
        return Math.max(1, (int) Math.ceil(cost * (1.0D - reduction)));
    }

    public static void copyCooldownsOnDeath(Player oldPlayer, Player newPlayer) {
        RpgPlayerBridge.alchemy(newPlayer).copyCooldownsFrom(RpgPlayerBridge.alchemy(oldPlayer));
        INITIALIZED_ATTRIBUTE_PLAYERS.remove(newPlayer.getUUID());
    }

    public static void clearPlayerState(Player player) {
        if (player != null) {
            INITIALIZED_ATTRIBUTE_PLAYERS.remove(player.getUUID());
        }
    }

    public static double activeMultiplier(Player player, AlchemyPillType type) {
        long now = player.level().getGameTime();
        Optional<AlchemyActiveEffect> active = data(player).getActive(type.id());
        if (active.isEmpty() || active.get().isExpired(now)) {
            return 0.0D;
        }
        return active.get().multiplier();
    }

    private static boolean applyTimedEffect(Player player, AlchemyPillType type, double multiplier, long now) {
        if (!type.hasDuration()) {
            return false;
        }
        AlchemyPlayerData data = data(player);
        int duration = type.durationTicks(multiplier);
        Optional<AlchemyActiveEffect> currentOptional = data.getActive(type.id());
        if (currentOptional.isPresent() && !currentOptional.get().isExpired(now)) {
            AlchemyActiveEffect current = currentOptional.get();
            int comparison = Double.compare(multiplier, current.multiplier());
            if (comparison < 0) {
                int extension = Math.max(1, (int) Math.round(type.durationTicks(current.multiplier()) * 0.10D));
                data.applyEffect(new AlchemyActiveEffect(type.id(), current.endTick() + extension,
                        current.multiplier(), current.reviveUsed()));
                refreshAttributeModifiers(player);
                syncDisplayEffects(player, now);
                return true;
            }
            if (comparison == 0) {
                long refreshedEnd = Math.max(current.endTick(), now + duration);
                data.applyEffect(new AlchemyActiveEffect(type.id(), refreshedEnd, multiplier, current.reviveUsed()));
                refreshAttributeModifiers(player);
                syncDisplayEffects(player, now);
                return true;
            }
        }

        boolean applied = data.applyEffect(new AlchemyActiveEffect(type.id(), now + duration, multiplier, false));
        refreshAttributeModifiers(player);
        syncDisplayEffects(player, now);
        return applied;
    }

    private static void syncDisplayEffects(Player player, long now) {
        AlchemyPlayerData data = data(player);
        for (AlchemyPillType type : AlchemyPillType.values()) {
            if (!type.hasDuration()) {
                continue;
            }
            Optional<AlchemyActiveEffect> active = data.getActive(type.id());
            if (active.isPresent() && !active.get().isExpired(now)) {
                long remaining = active.get().endTick() - now;
                int duration = (int) Math.max(1L, Math.min((long) Integer.MAX_VALUE, remaining));
                applyDisplayEffect(player, type, duration);
            } else {
                removeDisplayEffect(player, type);
            }
        }
    }

    private static void applyDisplayEffect(Player player, AlchemyPillType type, int durationTicks) {
        RpgDamageBridge.addEffect(player, new MobEffectInstance(
                ModAlchemyEffects.effectFor(type),
                durationTicks,
                0,
                false,
                false,
                true
        ));
    }

    private static void removeDisplayEffect(Player player, AlchemyPillType type) {
        RpgDamageBridge.removeEffect(player, ModAlchemyEffects.effectFor(type));
    }

    private static boolean restoreHealth(Player player, double multiplier) {
        Optional<com.yichede.yichederrpg.api.resource.IResourceAPI> resourceAPI = RPGSystemAPI.getResourceAPI();
        if (resourceAPI.isEmpty()) {
            return false;
        }
        com.yichede.yichederrpg.api.resource.IResourceAPI api = resourceAPI.get();
        double amount = Math.max(30.0D, api.getMaxHealth(player) * 0.25D) * multiplier;
        api.heal(player, amount);
        syncResources(api, player);
        return true;
    }

    private static boolean restoreMana(Player player, double multiplier) {
        Optional<com.yichede.yichederrpg.api.resource.IResourceAPI> resourceAPI = RPGSystemAPI.getResourceAPI();
        if (resourceAPI.isEmpty()) {
            return false;
        }
        com.yichede.yichederrpg.api.resource.IResourceAPI api = resourceAPI.get();
        double amount = Math.max(30.0D, api.getMaxMana(player) * 0.30D) * multiplier;
        api.restoreMana(player, amount);
        syncResources(api, player);
        return true;
    }

    private static boolean restoreStamina(Player player, double multiplier) {
        Optional<com.yichede.yichederrpg.api.resource.IResourceAPI> resourceAPI = RPGSystemAPI.getResourceAPI();
        if (resourceAPI.isEmpty()) {
            return false;
        }
        com.yichede.yichederrpg.api.resource.IResourceAPI api = resourceAPI.get();
        double amount = Math.max(30.0D, api.getMaxStamina(player) * 0.30D) * multiplier;
        api.restoreStamina(player, amount);
        syncResources(api, player);
        return true;
    }

    private static void periodicRestore(Player player, double multiplier) {
        RPGSystemAPI.getResourceAPI().ifPresent(api -> {
            api.heal(player, api.getMaxHealth(player) * 0.05D * multiplier);
            api.restoreMana(player, api.getMaxMana(player) * 0.05D * multiplier);
            api.restoreStamina(player, api.getMaxStamina(player) * 0.05D * multiplier);
            syncResources(api, player);
        });
    }

    private static void cleanse(Player player) {
        RpgDamageBridge.removeEffect(player, MobEffects.POISON);
        RpgDamageBridge.removeEffect(player, MobEffects.SLOWNESS);
        RpgDamageBridge.removeEffect(player, MobEffects.WEAKNESS);
        RpgDamageBridge.removeEffect(player, MobEffects.HUNGER);
        RpgDamageBridge.removeEffect(player, MobEffects.MINING_FATIGUE);
    }

    private static void refreshAttributeModifiers(Player player) {
        RPGSystemAPI.getAttributeAPI().ifPresent(api -> {
            for (String attribute : MODIFIED_ATTRIBUTES) {
                for (AlchemyPillType type : AlchemyPillType.values()) {
                    api.removeModifier(player, attribute, modifierId(type, attribute));
                }
            }

            double body = activeMultiplier(player, AlchemyPillType.BODY_TEMPERING);
            if (body > 0) {
                api.addModifier(player, AttributeTypes.MAX_HEALTH,
                        AttributeModifier.multiplyBase(modifierId(AlchemyPillType.BODY_TEMPERING, AttributeTypes.MAX_HEALTH), 0.10D * body));
                api.addModifier(player, AttributeTypes.DEFENSE,
                        AttributeModifier.multiplyBase(modifierId(AlchemyPillType.BODY_TEMPERING, AttributeTypes.DEFENSE), 0.10D * body));
                api.addModifier(player, AttributeTypes.MAGIC_DEFENSE,
                        AttributeModifier.multiplyBase(modifierId(AlchemyPillType.BODY_TEMPERING, AttributeTypes.MAGIC_DEFENSE), 0.10D * body));
            }

            double gale = activeMultiplier(player, AlchemyPillType.GALE);
            if (gale > 0) {
                api.addModifier(player, AttributeTypes.MOVE_SPEED,
                        AttributeModifier.additive(modifierId(AlchemyPillType.GALE, AttributeTypes.MOVE_SPEED), 10.0D * gale));
                api.addModifier(player, AttributeTypes.ATTACK_SPEED,
                        AttributeModifier.additive(modifierId(AlchemyPillType.GALE, AttributeTypes.ATTACK_SPEED), 8.0D * gale));
            }

            double barrier = activeMultiplier(player, AlchemyPillType.BARRIER_BREAKING);
            if (barrier > 0) {
                api.addModifier(player, AttributeTypes.PHYSICAL_PENETRATION,
                        AttributeModifier.additive(modifierId(AlchemyPillType.BARRIER_BREAKING, AttributeTypes.PHYSICAL_PENETRATION), 8.0D * barrier));
                api.addModifier(player, AttributeTypes.MAGIC_PENETRATION,
                        AttributeModifier.additive(modifierId(AlchemyPillType.BARRIER_BREAKING, AttributeTypes.MAGIC_PENETRATION), 8.0D * barrier));
            }

            api.recalculateAll(player);
        });
    }

    private static Identifier modifierId(AlchemyPillType type, String attribute) {
        return Identifier.fromNamespaceAndPath(YiCheDeRPG.MOD_ID, "alchemy/" + type.id() + "/" + attribute);
    }

    private static void syncResources(com.yichede.yichederrpg.api.resource.IResourceAPI api, Player player) {
        if (player instanceof ServerPlayer serverPlayer) {
            serverPlayer.connection.send(new ClientboundCustomPayloadPacket(
                    new SyncResourcesPacket(
                            api.getCurrentMana(player),
                            api.getMaxMana(player),
                            api.getCurrentStamina(player),
                            api.getMaxStamina(player)
                    )
            ));
        }
    }

    private static void playUseFeedback(Player player, AlchemyPillType type) {
        if (!(player.level() instanceof ServerLevel level)) {
            return;
        }
        level.playSound(null, player.getX(), player.getY(), player.getZ(),
                SoundEvents.BREWING_STAND_BREW, SoundSource.PLAYERS, 0.65F, 1.25F);
        level.sendParticles(ParticleTypes.ENCHANT,
                player.getX(), player.getY() + 1.0D, player.getZ(),
                18, 0.45D, 0.35D, 0.45D, 0.05D);
        if (type.tier() == AlchemyPillTier.LEGENDARY) {
            level.sendParticles(ParticleTypes.TOTEM_OF_UNDYING,
                    player.getX(), player.getY() + 1.0D, player.getZ(),
                    24, 0.45D, 0.60D, 0.45D, 0.06D);
        }
    }

    private static AlchemyPlayerData data(Player player) {
        return RpgPlayerBridge.alchemy(player);
    }
}
