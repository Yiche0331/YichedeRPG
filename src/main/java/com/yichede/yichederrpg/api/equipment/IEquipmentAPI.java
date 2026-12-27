package com.yichede.yichederrpg.api.equipment;

import com.yichede.yichederrpg.api.Rarity;
import net.minecraft.world.item.ItemStack;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface IEquipmentAPI {
    
    // ==================== Affix registration ====================
    
    void registerAffix(Affix affix);
    
    Optional<Affix> getAffix(String affixId);
    
    Collection<Affix> getAllAffixes();
    
    List<AffixInstance> getAffixes(ItemStack equipment);
    
    void addAffix(ItemStack equipment, AffixInstance affix);
    
    void removeAffix(ItemStack equipment, String affixId);
    
    void clearAffixes(ItemStack equipment);
    
    // Comment removed: encoding was corrupted.
    
    Rarity getRarity(ItemStack equipment);
    
    void setRarity(ItemStack equipment, Rarity rarity);
    
    boolean isRPGEquipment(ItemStack stack);
    
    // ==================== Reforge ====================
    
    void reforge(ItemStack equipment);
    
    void generateRandomAffixes(ItemStack equipment, Rarity rarity);
    
    // ==================== Equipment type detection ====================
    
    EquipmentType getEquipmentType(ItemStack stack);
    
    void registerEquipmentTypeMapping(String itemId, EquipmentType type);


    boolean isValidWeapon(ItemStack stack);
}

