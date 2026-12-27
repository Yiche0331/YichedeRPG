package com.yichede.yichederrpg.debug;

import com.yichede.yichederrpg.YiCheDeRPG;
import com.yichede.yichederrpg.api.RPGSystemAPI;
import com.yichede.yichederrpg.platform.RpgPlayerBridge;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;

public class RPGSystemDiagnostics {
    
    // Collect the previous tick only after all Post listeners (including visual batching) completed.
    @SubscribeEvent(priority = net.neoforged.bus.api.EventPriority.HIGHEST)
    public static void onTick(net.neoforged.neoforge.event.tick.ServerTickEvent.Pre event) {
        RpgPerformance.finishTick();
    }

    @SubscribeEvent
    public static void onStop(net.neoforged.neoforge.event.server.ServerStoppedEvent event) {
        RpgPerformance.stop();
        RpgPerformance.clear();
    }

    @SubscribeEvent
    public static void onPlayerLogin(PlayerEvent.PlayerLoggedInEvent event) {
        Player player = event.getEntity();
        
        if (player.level().isClientSide()) {
            return;
        }
        
        YiCheDeRPG.LOGGER.info("========== RPG 系統診斷 ==========");
        
        // 檢查 API 註冊
        YiCheDeRPG.LOGGER.info("▶ API 註冊狀態:");
        checkAPI("屬性系統", RPGSystemAPI.getAttributeAPI().isPresent());
        checkAPI("資源系統", RPGSystemAPI.getResourceAPI().isPresent());
        checkAPI("技能系統", RPGSystemAPI.getSkillAPI().isPresent());
        checkAPI("裝備系統", RPGSystemAPI.getEquipmentAPI().isPresent());
        checkAPI("怪物系統", RPGSystemAPI.getMonsterAPI().isPresent());
        checkAPI("任務系統", RPGSystemAPI.getQuestAPI().isPresent());
        checkAPI("精煉系統", RPGSystemAPI.getRefineAPI().isPresent());
        
        // 檢查 Attachment 註冊
        YiCheDeRPG.LOGGER.info("▶ Attachment 註冊狀態:");
        try {
            boolean attrs = RpgPlayerBridge.attributesAttachmentReady();
            YiCheDeRPG.LOGGER.info("  ✓ ATTRIBUTES 已註冊: {}", attrs);
        } catch (Exception e) {
            YiCheDeRPG.LOGGER.error("  ✗ ATTRIBUTES 註冊失敗", e);
        }
        
        try {
            boolean resources = RpgPlayerBridge.resourcesAttachmentReady();
            YiCheDeRPG.LOGGER.info("  ✓ RESOURCES 已註冊: {}", resources);
        } catch (Exception e) {
            YiCheDeRPG.LOGGER.error("  ✗ RESOURCES 註冊失敗", e);
        }
        
        try {
            boolean skills = RpgPlayerBridge.skillsAttachmentReady();
            YiCheDeRPG.LOGGER.info("  ✓ SKILLS 已註冊: {}", skills);
        } catch (Exception e) {
            YiCheDeRPG.LOGGER.error("  ✗ SKILLS 註冊失敗", e);
        }
        
        try {
            boolean quests = RpgPlayerBridge.questsAttachmentReady();
            YiCheDeRPG.LOGGER.info("  ✓ QUESTS 已註冊: {}", quests);
        } catch (Exception e) {
            YiCheDeRPG.LOGGER.error("  ✗ QUESTS 註冊失敗", e);
        }
        
        // 檢查玩家數據
        YiCheDeRPG.LOGGER.info("▶ 玩家數據狀態:");
        try {
            var container = RpgPlayerBridge.attributes(player);
            double str = container.getBaseValue("strength");
            double agi = container.getBaseValue("agility");
            double vit = container.getBaseValue("vitality");
            double intel = container.getBaseValue("intelligence");
            double luk = container.getBaseValue("luck");
            
            YiCheDeRPG.LOGGER.info("  - 力量: {}", str);
            YiCheDeRPG.LOGGER.info("  - 敏捷: {}", agi);
            YiCheDeRPG.LOGGER.info("  - 體質: {}", vit);
            YiCheDeRPG.LOGGER.info("  - 智力: {}", intel);
            YiCheDeRPG.LOGGER.info("  - 幸運: {}", luk);
            
            // 檢查衍生屬性計算
            if (RPGSystemAPI.getAttributeAPI().isPresent()) {
                var api = RPGSystemAPI.getAttributeAPI().get();
                double maxHP = api.getAttribute(player, "max_health");
                double maxMP = api.getAttribute(player, "max_mana");
                double maxSP = api.getAttribute(player, "max_stamina");
                
                // Use the same registered formulas, modifiers and caps as gameplay.
                YiCheDeRPG.LOGGER.info("  - 最大生命 / 魔力 / 體力（含裝備與效果）: {} / {} / {}", maxHP, maxMP, maxSP);
            }
        } catch (Exception e) {
            YiCheDeRPG.LOGGER.error("  ✗ 讀取玩家數據失敗", e);
        }
        
        YiCheDeRPG.LOGGER.info("==================================");
    }
    
    private static void checkAPI(String name, boolean present) {
        if (present) {
            YiCheDeRPG.LOGGER.info("  ✓ {} API 已註冊", name);
        } else {
            YiCheDeRPG.LOGGER.error("  ✗ {} API 未註冊！", name);
        }
    }
}

