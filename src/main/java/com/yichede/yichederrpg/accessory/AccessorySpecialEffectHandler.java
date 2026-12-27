package com.yichede.yichederrpg.accessory;

import com.yichede.yichederrpg.api.RPGSystemAPI;
import com.yichede.yichederrpg.api.Rarity;
import com.yichede.yichederrpg.attribute.AttributeAPIImpl;
import com.yichede.yichederrpg.attribute.AttributeTypes;
import com.yichede.yichederrpg.dimension.ModDimensions;
import com.yichede.yichederrpg.dungeon.DungeonEventHandler;
import com.yichede.yichederrpg.registry.ModDataComponents;
import com.yichede.yichederrpg.platform.RpgItemDataBridge;
import com.yichede.yichederrpg.platform.RpgPlayerBridge;
import com.yichede.yichederrpg.registry.ModItems;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.living.LivingDropsEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;

import java.util.Random;

public class AccessorySpecialEffectHandler {

    private static final Random RANDOM = new Random();
    private static final String LAST_ATTACK_TICK = "yichederrpg:accessory_last_attack_tick";
    private static final String STAR_GUARD_COOLDOWN = "yichederrpg:accessory_star_guard_cooldown";
    private static final String ARCANE_CIRCUIT_COOLDOWN = "yichederrpg:accessory_arcane_circuit_cooldown";
    private static final String TIMESAND_COOLDOWN = "yichederrpg:accessory_timesand_cooldown";

    private static final long STAR_GUARD_COOLDOWN_TICKS = 20L * 180L;
    private static final long ARCANE_CIRCUIT_COOLDOWN_TICKS = 20L * 5L;
    private static final long TIMESAND_COOLDOWN_TICKS = 20L * 10L;

    private final AttributeAPIImpl attributeAPI;

    public AccessorySpecialEffectHandler(AttributeAPIImpl attributeAPI) {
        this.attributeAPI = attributeAPI;
    }

    @SubscribeEvent
    public void onLivingIncomingDamage(LivingIncomingDamageEvent event) {
        if (!(event.getEntity() instanceof Player player) || player.level().isClientSide()) {
            return;
        }

        AccessoryContainer accessories = RpgPlayerBridge.accessories(player);
        float amount = event.getAmount();

        if (hasActiveSet(accessories, AccessoryDefinition.SET_STAR_GUARD)) {
            if (ModDimensions.isDungeon(player.level())) {
                amount *= 0.95F;
            }

            long now = player.level().getGameTime();
            long cooldownUntil = player.getPersistentData().getLong(STAR_GUARD_COOLDOWN).orElse(0L);
            if (amount >= player.getHealth()
                    && now >= cooldownUntil
                    && player.getRandom().nextFloat() < 0.15F) {
                player.getPersistentData().putLong(STAR_GUARD_COOLDOWN, now + STAR_GUARD_COOLDOWN_TICKS);
                player.setHealth(Math.max(1.0F, player.getHealth()));
                event.setAmount(0.0F);
                return;
            }
        }

        if (hasEquipped(accessories, AccessoryDefinition.ID_STEELHEART_NECKLACE)) {
            long now = player.level().getGameTime();
            long lastAttack = player.getPersistentData().getLong(LAST_ATTACK_TICK).orElse(0L);
            if (now - lastAttack >= 100L) {
                amount *= 0.80F;
                player.getPersistentData().putLong(LAST_ATTACK_TICK, now);
            }
        }

        if (amount != event.getAmount()) {
            event.setAmount(amount);
        }
    }

