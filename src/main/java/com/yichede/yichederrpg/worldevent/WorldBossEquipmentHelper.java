package com.yichede.yichederrpg.worldevent;

import com.yichede.yichederrpg.attribute.AttributeTypes;
import com.yichede.yichederrpg.equipment.EquipmentLevelHelper;
import com.yichede.yichederrpg.equipment.EquipmentSetHelper;
import com.yichede.yichederrpg.equipment.FixedEquipmentBonusHelper;
import com.yichede.yichederrpg.equipment.RiftGuardianWeaponHelper;
import com.yichede.yichederrpg.firearm.registry.FirearmItems;
import com.yichede.yichederrpg.job.PlayerEffectiveLevel;
import com.yichede.yichederrpg.platform.RpgItemDataBridge;
import com.yichede.yichederrpg.registry.ModDataComponents;
import com.yichede.yichederrpg.registry.ModItems;
import com.yichede.yichederrpg.util.PlayerRewardDelivery;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import java.util.Random;

public final class WorldBossEquipmentHelper {
    public static final int WEAPON_FIRST = 0;
    public static final int WEAPON_LAST = 5;
    public static final int ARMOR_FIRST = 6;
    public static final int ARMOR_LAST = 9;
    public static final int OFFER_COUNT = 10;

    private WorldBossEquipmentHelper() {
    }

    public static int markCost(int offer) {
        return switch (offer) {
            case 0, 2, 3 -> 20;
            case 1, 4 -> 24;
            case 5 -> 22;
            case 6 -> 12;
            case 7 -> 16;
            case 8 -> 14;
            case 9 -> 10;
            default -> 0;
        };
    }

    public static Item requiredMaterial(int offer) {
        if (offer >= WEAPON_FIRST && offer <= WEAPON_LAST) {
            return ModItems.WORLD_BOSS_WEAPON_BILLET.get();
        }
        if (offer >= ARMOR_FIRST && offer <= ARMOR_LAST) {
            return ModItems.WORLD_BOSS_ARMOR_SOUL.get();
        }
        return null;
    }

    public static ItemStack displayStack(int offer) {
        Item item = offerItem(offer);
        return item == null ? ItemStack.EMPTY : new ItemStack(item);
    }

    public static int countMarks(Player player) {
        return countItem(player, ModItems.WORLD_BOSS_MARK.get());
    }

    public static int countRequiredMaterial(Player player, int offer) {
        Item material = requiredMaterial(offer);
        return material == null ? 0 : countItem(player, material);
    }

    public static boolean exchange(ServerPlayer player, int offer) {
        int marks = markCost(offer);
        Item material = requiredMaterial(offer);
        if (marks <= 0 || material == null) {
            return false;
        }
        if (!player.isCreative()
                && (countMarks(player) < marks || countItem(player, material) < 1)) {
            player.sendSystemMessage(Component.translatable("message.yichederrpg.world_boss_exchange_missing")
                    .withStyle(ChatFormatting.RED));
            return false;
        }

        int level = EquipmentLevelHelper.clampLevel(Math.max(1, PlayerEffectiveLevel.totalGrowthLevel(player)));
        ItemStack reward = createReward(offer, new Random(player.getRandom().nextLong()), level);
        if (reward.isEmpty()) {
            return false;
        }
        if (!player.isCreative()) {
            removeItem(player, ModItems.WORLD_BOSS_MARK.get(), marks);
            removeItem(player, material, 1);
        }
        PlayerRewardDelivery.giveOrDrop(player, reward);
        player.sendSystemMessage(Component.translatable("message.yichederrpg.world_boss_exchange_success",
                reward.getHoverName(), level).withStyle(ChatFormatting.GOLD));
        return true;
    }

    public static ItemStack createReward(int offer, Random random, int equipmentLevel) {
        int level = EquipmentLevelHelper.clampLevel(equipmentLevel);
        return switch (offer) {
            case 0 -> RiftGuardianWeaponHelper.createWeapon(RiftGuardianWeaponHelper.MYRIAD_TRIBULATION_SWORD, random, level);
            case 1 -> RiftGuardianWeaponHelper.createWeapon(RiftGuardianWeaponHelper.WORLDBREAKER_AXE, random, level);
            case 2 -> RiftGuardianWeaponHelper.createWeapon(RiftGuardianWeaponHelper.PHANTOM_TWIN_DAGGERS, random, level);
            case 3 -> RiftGuardianWeaponHelper.createWeapon(RiftGuardianWeaponHelper.HEAVENSTRING_BOW, random, level);
            case 4 -> RiftGuardianWeaponHelper.createWeapon(RiftGuardianWeaponHelper.STARPATH_SPIRIT_GUN, random, level);
            case 5 -> RiftGuardianWeaponHelper.createWeapon(RiftGuardianWeaponHelper.MYRIAD_ARCANE_STAFF, random, level);
            case 6, 7, 8, 9 -> createArmor(offer, random, level);
            default -> ItemStack.EMPTY;
        };
    }

