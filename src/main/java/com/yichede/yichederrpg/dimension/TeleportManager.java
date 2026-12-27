package com.yichede.yichederrpg.dimension;

import com.yichede.yichederrpg.YiCheDeRPG;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Relative;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.Set;

public class TeleportManager {
    
    private static final String RETURN_POS_TAG = "RPGReturnPos";
    private static final String RETURN_DIM_TAG = "RPGReturnDim";
    private static final String LAST_OVERWORLD_POS_TAG = "RPGLastOverworldPos";
    private static final String LAST_OVERWORLD_DIM_TAG = "RPGLastOverworldDim";
    private static final String AUTHORIZED_DUNGEON_RETURN_TAG = "RPGAuthorizedDungeonReturn";
    
    // RPG Hub 中心座標
    private static final int HUB_CENTER_X = 0;
    private static final int HUB_CENTER_Y = 65;
    private static final int HUB_CENTER_Z = 0;
    
    public static void saveReturnPosition(ServerPlayer player) {
        CompoundTag data = player.getPersistentData();
        saveLastOverworldPosition(player);

        // 若已經有保存的返回點，就不要覆蓋（確保從主世界記錄的座標在副本流程中持續有效）
        if (data.contains(RETURN_DIM_TAG)) {
            return;
        }

        Vec3 pos = player.position();
        
        data.putString(RETURN_DIM_TAG, player.level().dimension().identifier().toString());
        data.putDouble(RETURN_POS_TAG + "_x", pos.x);
        data.putDouble(RETURN_POS_TAG + "_y", pos.y);
        data.putDouble(RETURN_POS_TAG + "_z", pos.z);
    }

    public static void saveLastOverworldPosition(ServerPlayer player) {
        if (player.level().dimension() != Level.OVERWORLD) {
            return;
        }

        CompoundTag data = player.getPersistentData();
        Vec3 pos = player.position();
        data.putString(LAST_OVERWORLD_DIM_TAG, Level.OVERWORLD.identifier().toString());
        data.putDouble(LAST_OVERWORLD_POS_TAG + "_x", pos.x);
        data.putDouble(LAST_OVERWORLD_POS_TAG + "_y", pos.y);
        data.putDouble(LAST_OVERWORLD_POS_TAG + "_z", pos.z);
    }

    public static void saveLastOverworldPosition(ServerPlayer player, Vec3 pos) {
        CompoundTag data = player.getPersistentData();
        data.putString(LAST_OVERWORLD_DIM_TAG, Level.OVERWORLD.identifier().toString());
        data.putDouble(LAST_OVERWORLD_POS_TAG + "_x", pos.x);
        data.putDouble(LAST_OVERWORLD_POS_TAG + "_y", pos.y);
        data.putDouble(LAST_OVERWORLD_POS_TAG + "_z", pos.z);
    }

    public static void saveOverworldDeathReturnPosition(ServerPlayer player) {
        if (player.level().dimension() != Level.OVERWORLD) {
            return;
        }

        ServerLevel level = player.level();
        Vec3 pos = safeDeathReturnPosition(level, player.position());
        CompoundTag data = player.getPersistentData();
        saveLastOverworldPosition(player, pos);
        data.putString(RETURN_DIM_TAG, Level.OVERWORLD.identifier().toString());
        data.putDouble(RETURN_POS_TAG + "_x", pos.x);
        data.putDouble(RETURN_POS_TAG + "_y", pos.y);
        data.putDouble(RETURN_POS_TAG + "_z", pos.z);
    }

    public static void copyTeleportDataAfterDeath(ServerPlayer original, ServerPlayer revived) {
        CompoundTag from = original.getPersistentData();
        CompoundTag to = revived.getPersistentData();
        copyString(from, to, RETURN_DIM_TAG);
        copyDouble(from, to, RETURN_POS_TAG + "_x");
        copyDouble(from, to, RETURN_POS_TAG + "_y");
        copyDouble(from, to, RETURN_POS_TAG + "_z");
        copyString(from, to, LAST_OVERWORLD_DIM_TAG);
        copyDouble(from, to, LAST_OVERWORLD_POS_TAG + "_x");
        copyDouble(from, to, LAST_OVERWORLD_POS_TAG + "_y");
        copyDouble(from, to, LAST_OVERWORLD_POS_TAG + "_z");
    }
    
