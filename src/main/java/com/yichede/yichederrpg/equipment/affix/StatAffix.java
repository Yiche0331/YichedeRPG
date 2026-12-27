package com.yichede.yichederrpg.equipment.affix;

import com.yichede.yichederrpg.YiCheDeRPG;
import com.yichede.yichederrpg.api.Rarity;
import com.yichede.yichederrpg.api.equipment.Affix;
import com.yichede.yichederrpg.api.equipment.AffixType;
import com.yichede.yichederrpg.api.equipment.EquipmentType;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;

import java.util.List;
import java.util.Set;

public class StatAffix extends Affix {
    
    private final String attributeId;
    private final double minValue;
    private final double maxValue;
    private final boolean isPercentage;
    
    public StatAffix(String id, String displayName, AffixType type,
                     Rarity minimumRarity, Set<EquipmentType> applicableTypes,
                     int weight, String attributeId, double minValue, double maxValue, boolean isPercentage) {
        super(
                Identifier.fromNamespaceAndPath(YiCheDeRPG.MOD_ID, id),
                Component.translatable("affix.yichederrpg." + id),
                type,
                minimumRarity,
                applicableTypes,
                weight,
                calculateDefaultMinEquipLevel(minimumRarity),
                minimumRarity.ordinal(),
                0.0
        );
        this.attributeId = attributeId;
        this.minValue = minValue;
        this.maxValue = maxValue;
        this.isPercentage = isPercentage;
    }

    private static int calculateDefaultMinEquipLevel(Rarity rarity) {
        return Math.max(1, rarity.ordinal() * 5);
    }
    
    @Override
    public double getMinValue() {
        return minValue;
    }
    
    @Override
    public double getMaxValue() {
        return maxValue;
    }
    
    public String getAttributeId() {
        return attributeId;
    }
    
    public boolean isPercentage() {
        return isPercentage;
    }
    
    @Override
    public void applyTooltip(ItemStack stack, double value, List<Component> tooltip) {
        String valueStr;
        if (isPercentage) {
            valueStr = String.format("+%.1f%%", value * 100);
        } else if (displaysAsPercentPoints(attributeId)) {
            valueStr = String.format("+%.1f%%", value);
        } else {
            valueStr = String.format("+%.0f", value);
        }
        
        Component attrName = getAttributeDisplayName(attributeId);
        ChatFormatting color = getAttributeColor(attributeId);
        
        tooltip.add(Component.translatable("tooltip.yichederrpg.affix.stat", displayName)
                .withStyle(ChatFormatting.GRAY)
                .append(Component.translatable("tooltip.yichederrpg.affix.stat_value", valueStr, attrName)
                        .withStyle(color)));
    }
    
    @Override
    public void getAttributeModifiers(ItemStack equipment, double value, AttributeModifierCollector collector) {
        var modifier = new com.yichede.yichederrpg.api.attribute.AttributeModifier(
                Identifier.fromNamespaceAndPath(YiCheDeRPG.MOD_ID, "affix_" + id.getPath()),
                value,
                isPercentage ? com.yichede.yichederrpg.api.attribute.AttributeModifier.Operation.MULTIPLY_BASE 
                            : com.yichede.yichederrpg.api.attribute.AttributeModifier.Operation.ADDITIVE,
                0  // 優先級
        );
        collector.add(attributeId, modifier);
    }

    private boolean displaysAsPercentPoints(String attrId) {
        return "bow_draw_speed".equals(attrId);
    }
    
    private Component getAttributeDisplayName(String attrId) {
        return switch (attrId) {
            case "strength" -> Component.translatable("attribute.yichederrpg.strength");
            case "agility" -> Component.translatable("attribute.yichederrpg.agility");
            case "vitality" -> Component.translatable("attribute.yichederrpg.vitality");
            case "intelligence" -> Component.translatable("attribute.yichederrpg.intelligence");
            case "luck" -> Component.translatable("attribute.yichederrpg.luck");
            case "max_health" -> Component.translatable("attribute.yichederrpg.max_health");
            case "max_mana" -> Component.translatable("attribute.yichederrpg.max_mana");
            case "max_stamina" -> Component.translatable("attribute.yichederrpg.max_stamina");
            case "physical_attack" -> Component.translatable("attribute.yichederrpg.physical_attack");
            case "magic_attack" -> Component.translatable("attribute.yichederrpg.magic_attack");
            case "crit_rate" -> Component.translatable("attribute.yichederrpg.crit_rate");
            case "crit_damage" -> Component.translatable("attribute.yichederrpg.crit_damage");
            case "evasion_rate" -> Component.translatable("attribute.yichederrpg.evasion_rate");
            case "physical_reduction" -> Component.translatable("attribute.yichederrpg.physical_reduction");
            case "magic_reduction" -> Component.translatable("attribute.yichederrpg.magic_reduction");
            case "defense" -> Component.translatable("attribute.yichederrpg.defense");
            case "physical_lifesteal" -> Component.translatable("attribute.yichederrpg.physical_lifesteal");
            case "magic_lifesteal" -> Component.translatable("attribute.yichederrpg.magic_lifesteal");
            case "global_lifesteal" -> Component.translatable("attribute.yichederrpg.global_lifesteal");
            case "physical_penetration" -> Component.translatable("attribute.yichederrpg.physical_penetration");
            case "magic_penetration" -> Component.translatable("attribute.yichederrpg.magic_penetration");
            case "thorns" -> Component.translatable("attribute.yichederrpg.thorns");
            case "magic_defense" -> Component.translatable("attribute.yichederrpg.magic_defense");
            case "attack_speed" -> Component.translatable("attribute.yichederrpg.attack_speed");
            case "move_speed" -> Component.translatable("attribute.yichederrpg.move_speed");
            case "cooldown_reduction" -> Component.translatable("attribute.yichederrpg.cooldown_reduction");
            case "ranged_damage" -> Component.translatable("attribute.yichederrpg.ranged_damage");
            case "bow_draw_speed" -> Component.translatable("attribute.yichederrpg.bow_draw_speed");
            case "melee_damage" -> Component.translatable("attribute.yichederrpg.melee_damage");
            case "magic_damage" -> Component.translatable("attribute.yichederrpg.magic_damage");
            default -> Component.literal(attrId);
        };
    }
    
    private ChatFormatting getAttributeColor(String attrId) {
        return switch (attrId) {
            case "strength", "physical_attack" -> ChatFormatting.RED;
            case "agility", "evasion_rate" -> ChatFormatting.GREEN;
            case "vitality", "max_health", "max_stamina" -> ChatFormatting.GOLD;
            case "intelligence", "magic_attack", "max_mana" -> ChatFormatting.BLUE;
            case "luck" -> ChatFormatting.LIGHT_PURPLE;
            case "crit_rate", "crit_damage" -> ChatFormatting.YELLOW;
            default -> ChatFormatting.WHITE;
        };
    }
}

