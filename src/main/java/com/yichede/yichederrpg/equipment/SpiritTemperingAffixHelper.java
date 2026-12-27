package com.yichede.yichederrpg.equipment;

import com.yichede.yichederrpg.api.Rarity;
import com.yichede.yichederrpg.api.equipment.Affix;
import com.yichede.yichederrpg.api.equipment.AffixInstance;
import com.yichede.yichederrpg.api.equipment.EquipmentType;
import com.yichede.yichederrpg.api.equipment.IEquipmentAPI;
import com.yichede.yichederrpg.config.RPGConfig;
import com.yichede.yichederrpg.registry.ModItems;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

public final class SpiritTemperingAffixHelper {
    private static final Set<String> TEMPERING_EXCLUSIVE_AFFIXES = Set.of(
            "yichederrpg:storm_strike",
            "yichederrpg:bow_volley",
            "yichederrpg:storm_wrath",
            "yichederrpg:bow_hailstorm",
            "yichederrpg:arcane_leech"
    );

    private SpiritTemperingAffixHelper() {
    }

    public static boolean isTemperingExclusive(Affix affix) {
        return affix != null && TEMPERING_EXCLUSIVE_AFFIXES.contains(affix.getStringId());
    }

    public static boolean isTemperingExclusive(String affixId) {
        return TEMPERING_EXCLUSIVE_AFFIXES.contains(affixId);
    }

    public static boolean isSupportedWeapon(IEquipmentAPI equipmentAPI, ItemStack weapon) {
        return !weapon.isEmpty() && isSupportedWeaponType(equipmentAPI.getEquipmentType(weapon));
    }

    public static boolean hasTemperingAffix(IEquipmentAPI equipmentAPI, ItemStack weapon) {
        return equipmentAPI.getAffixes(weapon).stream()
                .map(AffixInstance::affixId)
                .anyMatch(SpiritTemperingAffixHelper::isTemperingExclusive);
    }

    public static Item costItemFor(Rarity rarity) {
        return switch (rarity) {
            case RARE -> ModItems.MID_SPIRIT_STONE.get();
            case EPIC -> ModItems.HIGH_SPIRIT_STONE.get();
            case LEGENDARY -> ModItems.PEAK_SPIRIT_STONE.get();
            default -> null;
        };
    }

    public static Item requiredCostItem(IEquipmentAPI equipmentAPI, ItemStack weapon) {
        if (weapon.isEmpty()) {
            return null;
        }
        return costItemFor(equipmentAPI.getRarity(weapon));
    }

    public static boolean isTemperingCostItem(ItemStack stack) {
        return stack.is(ModItems.MID_SPIRIT_STONE.get())
                || stack.is(ModItems.HIGH_SPIRIT_STONE.get())
                || stack.is(ModItems.PEAK_SPIRIT_STONE.get());
    }

    public static boolean hasRequiredCost(IEquipmentAPI equipmentAPI, ItemStack weapon, ItemStack costStack) {
        Item costItem = requiredCostItem(equipmentAPI, weapon);
        return costItem != null && costStack.is(costItem) && costStack.getCount() >= 1;
    }

    public static List<Affix> candidatesFor(IEquipmentAPI equipmentAPI, ItemStack weapon) {
        if (weapon.isEmpty()) {
            return List.of();
        }
        EquipmentType type = equipmentAPI.getEquipmentType(weapon);
        if (!isSupportedWeaponType(type)) {
            return List.of();
        }
        Rarity rarity = equipmentAPI.getRarity(weapon);
        int equipmentLevel = Math.max(1, EquipmentLevelHelper.getTotalGrowthLevel(weapon));
        return equipmentAPI.getAllAffixes().stream()
                .filter(SpiritTemperingAffixHelper::isTemperingExclusive)
                .filter(affix -> affix.canApplyTo(weapon, type, rarity))
                .filter(affix -> equipmentLevel >= affix.getMinimumEquipLevel())
                .toList();
    }

    public static Result temperWeapon(IEquipmentAPI equipmentAPI, Player player, ItemStack weapon) {
        if (weapon.isEmpty()) {
            return Result.fail("message.yichederrpg.spirit_tempering_table.need_weapon");
        }

        EquipmentType type = equipmentAPI.getEquipmentType(weapon);
        if (!isSupportedWeaponType(type)) {
            return Result.fail("message.yichederrpg.spirit_tempering_table.invalid_weapon");
        }

        if (hasTemperingAffix(equipmentAPI, weapon)) {
            return Result.fail("message.yichederrpg.spirit_tempering_table.already_tempered");
        }

        Rarity rarity = equipmentAPI.getRarity(weapon);
        Item costItem = costItemFor(rarity);
        if (costItem == null) {
            return Result.fail("message.yichederrpg.spirit_tempering_table.rarity_too_low");
        }

        List<Affix> candidates = candidatesFor(equipmentAPI, weapon);
        if (candidates.isEmpty()) {
            return Result.fail("message.yichederrpg.spirit_tempering_table.no_candidate");
        }

        if (!player.getAbilities().instabuild && !consumeItem(player, costItem, 1)) {
            return Result.fail("message.yichederrpg.spirit_tempering_table.need_cost",
                    Component.translatable(costItem.getDescriptionId()));
        }

        return applyRandomTempering(equipmentAPI, player, weapon, candidates);
    }