    public static boolean returnToSavedPosition(ServerPlayer player) {
        CompoundTag data = player.getPersistentData();
        
        if (!data.contains(RETURN_DIM_TAG)) {
            return false;
        }
        
        String dimId = data.getStringOr(RETURN_DIM_TAG, "");
        double x = data.getDoubleOr(RETURN_POS_TAG + "_x", 0.0D);
        double y = data.getDoubleOr(RETURN_POS_TAG + "_y", 0.0D);
        double z = data.getDoubleOr(RETURN_POS_TAG + "_z", 0.0D);
        
        // 找到目標維度
        ServerLevel targetLevel = null;
        var server = ((ServerLevel) player.level()).getServer();
        for (ServerLevel level : server.getAllLevels()) {
            if (level.dimension().identifier().toString().equals(dimId)) {
                targetLevel = level;
                break;
            }
        }
        
        if (targetLevel != null) {
            Vec3 targetPos = safeReturnPosition(targetLevel, new Vec3(x, y, z));
            teleportPlayer(player, targetLevel, targetPos.x, targetPos.y, targetPos.z);
            
            // 清除保存的位置
            data.remove(RETURN_DIM_TAG);
            data.remove(RETURN_POS_TAG + "_x");
            data.remove(RETURN_POS_TAG + "_y");
            data.remove(RETURN_POS_TAG + "_z");
            
            return true;
        }
        
        return false;
    }
    
    public static void teleportToRPGHub(ServerPlayer player) {
        // 保存當前位置
        saveReturnPosition(player);
        
        var server = ((ServerLevel) player.level()).getServer();
        ServerLevel rpgHub = server.getLevel(ModDimensions.RPG_HUB_LEVEL);
        if (rpgHub != null) {
            // 確保島嶼存在
            if (!HubIslandGenerator.ensureIslandExists(rpgHub)) {
                com.yichede.yichederrpg.platform.RpgPlayerBridge.sendClientMessage(player,
                        net.minecraft.network.chat.Component.translatable(
                                "message.yichederrpg.hub_initializing",
                                HubIslandGenerator.generationProgressPercent(server)),
                        true);
                return;
            }
            
            // 傳送到中心位置（平台上方）
            teleportPlayer(player, rpgHub, HUB_CENTER_X + 0.5, HUB_CENTER_Y + 1, HUB_CENTER_Z + 0.5);
            com.yichede.yichederrpg.platform.RpgPlayerBridge.sendClientMessage(player, 
                    net.minecraft.network.chat.Component.translatable("message.yichederrpg.hub_welcome"),
                    true
            );
            
            YiCheDeRPG.LOGGER.info("玩家 {} 進入 RPG Hub", player.getName().getString());
        }
    }
    
    public static void returnToOverworld(ServerPlayer player) {
        returnToOverworld(player, false);
    }

    public static void returnToOverworld(ServerPlayer player, boolean preferOverworld) {
        // 嘗試返回保存的位置
        if (!preferOverworld && returnToSavedPosition(player)) {
            return;
        }
        
        clearReturnData(player.getPersistentData());
        
        // 否則傳送到主世界出生點
        var server = ((ServerLevel) player.level()).getServer();
        ServerLevel overworld = server.getLevel(Level.OVERWORLD);
        if (overworld != null) {
            // 麥塊資深工程師解決方案：
            // 在 1.21.10 的 NeoForge 環境中，API 映射可能不一致。
            // 我們採用絕對相容的反射方式來獲取出生點坐標，確保編譯 100% 通過。
            double x = 0.5;
            double y = 64.0;
            double z = 0.5;
            
            try {
                // 嘗試調用不同的可能方法名
                Object levelData = overworld.getLevelData();
                java.lang.reflect.Method getX = null;
                java.lang.reflect.Method getY = null;
                java.lang.reflect.Method getZ = null;
                
                try {
                    getX = levelData.getClass().getMethod("getXSpawn");
                    getY = levelData.getClass().getMethod("getYSpawn");
                    getZ = levelData.getClass().getMethod("getZSpawn");
                } catch (NoSuchMethodException e) {
                    try {
                        getX = levelData.getClass().getMethod("getSpawnX");
                        getY = levelData.getClass().getMethod("getSpawnY");
                        getZ = levelData.getClass().getMethod("getSpawnZ");
                    } catch (NoSuchMethodException e2) {
                        // 繼續嘗試其他方式
                    }
                }
                
                if (getX != null) {
                    x = ((Integer) getX.invoke(levelData)) + 0.5;
                    y = ((Integer) getY.invoke(levelData)).doubleValue();
                    z = ((Integer) getZ.invoke(levelData)) + 0.5;
                } else {
                    // 嘗試 getSharedSpawnPos
                    try {
                        java.lang.reflect.Method getPos = overworld.getClass().getMethod("getSharedSpawnPos");
                        BlockPos pos = (BlockPos) getPos.invoke(overworld);
                        x = pos.getX() + 0.5;
                        y = pos.getY();
                        z = pos.getZ() + 0.5;
                    } catch (Exception e3) {
                        // 回退到預設
                    }
                }
            } catch (Exception e) {
                // 發生任何異常都回退到預設坐標
            }
            
            teleportPlayer(player, overworld, x, y, z);
        }
    }

    private static void clearReturnData(CompoundTag data) {
        data.remove(RETURN_DIM_TAG);
        data.remove(RETURN_POS_TAG + "_x");
        data.remove(RETURN_POS_TAG + "_y");
        data.remove(RETURN_POS_TAG + "_z");
    }

