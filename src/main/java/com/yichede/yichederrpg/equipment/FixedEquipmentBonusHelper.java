package com.yichede.yichederrpg.equipment;

import com.yichede.yichederrpg.YiCheDeRPG;
import com.yichede.yichederrpg.api.attribute.AttributeModifier;
import com.yichede.yichederrpg.attribute.AttributeContainer;
import com.yichede.yichederrpg.attribute.AttributeTypes;
import com.yichede.yichederrpg.registry.ModDataComponents;
import com.yichede.yichederrpg.platform.RpgItemDataBridge;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public final class FixedEquipmentBonusHelper {
    private FixedEquipmentBonusHelper() {
    }

    public record Bonus(String attributeId, double value) {
    }

    public static Bonus bonus(String attributeId, double value) {
        return new Bonus(attributeId, value);
    }

    public static void setBonuses(ItemStack stack, Bonus... bonuses) {
        List<String> ids = new ArrayList<>();
        List<Double> values = new ArrayList<>();
        for (Bonus bonus : bonuses) {
            if (bonus == null || bonus.attributeId() == null || bonus.attributeId().isBlank() || bonus.value() == 0.0D) {
                continue;
            }
            ids.add(bonus.attributeId());
            values.add(bonus.value());
        }
        RpgItemDataBridge.set(stack, ModDataComponents.FIXED_BONUS_IDS, ids);
        RpgItemDataBridge.set(stack, ModDataComponents.FIXED_BONUS_VALUES, values);
    }

    public static boolean hasBonuses(ItemStack stack) {
        List<String> ids = RpgItemDataBridge.getOrDefault(stack, ModDataComponents.FIXED_BONUS_IDS, List.of());
        List<Double> values = RpgItemDataBridge.getOrDefault(stack, ModDataComponents.FIXED_BONUS_VALUES, List.of());
        for (int i = 0; i < ids.size(); i++) {
            String attributeId = ids.get(i);
            double value = i < values.size() ? values.get(i) : 0.0D;
            if (attributeId != null && !attributeId.isBlank() && value != 0.0D) {
                return true;
            }
        }
        return false;
    }

    public static void applyModifiers(AttributeContainer container, ItemStack stack, int slotIndex, double modifierScale) {
        List<String> ids = RpgItemDataBridge.getOrDefault(stack, ModDataComponents.FIXED_BONUS_IDS, List.of());
        List<Double> values = RpgItemDataBridge.getOrDefault(stack, ModDataComponents.FIXED_BONUS_VALUES, List.of());
        for (int i = 0; i < ids.size(); i++) {
            String attributeId = ids.get(i);
            double value = i < values.size() ? values.get(i) : 0.0D;
            if (attributeId == null || attributeId.isBlank() || value == 0.0D) {
                continue;
            }
            Identifier id = Identifier.fromNamespaceAndPath(YiCheDeRPG.MOD_ID,
                    "fixed_bonus_" + sanitize(attributeId) + "_s" + slotIndex + "_" + i);
            container.addModifier(attributeId, AttributeModifier.additive(id, value * modifierScale));
        }
        EquipmentProfileStatHelper.identityBonus(stack)
                .filter(bonus -> !hasAttribute(ids, values, bonus.attributeId()))
                .ifPresent(bonus -> {
                    Identifier id = Identifier.fromNamespaceAndPath(YiCheDeRPG.MOD_ID,
                            "fixed_bonus_profile_identity_s" + slotIndex);
                    container.addModifier(bonus.attributeId(),
                            AttributeModifier.additive(id, bonus.value() * modifierScale));
                });
    }

    public static List<Component> buildTooltip(ItemStack stack) {
        List<String> ids = RpgItemDataBridge.getOrDefault(stack, ModDataComponents.FIXED_BONUS_IDS, List.of());
        List<Double> values = RpgItemDataBridge.getOrDefault(stack, ModDataComponents.FIXED_BONUS_VALUES, List.of());
        List<Component> lines = new ArrayList<>();
        for (int i = 0; i < ids.size(); i++) {
            String attributeId = ids.get(i);
            double value = i < values.size() ? values.get(i) : 0.0D;
            if (attributeId == null || attributeId.isBlank() || value == 0.0D) {
                continue;
            }
            lines.add(Component.literal("  +" + formatValue(attributeId, value) + " ")
                    .append(attributeName(attributeId))
                    .withStyle(attributeColor(attributeId)));
        }
        EquipmentProfileStatHelper.identityBonus(stack)
                .filter(bonus -> !hasAttribute(ids, values, bonus.attributeId()))
                .ifPresent(bonus -> lines.add(Component.literal("  +" + formatValue(bonus.attributeId(), bonus.value()) + " ")
                        .append(attributeName(bonus.attributeId()))
                        .withStyle(attributeColor(bonus.attributeId()))));
        return lines;
    }

    private static boolean hasAttribute(List<String> ids, List<Double> values, String targetAttributeId) {
        for (int i = 0; i < ids.size(); i++) {
            String attributeId = ids.get(i);
            double value = i < values.size() ? values.get(i) : 0.0D;
            if (targetAttributeId.equals(attributeId) && value != 0.0D) {
                return true;
            }
        }
        return false;
    }

    public static Component attributeName(String attributeId) {
        return switch (attributeId) {
            case AttributeTypes.STRENGTH -> Component.translatable("attribute.yichederrpg.strength");
            case AttributeTypes.AGILITY -> Component.translatable("attribute.yichederrpg.agility");
            case AttributeTypes.VITALITY -> Component.translatable("attribute.yichederrpg.vitality");
            case AttributeTypes.INTELLIGENCE -> Component.translatable("attribute.yichederrpg.intelligence");
            case AttributeTypes.LUCK -> Component.translatable("attribute.yichederrpg.luck");
            case AttributeTypes.MAX_HEALTH -> Component.translatable("attribute.yichederrpg.max_health");
            case AttributeTypes.MAX_MANA -> Component.translatable("attribute.yichederrpg.max_mana");
            case AttributeTypes.MAX_STAMINA -> Component.translatable("attribute.yichederrpg.max_stamina");
            case AttributeTypes.PHYSICAL_ATTACK -> Component.translatable("attribute.yichederrpg.physical_attack");
            case AttributeTypes.MAGIC_ATTACK -> Component.translatable("attribute.yichederrpg.magic_attack");
            case AttributeTypes.EVASION_RATE -> Component.translatable("attribute.yichederrpg.evasion_rate");
            case AttributeTypes.DEFENSE -> Component.translatable("attribute.yichederrpg.defense");
            case AttributeTypes.PHYSICAL_REDUCTION -> Component.translatable("attribute.yichederrpg.physical_reduction");
            case AttributeTypes.PHYSICAL_LIFESTEAL -> Component.translatable("attribute.yichederrpg.physical_lifesteal");
            case AttributeTypes.MAGIC_LIFESTEAL -> Component.translatable("attribute.yichederrpg.magic_lifesteal");
            case AttributeTypes.GLOBAL_LIFESTEAL -> Component.translatable("attribute.yichederrpg.global_lifesteal");
            case AttributeTypes.PHYSICAL_PENETRATION -> Component.translatable("attribute.yichederrpg.physical_penetration");
            case AttributeTypes.MAGIC_PENETRATION -> Component.translatable("attribute.yichederrpg.magic_penetration");
            case AttributeTypes.THORNS -> Component.translatable("attribute.yichederrpg.thorns");
            case AttributeTypes.MAGIC_DEFENSE -> Component.translatable("attribute.yichederrpg.magic_defense");
            case AttributeTypes.MAGIC_REDUCTION -> Component.translatable("attribute.yichederrpg.magic_reduction");
            case AttributeTypes.ATTACK_SPEED -> Component.translatable("attribute.yichederrpg.attack_speed");
            case AttributeTypes.MOVE_SPEED -> Component.translatable("attribute.yichederrpg.move_speed");
            case AttributeTypes.CRIT_RATE -> Component.translatable("attribute.yichederrpg.crit_rate");
            case AttributeTypes.CRIT_DAMAGE -> Component.translatable("attribute.yichederrpg.crit_damage");
            case AttributeTypes.COOLDOWN_REDUCTION -> Component.translatable("attribute.yichederrpg.cooldown_reduction");
            case AttributeTypes.BOW_DRAW_SPEED -> Component.translatable("attribute.yichederrpg.bow_draw_speed");
            default -> Component.literal(attributeId);
        };
    }

    private static String formatValue(String attributeId, double value) {
        if (isPercentPointAttribute(attributeId)) {
            return formatDecimal(value) + "%";
        }
        return formatDecimal(value);
    }

    private static boolean isPercentPointAttribute(String attributeId) {
        return AttributeTypes.ATTACK_SPEED.equals(attributeId)
                || AttributeTypes.MOVE_SPEED.equals(attributeId)
                || AttributeTypes.EVASION_RATE.equals(attributeId)
                || AttributeTypes.CRIT_RATE.equals(attributeId)
                || AttributeTypes.CRIT_DAMAGE.equals(attributeId)
                || AttributeTypes.COOLDOWN_REDUCTION.equals(attributeId)
                || AttributeTypes.BOW_DRAW_SPEED.equals(attributeId)
                || AttributeTypes.PHYSICAL_REDUCTION.equals(attributeId)
                || AttributeTypes.MAGIC_REDUCTION.equals(attributeId)
                || AttributeTypes.PHYSICAL_LIFESTEAL.equals(attributeId)
                || AttributeTypes.MAGIC_LIFESTEAL.equals(attributeId)
                || AttributeTypes.GLOBAL_LIFESTEAL.equals(attributeId)
                || AttributeTypes.PHYSICAL_PENETRATION.equals(attributeId)
                || AttributeTypes.MAGIC_PENETRATION.equals(attributeId)
                || AttributeTypes.THORNS.equals(attributeId);
    }

    private static ChatFormatting attributeColor(String attributeId) {
        return switch (attributeId) {
            case AttributeTypes.STRENGTH, AttributeTypes.PHYSICAL_ATTACK, AttributeTypes.PHYSICAL_PENETRATION -> ChatFormatting.RED;
            case AttributeTypes.AGILITY, AttributeTypes.MOVE_SPEED, AttributeTypes.BOW_DRAW_SPEED,
                    AttributeTypes.EVASION_RATE -> ChatFormatting.GREEN;
            case AttributeTypes.VITALITY, AttributeTypes.MAX_HEALTH, AttributeTypes.MAX_STAMINA,
                    AttributeTypes.DEFENSE, AttributeTypes.PHYSICAL_REDUCTION -> ChatFormatting.GOLD;
            case AttributeTypes.INTELLIGENCE, AttributeTypes.MAGIC_ATTACK, AttributeTypes.MAX_MANA,
                    AttributeTypes.MAGIC_DEFENSE, AttributeTypes.MAGIC_REDUCTION,
                    AttributeTypes.MAGIC_PENETRATION -> ChatFormatting.BLUE;
            case AttributeTypes.LUCK -> ChatFormatting.LIGHT_PURPLE;
            case AttributeTypes.CRIT_RATE, AttributeTypes.CRIT_DAMAGE, AttributeTypes.THORNS -> ChatFormatting.YELLOW;
            case AttributeTypes.PHYSICAL_LIFESTEAL, AttributeTypes.MAGIC_LIFESTEAL,
                    AttributeTypes.GLOBAL_LIFESTEAL -> ChatFormatting.DARK_PURPLE;
            default -> ChatFormatting.WHITE;
        };
    }

    private static String formatDecimal(double value) {
        if (Math.abs(value - Math.rint(value)) < 0.0001D) {
            return String.format(Locale.ROOT, "%.0f", value);
        }
        return String.format(Locale.ROOT, "%.1f", value);
    }

    private static String sanitize(String attributeId) {
        return attributeId.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9_./-]", "_").replace('/', '_');
    }
}