    @SubscribeEvent
    public void onLivingDamagePre(LivingDamageEvent.Pre event) {
        if (!(event.getSource().getEntity() instanceof Player player) || player.level().isClientSide()) {
            return;
        }

        AccessoryContainer accessories = RpgPlayerBridge.accessories(player);
        float damage = event.getNewDamage();
        LivingEntity target = event.getEntity();

        if (hasActiveSet(accessories, AccessoryDefinition.SET_FLAME_CONQUEROR) && target.isOnFire()) {
            damage *= 1.08F;
        }

        if (hasActiveSet(accessories, AccessoryDefinition.SET_FROSTMOON_ARCANA)
                && event.getSource().is(DamageTypes.MAGIC)
                && target.hasEffect(MobEffects.SLOWNESS)) {
            damage *= 1.10F;
        }

        if (hasActiveSet(accessories, AccessoryDefinition.SET_WINDPIERCER)
                && event.getSource().is(DamageTypeTags.IS_PROJECTILE)
                && player.distanceTo(target) > 12.0F) {
            damage *= 1.12F;
        }

        player.getPersistentData().putLong(LAST_ATTACK_TICK, player.level().getGameTime());
        if (damage != event.getNewDamage()) {
            event.setNewDamage(damage);
        }
    }

    @SubscribeEvent
    public void onLivingDamagePost(LivingDamageEvent.Post event) {
        if (!(event.getSource().getEntity() instanceof Player player) || player.level().isClientSide()) {
            return;
        }

        LivingEntity target = event.getEntity();
        AccessoryContainer accessories = RpgPlayerBridge.accessories(player);

        if (hasActiveSet(accessories, AccessoryDefinition.SET_FLAME_CONQUEROR)
                && !event.getSource().is(DamageTypeTags.IS_PROJECTILE)
                && player.getRandom().nextFloat() < 0.12F) {
            target.igniteForSeconds(4.0F);
            float extra = (float) Math.max(1.0, attributeAPI.getAttribute(player, AttributeTypes.PHYSICAL_ATTACK) * 0.35);
            target.hurt(target.damageSources().onFire(), extra);
        }

        if (hasActiveSet(accessories, AccessoryDefinition.SET_FROSTMOON_ARCANA)
                && event.getSource().is(DamageTypes.MAGIC)
                && player.getRandom().nextFloat() < 0.10F) {
            target.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 40, 0));
        }
    }

    @SubscribeEvent
    public void onLivingDeath(LivingDeathEvent event) {
        if (!(event.getSource().getEntity() instanceof Player player) || player.level().isClientSide()) {
            return;
        }

        AccessoryContainer accessories = RpgPlayerBridge.accessories(player);
        if (!hasActiveSet(accessories, AccessoryDefinition.SET_ABYSS_SIPHON)) {
            return;
        }

        RPGSystemAPI.getResourceAPI().ifPresent(resourceAPI -> {
            resourceAPI.heal(player, resourceAPI.getMaxHealth(player) * 0.04);
            resourceAPI.restoreMana(player, resourceAPI.getMaxMana(player) * 0.04);
        });
    }

    public static void applyLootBonuses(LivingDropsEvent event, LivingEntity entity, Player player) {
        if (player == null || player.level().isClientSide()) {
            return;
        }
        AccessoryContainer accessories = RpgPlayerBridge.accessories(player);
        if (!hasActiveSet(accessories, AccessoryDefinition.SET_WANDERER_LUCK)) {
            return;
        }

        if (RANDOM.nextDouble() < 0.08) {
            upgradeOneEquipmentDrop(event);
        }

        if (ModDimensions.isDungeon(entity.level())
                && entity.getPersistentData().getBoolean(DungeonEventHandler.RIFT_GUARDIAN_TAG).orElse(false)
                && RANDOM.nextDouble() < 0.05) {
            ItemStack fragment = new ItemStack(ModItems.RIFT_WEAPON_FRAGMENT.get());
            ItemEntity itemEntity = new ItemEntity(entity.level(), entity.getX(), entity.getY() + 0.5, entity.getZ(), fragment);
            itemEntity.setDefaultPickUpDelay();
            event.getDrops().add(itemEntity);
        }
    }

    public static double getDropRateMultiplier(Player player) {
        return hasEquipped(player, AccessoryDefinition.ID_WANDERER_LUCK_RING) ? 1.04 : 1.0;
    }

    public static Rarity adjustLootRarity(Player player, Rarity rarity, Random random) {
        if (!hasEquipped(player, AccessoryDefinition.ID_WANDERER_LUCK_NECKLACE)
                || rarity.ordinal() >= Rarity.LEGENDARY.ordinal()
                || random.nextDouble() >= 0.03) {
            return rarity;
        }
        return Rarity.fromIndex(rarity.ordinal() + 1);
    }

    public static void refundManaShield(Player player, double consumedMana) {
        if (player.level().isClientSide() || consumedMana <= 0.0) {
            return;
        }
        if (!hasEquipped(player, AccessoryDefinition.ID_ARCANE_CIRCUIT_RING)) {
            return;
        }

        long now = player.level().getGameTime();
        long cooldownUntil = player.getPersistentData().getLong(ARCANE_CIRCUIT_COOLDOWN).orElse(0L);
        if (now < cooldownUntil) {
            return;
        }

        player.getPersistentData().putLong(ARCANE_CIRCUIT_COOLDOWN, now + ARCANE_CIRCUIT_COOLDOWN_TICKS);
        RPGSystemAPI.getResourceAPI().ifPresent(api -> api.restoreMana(player, consumedMana * 0.10));
    }

    public static int adjustSkillCost(Player player, int cost) {
        if (cost <= 0 || !hasEquipped(player, AccessoryDefinition.ID_TIMESAND_NECKLACE)) {
            return cost;
        }
        return Math.max(1, (int) Math.ceil(cost * 0.95));
    }

    public static boolean tryWaiveSkillCost(Player player, int manaCost, int staminaCost) {
        if ((manaCost <= 0 && staminaCost <= 0) || !hasEquipped(player, AccessoryDefinition.ID_TIMESAND_NECKLACE)) {
            return false;
        }
        long now = player.level().getGameTime();
        long cooldownUntil = player.getPersistentData().getLong(TIMESAND_COOLDOWN).orElse(0L);
        if (now < cooldownUntil || player.getRandom().nextFloat() >= 0.06F) {
            return false;
        }
        player.getPersistentData().putLong(TIMESAND_COOLDOWN, now + TIMESAND_COOLDOWN_TICKS);
        return true;
    }

    public static boolean hasActiveSet(Player player, String setId) {
        return hasActiveSet(RpgPlayerBridge.accessories(player), setId);
    }

    public static boolean hasActiveSet(AccessoryContainer accessories, String setId) {
        if (setId == null || setId.isEmpty()) {
            return false;
        }
        String necklaceSet = AccessoryDefinition.fromStack(accessories.getItem(AccessoryContainer.SLOT_NECKLACE))
                .map(AccessoryDefinition::setId)
                .orElse("");
        String ringSet = AccessoryDefinition.fromStack(accessories.getItem(AccessoryContainer.SLOT_RING))
                .map(AccessoryDefinition::setId)
                .orElse("");
        return setId.equals(necklaceSet) && setId.equals(ringSet);
    }

    public static boolean hasEquipped(Player player, String accessoryId) {
        return hasEquipped(RpgPlayerBridge.accessories(player), accessoryId);
    }

    public static boolean hasEquipped(AccessoryContainer accessories, String accessoryId) {
        return AccessoryDefinition.isAccessoryId(accessories.getItem(AccessoryContainer.SLOT_NECKLACE), accessoryId)
                || AccessoryDefinition.isAccessoryId(accessories.getItem(AccessoryContainer.SLOT_RING), accessoryId);
    }

    private static void upgradeOneEquipmentDrop(LivingDropsEvent event) {
        for (ItemEntity itemEntity : event.getDrops()) {
            ItemStack stack = itemEntity.getItem();
            Integer rarityOrdinal = RpgItemDataBridge.get(stack, ModDataComponents.RARITY);
            if (rarityOrdinal == null || rarityOrdinal >= Rarity.LEGENDARY.ordinal()) {
                continue;
            }
            RpgItemDataBridge.set(stack, ModDataComponents.RARITY, rarityOrdinal + 1);
            return;
        }
    }
}
