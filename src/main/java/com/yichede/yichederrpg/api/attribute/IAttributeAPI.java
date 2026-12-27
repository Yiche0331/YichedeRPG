package com.yichede.yichederrpg.api.attribute;

import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Player;

import java.util.Collection;
import java.util.Optional;

public interface IAttributeAPI {
    
    double getAttribute(Player player, String attributeId);
    
    double getBaseAttribute(Player player, String attributeId);
    
    void setBaseAttribute(Player player, String attributeId, double value);
    
    void addModifier(Player player, String attributeId, AttributeModifier modifier);
    
    void removeModifier(Player player, String attributeId, Identifier modifierId);
    
    int getAvailablePoints(Player player);
    
    boolean allocatePoint(Player player, String attributeId, int amount);
    
    void resetAttributes(Player player);
    
    void registerAttribute(AttributeDefinition definition);
    
    Optional<AttributeDefinition> getAttributeDefinition(String attributeId);
    
    Collection<String> getRegisteredAttributes();
    
    void recalculateAll(Player player);
}

