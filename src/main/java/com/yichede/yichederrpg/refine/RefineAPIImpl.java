package com.yichede.yichederrpg.refine;

import com.yichede.yichederrpg.api.RPGSystemAPI;
import com.yichede.yichederrpg.api.equipment.EquipmentType;
import com.yichede.yichederrpg.api.refine.*;
import com.yichede.yichederrpg.item.BlessingScrollItem;
import com.yichede.yichederrpg.item.ProtectionScrollItem;
import com.yichede.yichederrpg.item.RefineStoneItem;
import com.yichede.yichederrpg.registry.ModDataComponents;
import com.yichede.yichederrpg.platform.RpgItemDataBridge;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

public class RefineAPIImpl implements IRefineAPI {
    
    private static final int MAX_LEVEL = 20;
    private static final int SAFE_LEVEL = 5;
    private static final int[] CHECKPOINT_LEVELS = {7, 9, 12, 15, 18};
    
    // 成功率表（從 +6 開始）
    private static final double[] SUCCESS_RATES = {
        90, 80, 70, 60, 50,  // +6 ~ +10
        40, 35, 30, 25, 20,  // +11 ~ +15
        15, 12, 10, 8, 5     // +16 ~ +20
    };

    private static final int[][] FAIL_DOWNGRADE = {
        {1, 1}, {1, 1}, {1, 1}, {1, 1}, {1, 1},  // +6 ~ +10
        {1, 1}, {1, 1}, {1, 2}, {1, 2}, {1, 2},  // +11 ~ +15
        {1, 2}, {1, 2}, {1, 2}, {1, 2}, {1, 2}   // +16 ~ +20
    };
    
    @Override
    public RefineResult refine(Player player, ItemStack equipment, ItemStack stone,
                                boolean useBlessing, boolean useProtection) {
        int currentLevel = getRefineLevel(equipment);
        int targetLevel = currentLevel + 1;
        
        if (targetLevel > MAX_LEVEL) {
            return RefineResult.failProtected(currentLevel);
        }
        
        // 檢查精煉石類型
        if (!isValidStone(stone, targetLevel)) {
            return RefineResult.failProtected(currentLevel);
        }
        
        // 安全精煉
        if (targetLevel <= SAFE_LEVEL) {
            setRefineLevel(equipment, targetLevel);
            return RefineResult.success(currentLevel, targetLevel);
        }
        
        // 計算成功率
        double successRate = getSuccessRate(equipment, targetLevel);
        if (useBlessing) {
            successRate = Math.min(100.0, successRate + 10.0);
        }
        
        if (Math.random() * 100 < successRate) {
            // 成功
            setRefineLevel(equipment, targetLevel);
            return RefineResult.success(currentLevel, targetLevel);
        } else {
            if (isCheckpointLevel(currentLevel)) {
                return RefineResult.failStable(currentLevel);
            }

            if (useProtection) {
                return RefineResult.failProtected(currentLevel);
            }

            if (useBlessing) {
                return RefineResult.failBlessed(currentLevel);
            }

            int index = targetLevel - SAFE_LEVEL - 1;
            if (index >= 0 && index < FAIL_DOWNGRADE.length) {
                int[] range = FAIL_DOWNGRADE[index];
                int downgrade = range[0] + (int) (Math.random() * (range[1] - range[0] + 1));
                int newLevel = Math.max(getCheckpointFloor(currentLevel), currentLevel - downgrade);
                setRefineLevel(equipment, newLevel);
                return RefineResult.failDowngrade(currentLevel, newLevel);
            }

            int newLevel = Math.max(getCheckpointFloor(currentLevel), currentLevel - 1);
            setRefineLevel(equipment, newLevel);
            return RefineResult.failDowngrade(currentLevel, newLevel);
        }
    }
    
    @Override
    public int getRefineLevel(ItemStack equipment) {
        return RpgItemDataBridge.getOrDefault(equipment, ModDataComponents.REFINE_LEVEL, 0);
    }
    
