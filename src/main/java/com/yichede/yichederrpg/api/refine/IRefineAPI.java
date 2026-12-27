package com.yichede.yichederrpg.api.refine;

import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

public interface IRefineAPI {
    
    RefineResult refine(Player player, ItemStack equipment, ItemStack stone,
                        boolean useBlessing, boolean useProtection);
    
    int getRefineLevel(ItemStack equipment);
    
    void setRefineLevel(ItemStack equipment, int level);
    
    double getSuccessRate(ItemStack equipment, int targetLevel);
    
    RefineBonus getRefineBonus(ItemStack equipment);
    
    int getMaxRefineLevel();
    
    int getSafeRefineLevel();

    int getNextStableRefineLevel(int currentLevel);

    int getHighestStableRefineLevel();
    
    boolean isRefineStone(ItemStack stack);
    
    RefineStoneType getRefineStoneType(ItemStack stack);
    
    boolean isBlessingScroll(ItemStack stack);
    
    boolean isProtectionScroll(ItemStack stack);
    
    boolean canRefine(ItemStack equipment);
}