    public static Result temperWeapon(IEquipmentAPI equipmentAPI, Player player, ItemStack weapon, ItemStack costStack) {
        if (weapon.isEmpty()) {
            return Result.fail("message.yichederrpg.spirit_tempering_table.need_weapon");
        }

        EquipmentType type = equipmentAPI.getEquipmentType(weapon);
        if (!isSupportedWeaponType(type)) {
            return Result.fail("message.yichederrpg.spirit_tempering_table.invalid_weapon");
        }

        if (hasTemperingAffix(equipmentAPI, weapon)) {
            return Result.fail("message.yichederrpg.spirit_tempering_table.already_tempered");
        }

        Rarity rarity = equipmentAPI.getRarity(weapon);
        Item costItem = costItemFor(rarity);
        if (costItem == null) {
            return Result.fail("message.yichederrpg.spirit_tempering_table.rarity_too_low");
        }

        List<Affix> candidates = candidatesFor(equipmentAPI, weapon);
        if (candidates.isEmpty()) {
            return Result.fail("message.yichederrpg.spirit_tempering_table.no_candidate");
        }

        if (!player.getAbilities().instabuild) {
            if (!costStack.is(costItem) || costStack.getCount() < 1) {
                return Result.fail("message.yichederrpg.spirit_tempering_table.need_cost",
                        Component.translatable(costItem.getDescriptionId()));
            }
            costStack.shrink(1);
        }

        return applyRandomTempering(equipmentAPI, player, weapon, candidates);
    }

    private static Result applyRandomTempering(IEquipmentAPI equipmentAPI, Player player, ItemStack weapon, List<Affix> candidates) {
        int equipmentLevel = Math.max(1, EquipmentLevelHelper.getTotalGrowthLevel(weapon));
        Affix selected = selectWeighted(candidates, player.getRandom());
        double bonusPercent = calculateBonusPercent(selected, equipmentLevel);
        equipmentAPI.addAffix(weapon, AffixInstance.random(selected, equipmentLevel, bonusPercent));
        return Result.success(selected.getDisplayName());
    }

    public static void playSuccessEffects(ServerLevel level, double x, double y, double z) {
        level.playSound(null, x, y, z, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.BLOCKS, 0.9F, 1.35F);
        level.playSound(null, x, y, z, SoundEvents.ENCHANTMENT_TABLE_USE, SoundSource.BLOCKS, 0.65F, 1.2F);
    }

    private static boolean isSupportedWeaponType(EquipmentType type) {
        return type == EquipmentType.SWORD ||
                type == EquipmentType.AXE ||
                type == EquipmentType.BOW ||
                type == EquipmentType.CROSSBOW ||
                type == EquipmentType.TRIDENT ||
                type == EquipmentType.MACE ||
                type == EquipmentType.MELEE ||
                type == EquipmentType.RANGED ||
                type == EquipmentType.OTHER;
    }

    private static Affix selectWeighted(List<Affix> candidates, RandomSource random) {
        int totalWeight = candidates.stream().mapToInt(affix -> Math.max(1, affix.getWeight())).sum();
        int roll = random.nextInt(Math.max(1, totalWeight));
        int cursor = 0;
        for (Affix affix : candidates) {
            cursor += Math.max(1, affix.getWeight());
            if (roll < cursor) {
                return affix;
            }
        }
        return candidates.get(candidates.size() - 1);
    }

    private static double calculateBonusPercent(Affix affix, int equipmentLevel) {
        int baseLevel = Math.max(1, affix.getMinimumEquipLevel());
        int levelDelta = Math.max(0, equipmentLevel - baseLevel);
        double configBonus = RPGConfig.INSTANCE.bonusPercentPerEquipLevel.get();
        return levelDelta * (configBonus + affix.getExtraPercentPerLevel());
    }

    private static boolean consumeItem(Player player, Item item, int count) {
        int remaining = count;
        for (ItemStack stack : player.getInventory().getNonEquipmentItems()) {
            if (remaining <= 0) {
                break;
            }
            if (!stack.is(item)) {
                continue;
            }
            int consumed = Math.min(remaining, stack.getCount());
            stack.shrink(consumed);
            remaining -= consumed;
        }
        for (ItemStack stack : java.util.List.of(player.getOffhandItem())) {
            if (remaining <= 0) {
                break;
            }
            if (!stack.is(item)) {
                continue;
            }
            int consumed = Math.min(remaining, stack.getCount());
            stack.shrink(consumed);
            remaining -= consumed;
        }
        player.getInventory().setChanged();
        return remaining <= 0;
    }

    public record Result(boolean success, String messageKey, List<Component> args, Component affixName) {
        static Result success(Component affixName) {
            return new Result(true, "message.yichederrpg.spirit_tempering_table.success", List.of(), affixName);
        }

        static Result fail(String key, Component... args) {
            return new Result(false, key, new ArrayList<>(List.of(args)), Component.empty());
        }

        public Component message() {
            if (success) {
                return Component.translatable(messageKey, affixName).withStyle(ChatFormatting.AQUA);
            }
            return Component.translatable(messageKey, args.toArray()).withStyle(ChatFormatting.YELLOW);
        }
    }
}
