package com.yichede.yichederrpg.attribute;

import com.yichede.yichederrpg.api.attribute.AttributeDefinition;
import com.yichede.yichederrpg.api.attribute.AttributeModifier;
import com.yichede.yichederrpg.api.attribute.IAttributeAPI;
import com.yichede.yichederrpg.platform.RpgPlayerBridge;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.effect.MobEffects;

import java.util.Collection;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

@SuppressWarnings("null")
public class AttributeAPIImpl implements IAttributeAPI {
    
    private final Map<String, AttributeDefinition> definitions = new ConcurrentHashMap<>();
    
    // ==================== 屬性值操作 ====================
    
    @Override
    public double getAttribute(Player player, String attributeId) {
        AttributeContainer container = getContainer(player);
        AttributeDefinition def = definitions.get(attributeId);
        
        // 處理衍生屬性
        if (def != null && def.isDerived()) {
            return calculateDerivedAttribute(player, def);
        }
        
        return container.getValue(attributeId, def);
    }
    
    @Override
    public double getBaseAttribute(Player player, String attributeId) {
        return getContainer(player).getBaseValue(attributeId);
    }
    
    @Override
    public void setBaseAttribute(Player player, String attributeId, double value) {
        getContainer(player).setBaseValue(attributeId, value);
    }
    
    @Override
    public void addModifier(Player player, String attributeId, AttributeModifier modifier) {
        getContainer(player).addModifier(attributeId, modifier);
    }
    
    @Override
    public void removeModifier(Player player, String attributeId, Identifier modifierId) {
        getContainer(player).removeModifier(attributeId, modifierId);
    }
    
    // ==================== 屬性點操作 ====================
    
    @Override
    public int getAvailablePoints(Player player) {
        return getContainer(player).getAvailablePoints();
    }
    
    @Override
    public boolean allocatePoint(Player player, String attributeId, int amount) {
        AttributeDefinition def = definitions.get(attributeId);
        if (def == null || !def.isPrimary()) {
            return false;
        }
        
        AttributeContainer container = getContainer(player);
        if (amount <= 0 || container.getAvailablePoints() < amount) {
            return false;
        }
        
        container.spendPoints(amount);
        container.addBaseValue(attributeId, amount);
        container.markAllDirty(); // 連帶衍生屬性重新計算（含物攻/攻速/移速）
        return true;
    }

    public void applyImmediateHealth(Player player) {
        var vanillaMax = player.getAttribute(Attributes.MAX_HEALTH);
        if (vanillaMax == null) {
            return;
        }

        double oldMax = vanillaMax.getBaseValue();
        double newMax = getAttribute(player, AttributeTypes.MAX_HEALTH);
        if (Math.abs(oldMax - newMax) <= 0.001D) {
            return;
        }

        float oldHealth = player.getHealth();
        vanillaMax.setBaseValue(newMax);
        if (oldHealth <= 0.0F) {
            return;
        }
        if (newMax > oldMax) {
            player.setHealth((float) Math.min(newMax, oldHealth + (newMax - oldMax)));
        } else if (oldHealth > newMax) {
            player.setHealth((float) newMax);
        }
    }
    
    @Override
    public void resetAttributes(Player player) {
        getContainer(player).reset(definitions);
    }
    
    // ==================== 屬性註冊 ====================
    
    @Override
    public void registerAttribute(AttributeDefinition definition) {
        definitions.put(definition.id(), definition);
    }
    
    @Override
    public Optional<AttributeDefinition> getAttributeDefinition(String attributeId) {
        return Optional.ofNullable(definitions.get(attributeId));
    }
    
    @Override
    public Collection<String> getRegisteredAttributes() {
        return definitions.keySet();
    }
    
    @Override
    public void recalculateAll(Player player) {
        getContainer(player).markAllDirty();
    }
    
    // ==================== 內部方法 ====================

    private double getDynamicValue(AttributeContainer container, String attributeId, AttributeDefinition definition, double base) {
        double additive = 0;
        double multiplyBase = 0;
        double multiplyTotal = 1;
        double multiplyFinal = 1;
        for (AttributeModifier mod : container.getModifiers(attributeId)) {
            switch (mod.operation()) {
                case ADDITIVE -> additive += mod.value();
                case MULTIPLY_BASE -> multiplyBase += mod.value();
                case MULTIPLY_TOTAL -> multiplyTotal *= mod.value();
                case MULTIPLY_FINAL -> multiplyFinal *= mod.value();
            }
        }
        double result = (base + additive) * (1 + multiplyBase) * multiplyTotal * multiplyFinal;
        return definition != null ? definition.clamp(result) : result;
    }
    
    private AttributeContainer getContainer(Player player) {
        return RpgPlayerBridge.attributes(player);
    }
    
