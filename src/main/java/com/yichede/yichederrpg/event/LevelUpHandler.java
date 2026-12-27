package com.yichede.yichederrpg.event;

import com.yichede.yichederrpg.YiCheDeRPG;
import com.yichede.yichederrpg.job.ClassQuestManager;
import com.yichede.yichederrpg.platform.RpgPlayerBridge;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerXpEvent;

@EventBusSubscriber(modid = YiCheDeRPG.MOD_ID)
public class LevelUpHandler {
    
    @SubscribeEvent(priority = net.neoforged.bus.api.EventPriority.LOWEST)
    public static void onPlayerLevelUp(PlayerXpEvent.LevelChange event) {
        // 只在等級提升時觸發（不包括降級）
        if (event.getLevels() <= 0) {
            return;
        }
        
        if (event.getEntity() instanceof ServerPlayer player) {
            ServerLevel level = (ServerLevel) player.level();
            
            // NeoForge fires this event before committing the new level; grant the target budget once.
            var container = RpgPlayerBridge.attributes(player);
            int beforePoints = container.getAvailablePoints();
            int targetLevel = (int) Math.min(500L, (long) player.experienceLevel + event.getLevels());
            PlayerLevelCapHandler.normalizeUpcomingLevelBudget(player, targetLevel);
            container.markAllDirty();
            int actualGained = Math.max(0, container.getAvailablePoints() - beforePoints);
            // 通知玩家
            if (actualGained > 0) {
                com.yichede.yichederrpg.platform.RpgPlayerBridge.sendClientMessage(player, 
                        net.minecraft.network.chat.Component.translatable("message.yichederrpg.level_up_points", actualGained),
                        false); // 顯示在聊天窗
            }
            
            // ⭐ 升級特效（輕量級，不消耗效能）
            
            // 1. 音效：經驗球收集音效（原版音效，性能友好）
            level.playSound(null, player.getX(), player.getY(), player.getZ(), 
                SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 1.0F, 1.0F);
            
            // 2. 粒子效果：魔法爆裂效果（少量粒子，不卡頓）
            // 在玩家周圍生成圓形粒子
            for (int i = 0; i < 20; i++) {
                double angle = Math.toRadians(i * 18); // 每18度一個粒子
                double offsetX = Math.cos(angle) * 0.5;
                double offsetZ = Math.sin(angle) * 0.5;
                
                level.sendParticles(ParticleTypes.END_ROD,
                    player.getX() + offsetX, 
                    player.getY() + 1.0, 
                    player.getZ() + offsetZ,
                    1, // 粒子數量（每個位置只生成1個）
                    0, 0.1, 0, // 速度
                    0.05 // 擴散範圍
                );
            }
            
            // 3. 向上噴射的金色粒子（少量）
            for (int i = 0; i < 10; i++) {
                level.sendParticles(ParticleTypes.GLOW,
                    player.getX(), 
                    player.getY() + 0.1, 
                    player.getZ(),
                    1,
                    0.3, 0.1, 0.3, // 隨機分散
                    0.2 // 向上速度
                );
            }
            
            YiCheDeRPG.LOGGER.info("玩家 {} 升至 {} 級！", player.getName().getString(), 
                targetLevel);
        }
    }
}