    @Override
    public void setRefineLevel(ItemStack equipment, int level) {
        RpgItemDataBridge.set(equipment, ModDataComponents.REFINE_LEVEL, Math.max(0, Math.min(level, MAX_LEVEL)));
        RpgItemDataBridge.set(equipment, ModDataComponents.IS_RPG_EQUIPMENT, true);
    }
    
    @Override
    public double getSuccessRate(ItemStack equipment, int targetLevel) {
        if (targetLevel <= SAFE_LEVEL) {
            return 100.0;
        }
        
        int index = targetLevel - SAFE_LEVEL - 1;
        if (index >= 0 && index < SUCCESS_RATES.length) {
            return SUCCESS_RATES[index];
        }
        
        return 5.0;
    }
    
    @Override
    public RefineBonus getRefineBonus(ItemStack equipment) {
        int level = getRefineLevel(equipment);
        if (level <= 0) {
            return RefineBonus.NONE;
        }
        
        var equipmentAPI = RPGSystemAPI.getEquipmentAPI();
        if (equipmentAPI.isEmpty()) {
            return RefineBonus.NONE;
        }
        
        EquipmentType type = equipmentAPI.get().getEquipmentType(equipment);
        
        if (type.isWeapon()) {
            return RefineBonus.forWeapon(level);
        } else if (type.isArmor()) {
            return RefineBonus.forArmor(level);
        }
        
        return RefineBonus.NONE;
    }
    
    @Override
    public int getMaxRefineLevel() {
        return MAX_LEVEL;
    }
    
    @Override
    public int getSafeRefineLevel() {
        return SAFE_LEVEL;
    }

    @Override
    public int getNextStableRefineLevel(int currentLevel) {
        if (currentLevel < SAFE_LEVEL) {
            return SAFE_LEVEL;
        }
        for (int checkpoint : CHECKPOINT_LEVELS) {
            if (checkpoint > currentLevel) {
                return checkpoint;
            }
        }
        return -1;
    }

    @Override
    public int getHighestStableRefineLevel() {
        return Math.max(SAFE_LEVEL, CHECKPOINT_LEVELS[CHECKPOINT_LEVELS.length - 1]);
    }
    
    @Override
    public boolean isRefineStone(ItemStack stack) {
        return stack.getItem() instanceof RefineStoneItem;
    }
    
    @Override
    public RefineStoneType getRefineStoneType(ItemStack stack) {
        if (stack.getItem() instanceof RefineStoneItem item) {
            return item.getType();
        }
        return null;
    }

    @Override
    public boolean isBlessingScroll(ItemStack stack) {
        return stack.getItem() instanceof BlessingScrollItem;
    }
    
    @Override
    public boolean isProtectionScroll(ItemStack stack) {
        return stack.getItem() instanceof ProtectionScrollItem;
    }
    
    @Override
    public boolean canRefine(ItemStack equipment) {
        var equipmentAPI = RPGSystemAPI.getEquipmentAPI();
        if (equipmentAPI.isEmpty()) {
            return false;
        }
        
        EquipmentType type = equipmentAPI.get().getEquipmentType(equipment);
        return type.isWeapon() || type.isArmor();
    }
    
    private boolean isValidStone(ItemStack stone, int targetLevel) {
        RefineStoneType type = getRefineStoneType(stone);
        return type != null && type.canRefineToLevel(targetLevel);
    }

    private boolean isCheckpointLevel(int currentLevel) {
        for (int checkpoint : CHECKPOINT_LEVELS) {
            if (currentLevel == checkpoint) {
                return true;
            }
        }
        return false;
    }

    private int getCheckpointFloor(int currentLevel) {
        int floor = 0;
        for (int checkpoint : CHECKPOINT_LEVELS) {
            if (currentLevel > checkpoint) {
                floor = checkpoint;
            }
        }
        return floor;
    }
}

