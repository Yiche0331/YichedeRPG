package com.yichede.yichederrpg.quest;

import com.yichede.yichederrpg.YiCheDeRPG;
import com.yichede.yichederrpg.api.quest.Quest;
import com.yichede.yichederrpg.api.quest.QuestType;
import com.yichede.yichederrpg.platform.RpgPlayerBridge;
import com.yichede.yichederrpg.platform.RpgRegistryBridge;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.player.ItemEntityPickupEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public class QuestEventHandler {
    
    private final QuestAPIImpl api;
    private final Map<UUID, Integer> inventoryFingerprints = new HashMap<>();
    
    public QuestEventHandler(QuestAPIImpl api) {
        this.api = api;
    }
    
    @SubscribeEvent
    public void onPlayerClone(PlayerEvent.Clone event) {
        if (event.isWasDeath()) {
            QuestContainer oldContainer = RpgPlayerBridge.quests(event.getOriginal());
            QuestContainer newContainer = RpgPlayerBridge.quests(event.getEntity());
            newContainer.copyFrom(oldContainer);
        }
    }
    
    @SubscribeEvent
    public void onPlayerLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            api.getDailyQuests(player);
            com.yichede.yichederrpg.network.packet.quest.SyncQuestsPacket.sync(player);
            inventoryFingerprints.put(player.getUUID(), inventoryFingerprint(player));
        }
    }

    @SubscribeEvent
    public void onPlayerTick(PlayerTickEvent.Post event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            // 每 20 tick 檢查一次 (約 1 秒)
            if (player.tickCount % 20 == 0) {
                QuestContainer container = RpgPlayerBridge.quests(player);
                long now = System.currentTimeMillis();
                long diff = now - container.getLastRefreshTime();
                boolean synced = false;
                
                // 使用與 API 一致的 1 秒緩衝判斷
                long refreshThreshold = QuestConfig.Time.REFRESH_INTERVAL_MILLIS - QuestConfig.Time.REFRESH_CHECK_BUFFER_MILLIS;
                if (diff >= refreshThreshold || container.getLastRefreshTime() == 0) {
                    YiCheDeRPG.LOGGER.info("[任務刷新] 伺服器巡檢觸發: 玩家={}, diff={}ms, 上次刷新={}", 
                            player.getName().getString(), diff, container.getLastRefreshTime());
                    api.getDailyQuests(player); // 觸發刷新邏輯
                    com.yichede.yichederrpg.network.packet.quest.SyncQuestsPacket.sync(player); // 強制同步
                    synced = true;
                }
                if (!synced && QuestProgressHelper.hasInventorySensitiveQuest(container)) {
                    int fingerprint = inventoryFingerprint(player);
                    Integer previous = inventoryFingerprints.put(player.getUUID(), fingerprint);
                    if (previous == null || previous.intValue() != fingerprint) {
                        com.yichede.yichederrpg.network.packet.quest.SyncQuestsPacket.sync(player);
                    }
                }
            }
        }
    }

    @SubscribeEvent
    public void onPlayerLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        inventoryFingerprints.remove(event.getEntity().getUUID());
    }

    private int inventoryFingerprint(ServerPlayer player) {
        int result = 1;
        for (int slot = 0; slot < player.getInventory().getContainerSize(); slot++) {
            ItemStack stack = player.getInventory().getItem(slot);
            ItemStack normalized = stack.copy();
            if (!normalized.isEmpty() && normalized.isDamageableItem()) {
                normalized.setDamageValue(0);
            }
            result = 31 * result + ItemStack.hashItemAndComponents(normalized);
            result = 31 * result + stack.getCount();
        }
        return result;
    }

    @SubscribeEvent
    public void onLivingDeath(LivingDeathEvent event) {
        if (event.getSource().getEntity() instanceof Player player) {
            if (player.level().isClientSide()) return;
            handleQuestProgress(player, event);
        }
    }

    @SubscribeEvent
    public void onItemPickup(ItemEntityPickupEvent.Post event) {
        Player player = event.getPlayer();
        if (player.level().isClientSide()) return;
        handleQuestProgress(player, event);
    }

    @SubscribeEvent
    public void onDimensionChange(PlayerEvent.PlayerChangedDimensionEvent event) {
        Player player = event.getEntity();
        if (player.level().isClientSide()) return;
        handleQuestProgress(player, event);
    }

    private void updateUniversalKillProgress(Player player, Quest quest, String killedEntity) {
        Map<String, String> params = new java.util.HashMap<>(quest.params());
        int count = Integer.parseInt(params.getOrDefault("obj_count", "0"));
        boolean changed = false;

        for (int i = 0; i < count; i++) {
            String type = params.get("obj_" + i + "_type");
            String target = params.get("obj_" + i + "_target");
            if ("kill".equals(type) && killedEntity.equals(target)) {
                int current = Integer.parseInt(params.getOrDefault("obj_" + i + "_progress", "0"));
                int amount = Integer.parseInt(params.getOrDefault("obj_" + i + "_amount", "0"));
                if (current < amount) {
                    params.put("obj_" + i + "_progress", String.valueOf(current + 1));
                    changed = true;
                }
            }
        }

        if (changed) {
            Quest updated = new Quest(quest.id(), quest.displayName(), quest.description(), quest.typeId(), 
                    quest.type(), quest.difficulty(), quest.mode(), quest.isDungeon(), 
                    quest.targetAmount(), quest.currentProgress(), quest.rewards(), 
                    params, quest.completed(), quest.rewardClaimed());
            
            // 檢查是否所有目標都達標，更新總進度
            int completedObjs = 0;
            for (int i = 0; i < count; i++) {
                int cur = Integer.parseInt(params.getOrDefault("obj_" + i + "_progress", "0"));
                int req = Integer.parseInt(params.getOrDefault("obj_" + i + "_amount", "0"));
                if (cur >= req) completedObjs++;
            }
            // 注意：這裡不直接呼叫 api.updateProgress 以避免無窮迴圈，直接更新容器
            RpgPlayerBridge.quests(player).updateQuest(updated);
            com.yichede.yichederrpg.network.packet.quest.SyncQuestsPacket.sync((ServerPlayer) player);
        }
    }

    private void handleQuestProgress(Player player, Object event) {
        QuestContainer container = RpgPlayerBridge.quests(player);
        for (Quest quest : container.getActiveQuests().values()) {
            QuestType type = quest.type();
            if (type != null && type.matchesEvent(event)) {
                // 對於指定擊殺，特殊檢查 params
                if (type instanceof KillSpecificMobQuestType) {
                    if (event instanceof LivingDeathEvent deathEvent) {
                        String targetEntity = quest.params().get("entity");
                        if (targetEntity != null) {
                            String killedEntity = RpgRegistryBridge.entityTypeId(deathEvent.getEntity().getType()).toString();
                            if (!targetEntity.equals(killedEntity)) continue;
                        }
                    }
                }
                // 對於採集任務，特殊檢查 params
                if (type instanceof CollectItemQuestType) {
                    if (event instanceof ItemEntityPickupEvent.Post pickupEvent) {
                        String targetItem = quest.params().get("item");
                        if (targetItem != null) {
                            String pickedItem = RpgRegistryBridge.itemId(pickupEvent.getItemEntity().getItem().getItem()).toString();
                            if (!targetItem.equals(pickedItem)) continue;
                        }
                    }
                }
                // 對於探索任務，特殊檢查 params
                if (type instanceof ExploreLocationQuestType) {
                    if (event instanceof PlayerEvent.PlayerChangedDimensionEvent dimEvent) {
                        String targetDim = quest.params().get("dimension");
                        if (targetDim != null) {
                            if (!targetDim.equals(dimEvent.getTo().identifier().toString())) continue;
                        }
                    }
                }
                
                // 對於擊殺並提交任務，特殊檢查 params
                if (type instanceof KillAndSubmitQuestType) {
                    if (event instanceof LivingDeathEvent deathEvent) {
                        String targetEntity = quest.params().get("kill_entity");
                        if (targetEntity != null) {
                            String killedEntity = RpgRegistryBridge.entityTypeId(deathEvent.getEntity().getType()).toString();
                            if (!targetEntity.equals(killedEntity)) continue;
                        }
                    }
                }

                // 對於萬用動態任務，更新對應的目標進度
                if ("yichederrpg:universal".equals(quest.typeId())) {
                    if (event instanceof LivingDeathEvent deathEvent) {
                        String killedEntity = RpgRegistryBridge.entityTypeId(deathEvent.getEntity().getType()).toString();
                        updateUniversalKillProgress(player, quest, killedEntity);
                        continue; // 已手動處理
                    }
                }

                int progress = type.getProgressFromEvent(event);
                if (progress > 0) {
                    api.updateProgress(player, quest.id(), progress);
                }
            }
        }
    }
}