    private static ItemStack createArmor(int offer, Random random, int equipmentLevel) {
        Item item = offerItem(offer);
        if (item == null) {
            return ItemStack.EMPTY;
        }
        ItemStack stack = new ItemStack(item);
        RpgItemDataBridge.set(stack, ModDataComponents.SET_ID, EquipmentSetHelper.WORLD_BOSS_SET_ID);
        RpgItemDataBridge.set(stack, ModDataComponents.SET_ARCHETYPE, EquipmentSetHelper.SetArchetype.VITALITY.id());
        RpgItemDataBridge.set(stack, ModDataComponents.SET_MATERIAL, EquipmentSetHelper.SetMaterial.NETHERITE.id());
        addArmorIdentity(stack, offer, equipmentLevel);
        RiftGuardianWeaponHelper.initializeLegendaryEquipment(stack, random, equipmentLevel,
                Component.translatable(stack.getItem().getDescriptionId()).withStyle(ChatFormatting.GOLD));
        return stack;
    }

    private static void addArmorIdentity(ItemStack stack, int offer, int level) {
        switch (offer) {
            case 6 -> FixedEquipmentBonusHelper.setBonuses(stack,
                    FixedEquipmentBonusHelper.bonus(AttributeTypes.MAX_MANA, 30.0D + level * 0.30D),
                    FixedEquipmentBonusHelper.bonus(AttributeTypes.CRIT_RATE, 3.0D + level * 0.015D));
            case 7 -> FixedEquipmentBonusHelper.setBonuses(stack,
                    FixedEquipmentBonusHelper.bonus(AttributeTypes.MAX_HEALTH, 60.0D + level * 0.80D),
                    FixedEquipmentBonusHelper.bonus(AttributeTypes.DEFENSE, 12.0D + level * 0.30D));
            case 8 -> FixedEquipmentBonusHelper.setBonuses(stack,
                    FixedEquipmentBonusHelper.bonus(AttributeTypes.MAX_STAMINA, 30.0D + level * 0.40D),
                    FixedEquipmentBonusHelper.bonus(AttributeTypes.MAGIC_DEFENSE, 10.0D + level * 0.25D));
            case 9 -> FixedEquipmentBonusHelper.setBonuses(stack,
                    FixedEquipmentBonusHelper.bonus(AttributeTypes.MOVE_SPEED, 5.0D + level * 0.01D),
                    FixedEquipmentBonusHelper.bonus(AttributeTypes.EVASION_RATE, 3.0D + level * 0.015D));
            default -> {
            }
        }
    }

    private static Item offerItem(int offer) {
        return switch (offer) {
            case 0 -> ModItems.MYRIAD_TRIBULATION_SWORD.get();
            case 1 -> ModItems.WORLDBREAKER_AXE.get();
            case 2 -> ModItems.PHANTOM_TWIN_DAGGERS.get();
            case 3 -> ModItems.HEAVENSTRING_BOW.get();
            case 4 -> FirearmItems.STARPATH_SPIRIT_GUN.get();
            case 5 -> ModItems.MYRIAD_ARCANE_STAFF.get();
            case 6 -> ModItems.MYRIAD_SOVEREIGN_HELMET.get();
            case 7 -> ModItems.MYRIAD_SOVEREIGN_CHESTPLATE.get();
            case 8 -> ModItems.MYRIAD_SOVEREIGN_LEGGINGS.get();
            case 9 -> ModItems.MYRIAD_SOVEREIGN_BOOTS.get();
            default -> null;
        };
    }

    private static int countItem(Player player, Item item) {
        int count = 0;
        for (ItemStack stack : player.getInventory().getNonEquipmentItems()) {
            if (stack.is(item)) {
                count += stack.getCount();
            }
        }
        return count;
    }

    private static void removeItem(Player player, Item item, int amount) {
        int remaining = amount;
        for (ItemStack stack : player.getInventory().getNonEquipmentItems()) {
            if (remaining <= 0) {
                break;
            }
            if (!stack.is(item)) {
                continue;
            }
            int removed = Math.min(remaining, stack.getCount());
            stack.shrink(removed);
            remaining -= removed;
        }
        player.getInventory().setChanged();
    }
}