    private double calculateDerivedAttribute(Player player, AttributeDefinition def) {
        AttributeContainer container = getContainer(player);
        
        // Both the panel and mitigation use the same defense value, including vitality and modifiers once.
        if (AttributeTypes.PHYSICAL_REDUCTION.equals(def.id())) {
            double defense = getAttribute(player, AttributeTypes.DEFENSE);
            double potionBonus = getDefensePotionBonus(player);
            double baseReduction = calcDiminishingReduction(defense + potionBonus);
            return container.getValueWithBase(def.id(), baseReduction, def);
        }
        if (AttributeTypes.MAGIC_REDUCTION.equals(def.id())) {
            double magicDefense = getAttribute(player, AttributeTypes.MAGIC_DEFENSE);
            double potionBonus = getMagicPotionBonus(player);
            double baseReduction = calcDiminishingReduction(magicDefense + potionBonus);
            return container.getValueWithBase(def.id(), baseReduction, def);
        }
        if (AttributeTypes.DEFENSE.equals(def.id())) {
            double armor = player.getArmorValue(); // 原版盔甲 1:1 納入防禦
            double vitality = container.getValue(AttributeTypes.VITALITY, definitions.get(AttributeTypes.VITALITY));
            double base = armor + vitality + container.getBaseValue(def.id());
            return getDynamicValue(container, def.id(), def, base);
        }
        if (AttributeTypes.MAGIC_DEFENSE.equals(def.id())) {
            double intelligence = container.getValue(AttributeTypes.INTELLIGENCE, definitions.get(AttributeTypes.INTELLIGENCE));
            double base = intelligence + container.getBaseValue(def.id());
            return getDynamicValue(container, def.id(), def, base);
        }
        if (AttributeTypes.EVASION_RATE.equals(def.id())) {
            double agility = container.getValue(AttributeTypes.AGILITY, definitions.get(AttributeTypes.AGILITY));
            double luck = container.getValue(AttributeTypes.LUCK, definitions.get(AttributeTypes.LUCK));
            double base = com.yichede.yichederrpg.progression.CombatBalance.evasion(agility, luck);
            return container.getValueWithBase(def.id(), base, def);
        }

        // Primary-stat contribution diminishes smoothly; equipment modifiers retain their original units.
        String primary = switch (def.id()) {
            case AttributeTypes.ATTACK_SPEED, AttributeTypes.MOVE_SPEED -> AttributeTypes.AGILITY;
            case AttributeTypes.CRIT_RATE, AttributeTypes.CRIT_DAMAGE -> AttributeTypes.LUCK;
            case AttributeTypes.COOLDOWN_REDUCTION -> AttributeTypes.INTELLIGENCE;
            default -> null;
        };
        if (primary != null) {
            double rating = container.getValue(primary, definitions.get(primary));
            double base = switch (def.id()) {
                case AttributeTypes.ATTACK_SPEED -> com.yichede.yichederrpg.progression.CombatBalance.attackSpeed(rating);
                case AttributeTypes.MOVE_SPEED -> com.yichede.yichederrpg.progression.CombatBalance.moveSpeed(rating);
                case AttributeTypes.CRIT_RATE -> com.yichede.yichederrpg.progression.CombatBalance.criticalChance(rating);
                case AttributeTypes.CRIT_DAMAGE -> com.yichede.yichederrpg.progression.CombatBalance.criticalDamage(rating);
                default -> com.yichede.yichederrpg.progression.CombatBalance.cooldown(rating);
            };
            return container.getValueWithBase(def.id(), base, def);
        }
        
        String formula = def.formula();
        if (formula == null) {
            return def.defaultValue();
        }
        
        // 簡單的公式解析
        // 支援格式：數字 + (屬性 * 係數)
        double result = 0;
        
        try {
            // 解析公式，例如：20 + (vitality * 4)
            String[] parts = formula.split("\\+");
            for (String part : parts) {
                part = part.trim();
                if (part.contains("*")) {
                    // 乘法表達式
                    String[] mulParts = part.replace("(", "").replace(")", "").split("\\*");
                    String attrName = mulParts[0].trim();
                    double multiplier = Double.parseDouble(mulParts[1].trim());
                    AttributeDefinition baseDef = definitions.get(attrName);
                    double attrValue = baseDef != null
                            ? getContainer(player).getValue(attrName, baseDef) // 使用總值（含裝備/詞綴修飾）
                            : getBaseAttribute(player, attrName);
                    result += attrValue * multiplier;
                } else {
                    // 常數
                    result += Double.parseDouble(part);
                }
            }
        } catch (Exception e) {
            result = def.defaultValue();
        }
        
        // 應用修改器（基礎值為公式結果）
        return container.getValueWithBase(def.id(), result, def);
    }
    
    private double calcDiminishingReduction(double rating) {
        // Smooth rating curve; no early hard plateau from primary stats alone.
        return DefenseUtils.calcDiminishingReduction(rating, 90.0);
    }
    
    private double getDefensePotionBonus(Player player) {
        // 使用 Resistance 作為泛用防禦藥水來源，每級提供少量防禦值
        int level = player.getEffect(MobEffects.RESISTANCE) != null
                ? player.getEffect(MobEffects.RESISTANCE).getAmplifier() + 1
                : 0;
        return level * 8.0;
    }
    
    private double getMagicPotionBonus(Player player) {
        // 若未有專用魔法藥水，暫時共用 Resistance，後續可換成自訂效果
        int level = player.getEffect(MobEffects.RESISTANCE) != null
                ? player.getEffect(MobEffects.RESISTANCE).getAmplifier() + 1
                : 0;
        return level * 6.0;
    }
    
    public Map<String, AttributeDefinition> getDefinitions() {
        return definitions;
    }
}

