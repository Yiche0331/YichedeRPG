package com.yichede.yichederrpg.dimension;

import com.yichede.yichederrpg.YiCheDeRPG;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.entity.boss.enderdragon.phases.EnderDragonPhase;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.dimension.end.EnderDragonFight;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.EntityTickEvent;

@EventBusSubscriber(modid = YiCheDeRPG.MOD_ID)
public class EndDragonHandler {
    
    // 終界主島範圍：中心 (0, 0)，半徑 1024 格
    private static final int MAIN_ISLAND_CENTER_X = 0;
    private static final int MAIN_ISLAND_CENTER_Z = 0;
    private static final int MAIN_ISLAND_RADIUS = 1024;
    private static final double MAIN_ISLAND_RADIUS_SQ = MAIN_ISLAND_RADIUS * MAIN_ISLAND_RADIUS;
    
    // 終界龍生成 Y 座標
    private static final int DRAGON_SPAWN_Y = 128;
    
    @SubscribeEvent
    public static void onPlayerEnterEnd(PlayerEvent.PlayerChangedDimensionEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }
        
        if (event.getTo() != Level.END) {
            return;
        }
        
        if (!(player.level() instanceof ServerLevel endLevel)) {
            return;
        }
        
        // 延遲執行，確保玩家已經完全傳送到終界
        endLevel.getServer().execute(() -> {
            ensureDragonExists(endLevel);
        });
    }
    
    private static void ensureDragonExists(ServerLevel endLevel) {
        // 檢查是否已經有終界龍存在
        if (hasEnderDragon(endLevel)) {
            YiCheDeRPG.LOGGER.debug("終界中已存在終界龍，跳過生成");
            return;
        }
        
        BlockPos origin = BlockPos.ZERO;
        
        try {
            // 確保區塊已載入
            BlockPos spawnPos = new BlockPos(origin.getX(), DRAGON_SPAWN_Y, origin.getZ());
            endLevel.getChunkAt(spawnPos);
            
            // 獲取終界龍戰鬥管理器（可能為 null，但不影響生成）
            EnderDragonFight dragonFight = endLevel.getDragonFight();
            
            // 生成終界龍
            EnderDragon dragon = EntityTypes.ENDER_DRAGON.create(endLevel, EntitySpawnReason.EVENT);
            if (dragon != null) {
                if (dragonFight != null) {
                    dragon.setDragonFight(dragonFight);
                }
                dragon.setFightOrigin(origin);
                dragon.getPhaseManager().setPhase(EnderDragonPhase.HOLDING_PATTERN);
                
                // 設置位置（主島中心上方）
                dragon.snapTo(
                    origin.getX(),
                    DRAGON_SPAWN_Y,
                    origin.getZ(),
                    endLevel.getRandom().nextFloat() * 360.0F,
                    0.0F
                );
                
                endLevel.addFreshEntity(dragon);
                YiCheDeRPG.LOGGER.info("已在終界生成新的終界龍");
            }
        } catch (Exception e) {
            YiCheDeRPG.LOGGER.error("生成終界龍失敗", e);
        }
    }
    
    private static boolean hasEnderDragon(ServerLevel endLevel) {
        return !endLevel.getEntitiesOfClass(
            EnderDragon.class,
            net.minecraft.world.phys.AABB.ofSize(
                new net.minecraft.world.phys.Vec3(MAIN_ISLAND_CENTER_X, DRAGON_SPAWN_Y, MAIN_ISLAND_CENTER_Z),
                MAIN_ISLAND_RADIUS * 2,
                DRAGON_SPAWN_Y * 2,
                MAIN_ISLAND_RADIUS * 2
            ),
            dragon -> !dragon.isRemoved()
        ).isEmpty();
    }
    
    @SubscribeEvent
    public static void onDragonTick(EntityTickEvent.Post event) {
        if (!(event.getEntity() instanceof EnderDragon dragon)) {
            return;
        }
        
        if (dragon.level().isClientSide()) {
            return;
        }
        
        if (!(dragon.level() instanceof ServerLevel level)) {
            return;
        }
        
        if (level.dimension() != Level.END) {
            return;
        }
        
        // 檢查終界龍是否在主島範圍內
        double dx = dragon.getX() - MAIN_ISLAND_CENTER_X;
        double dz = dragon.getZ() - MAIN_ISLAND_CENTER_Z;
        double distSq = dx * dx + dz * dz;
        
        // 如果超出範圍，將終界龍拉回主島邊界
        if (distSq > MAIN_ISLAND_RADIUS_SQ) {
            // 計算單位向量指向中心
            double dist = Math.sqrt(distSq);
            double normalizedDx = dx / dist;
            double normalizedDz = dz / dist;
            
            // 將終界龍移動到邊界上（稍微向內一點，避免反覆觸發）
            double targetX = MAIN_ISLAND_CENTER_X + normalizedDx * (MAIN_ISLAND_RADIUS - 10);
            double targetZ = MAIN_ISLAND_CENTER_Z + normalizedDz * (MAIN_ISLAND_RADIUS - 10);
            double targetY = dragon.getY();
            
            // 直接設置位置（對於終界龍，這是安全的）
            dragon.setPos(targetX, targetY, targetZ);
            
            YiCheDeRPG.LOGGER.debug("終界龍超出主島範圍，已拉回至 ({}, {}, {})", targetX, targetY, targetZ);
        }
    }
}

