package com.yichede.yichederrpg.api.equipment;

import com.yichede.yichederrpg.api.Rarity;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

import java.util.List;
import java.util.Set;

public abstract class Affix {
    
    protected final Identifier id;
    protected final Component displayName;
    protected final AffixType type;
    protected final Rarity minimumRarity;
    protected final Set<EquipmentType> applicableTypes;
    protected final int weight;
    protected final int minimumEquipLevel;
    protected final int tier;
    protected final double extraPercentPerLevel;
    
    public Affix(Identifier id, Component displayName, AffixType type,
                 Rarity minimumRarity, Set<EquipmentType> applicableTypes, int weight,
                 int minimumEquipLevel, int tier, double extraPercentPerLevel) {
        this.id = id;
        this.displayName = displayName;
        this.type = type;
        this.minimumRarity = minimumRarity;
        this.applicableTypes = applicableTypes;
        this.weight = weight;
        this.minimumEquipLevel = minimumEquipLevel;
        this.tier = tier;
        this.extraPercentPerLevel = extraPercentPerLevel;
    }
    
    // ==================== 基本信息 ====================
    
    public Identifier getId() {
        return id;
    }
    
    public String getStringId() {
        return id.toString();
    }
    
    public Component getDisplayName() {
        return displayName;
    }
    
    public AffixType getType() {
        return type;
    }
    
    public Rarity getMinimumRarity() {
        return minimumRarity;
    }
    
    public Set<EquipmentType> getApplicableTypes() {
        return applicableTypes;
    }
    
    public int getWeight() {
        return weight;
    }

    public int getMinimumEquipLevel() {
        return minimumEquipLevel;
    }

    public int getTier() {
        return tier;
    }

    public double getExtraPercentPerLevel() {
        return extraPercentPerLevel;
    }
    
    // ==================== 數值相關 ====================
    
    public abstract double getMinValue();
    
    public abstract double getMaxValue();
    
    public double generateRandomValue() {
        double min = getMinValue();
        double max = getMaxValue();
        return min + Math.random() * (max - min);
    }
    
    // ==================== 效果相關 ====================
    
    public abstract void applyTooltip(ItemStack stack, double value, List<Component> tooltip);
    
    public void onDamageDealt(Player player, LivingEntity target, float damage, 
                              ItemStack weapon, double value) {}
    
    public void onDamageTaken(Player player, LivingEntity attacker, float damage, 
                              ItemStack armor, double value) {}
    
    public void onEquippedTick(Player player, ItemStack equipment, double value) {}
    
    public void getAttributeModifiers(ItemStack equipment, double value, 
                                       AttributeModifierCollector collector) {}
    
    // ==================== 檢查相關 ====================
    
    public boolean canApplyTo(ItemStack stack, EquipmentType type, Rarity rarity) {
        if (rarity.ordinal() < minimumRarity.ordinal()) {
            return false;
        }
        if (applicableTypes.isEmpty() || applicableTypes.contains(type)) {
            return true;
        }
        return applicableTypes.stream().anyMatch(group -> matchesGroup(group, type));
    }

    private boolean matchesGroup(EquipmentType group, EquipmentType type) {
        return switch (group) {
            case ARMOR -> type == EquipmentType.HELMET
                    || type == EquipmentType.CHESTPLATE
                    || type == EquipmentType.LEGGINGS
                    || type == EquipmentType.BOOTS;
            case MELEE -> type == EquipmentType.SWORD
                    || type == EquipmentType.AXE
                    || type == EquipmentType.TRIDENT
                    || type == EquipmentType.MACE;
            case RANGED -> type == EquipmentType.BOW
                    || type == EquipmentType.CROSSBOW
                    || type == EquipmentType.TRIDENT;
            case TOOL -> type == EquipmentType.PICKAXE
                    || type == EquipmentType.SHOVEL
                    || type == EquipmentType.HOE;
            default -> false;
        };
    }
    
    @FunctionalInterface
    public interface AttributeModifierCollector {
        void add(String attributeId, com.yichede.yichederrpg.api.attribute.AttributeModifier modifier);
    }
}