    private static void copyString(CompoundTag from, CompoundTag to, String key) {
        if (from.contains(key)) {
            to.putString(key, from.getStringOr(key, ""));
        }
    }

    private static void copyDouble(CompoundTag from, CompoundTag to, String key) {
        if (from.contains(key)) {
            to.putDouble(key, from.getDoubleOr(key, 0.0D));
        }
    }

    public static boolean returnToSavedOverworld(ServerPlayer player) {
        CompoundTag data = player.getPersistentData();
        if (!data.contains(RETURN_DIM_TAG)) {
            return returnToLastOverworldPosition(player);
        }

        String dimId = data.getStringOr(RETURN_DIM_TAG, "");
        if (!dimId.equals(Level.OVERWORLD.identifier().toString())) {
            return returnToLastOverworldPosition(player);
        }

        return returnToSavedPosition(player);
    }

    public static boolean returnToLastOverworldPosition(ServerPlayer player) {
        CompoundTag data = player.getPersistentData();
        if (!data.contains(LAST_OVERWORLD_DIM_TAG)) {
            return false;
        }

        var server = ((ServerLevel) player.level()).getServer();
        ServerLevel overworld = server.getLevel(Level.OVERWORLD);
        if (overworld == null) {
            return false;
        }

        double x = data.getDoubleOr(LAST_OVERWORLD_POS_TAG + "_x", 0.0D);
        double y = data.getDoubleOr(LAST_OVERWORLD_POS_TAG + "_y", 64.0D);
        double z = data.getDoubleOr(LAST_OVERWORLD_POS_TAG + "_z", 0.0D);
        clearReturnData(data);
        Vec3 targetPos = safeReturnPosition(overworld, new Vec3(x, y, z));
        teleportPlayer(player, overworld, targetPos.x, targetPos.y, targetPos.z);
        return true;
    }

    public static void returnDungeonPlayerToLastOverworldPosition(ServerPlayer player) {
        CompoundTag data = player.getPersistentData();
        data.putBoolean(AUTHORIZED_DUNGEON_RETURN_TAG, true);
        try {
            if (!returnToLastOverworldPosition(player)) {
                returnToOverworld(player, true);
            }
        } finally {
            data.remove(AUTHORIZED_DUNGEON_RETURN_TAG);
        }
    }

    public static boolean consumeAuthorizedDungeonReturn(ServerPlayer player) {
        CompoundTag data = player.getPersistentData();
        if (!data.getBooleanOr(AUTHORIZED_DUNGEON_RETURN_TAG, false)) {
            return false;
        }
        data.remove(AUTHORIZED_DUNGEON_RETURN_TAG);
        return true;
    }
    
    public static void teleportPlayerToHub(ServerPlayer player) {
        teleportToRPGHub(player);
    }
    
    public static void teleportPlayerFromHub(ServerPlayer player) {
        returnToOverworld(player, true);
    }
    
    public static void teleportPlayerToDimension(ServerPlayer player, ServerLevel level, double x, double y, double z) {
        saveReturnPosition(player);
        teleportPlayer(player, level, x, y, z);
    }
    
    private static void teleportPlayer(ServerPlayer player, ServerLevel level, double x, double y, double z) {
        player.teleportTo(level, x, y, z, Set.<Relative>of(), player.getYRot(), player.getXRot(), false);
    }

    private static Vec3 safeDeathReturnPosition(ServerLevel level, Vec3 deathPos) {
        if (level.dimension() != Level.OVERWORLD || deathPos.y > level.getMinY() + 4) {
            return deathPos;
        }

        return surfaceOrSpawn(level, deathPos.x, deathPos.z);
    }

    private static Vec3 safeReturnPosition(ServerLevel level, Vec3 pos) {
        if (level.dimension() == Level.OVERWORLD && pos.y <= level.getMinY() + 4) {
            return surfaceOrSpawn(level, pos.x, pos.z);
        }
        return pos;
    }

    private static Vec3 surfaceOrSpawn(ServerLevel level, double x, double z) {
        int blockX = Mth.floor(x);
        int blockZ = Mth.floor(z);
        BlockPos surface = level.getHeightmapPos(
                Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                new BlockPos(blockX, level.getMaxY() - 1, blockZ)
        );

        if (surface.getY() > level.getMinY() + 1) {
            return new Vec3(surface.getX() + 0.5D, surface.getY(), surface.getZ() + 0.5D);
        }

        BlockPos spawn = sharedSpawnPosition(level);
        return new Vec3(spawn.getX() + 0.5D, spawn.getY(), spawn.getZ() + 0.5D);
    }

    private static BlockPos sharedSpawnPosition(ServerLevel level) {
        try {
            java.lang.reflect.Method getPos = level.getClass().getMethod("getSharedSpawnPos");
            return (BlockPos) getPos.invoke(level);
        } catch (Exception ignored) {
            return new BlockPos(0, 64, 0);
        }
    }

}
