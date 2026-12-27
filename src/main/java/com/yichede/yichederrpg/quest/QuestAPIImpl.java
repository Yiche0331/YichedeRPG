package com.yichede.yichederrpg.quest;

import com.yichede.yichederrpg.YiCheDeRPG;
import com.yichede.yichederrpg.api.quest.*;
import com.yichede.yichederrpg.experience.ExperienceBalance;
import com.yichede.yichederrpg.platform.RpgArmorBridge;
import com.yichede.yichederrpg.platform.RpgPlayerBridge;
import com.yichede.yichederrpg.platform.RpgRegistryBridge;
import com.yichede.yichederrpg.registry.ModItems;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.*;
import net.minecraft.world.entity.EntityType;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;

public class QuestAPIImpl implements IQuestAPI {
    
    private static final double BOSS_QUEST_CHANCE = 0.08;

    private static final List<ObjectiveOption> BASIC_GATHER_OBJECTIVES = List.of(
            new ObjectiveOption("collect", "minecraft:oak_log", 64, 128, 192, 8),
            new ObjectiveOption("collect", "minecraft:spruce_log", 64, 128, 192, 8),
            new ObjectiveOption("collect", "minecraft:birch_log", 64, 128, 192, 8),
            new ObjectiveOption("collect", "minecraft:cobblestone", 128, 192, 320, 6),
            new ObjectiveOption("collect", "minecraft:stone", 64, 128, 192, 8),
            new ObjectiveOption("collect", "minecraft:deepslate", 64, 128, 192, 9),
            new ObjectiveOption("collect", "minecraft:sand", 64, 128, 192, 7),
            new ObjectiveOption("collect", "minecraft:gravel", 48, 96, 160, 8),
            new ObjectiveOption("collect", "minecraft:coal", 32, 64, 96, 14),
            new ObjectiveOption("collect", "minecraft:torch", 32, 64, 96, 8),
            new ObjectiveOption("collect", "minecraft:wheat", 64, 128, 192, 8),
            ObjectiveOption.randomAmount("collect", "minecraft:wheat_seeds", 32, 256, 6),
            new ObjectiveOption("collect", "minecraft:carrot", 48, 96, 160, 8),
            new ObjectiveOption("collect", "minecraft:potato", 48, 96, 160, 8),
            new ObjectiveOption("collect", "minecraft:sugar_cane", 48, 96, 160, 10),
            new ObjectiveOption("collect", "minecraft:apple", 16, 32, 64, 14)
    );

    private static final List<ObjectiveOption> HUNT_OBJECTIVES = List.of(
            new ObjectiveOption("kill", "minecraft:zombie", 6, 10, 16, 28),
            new ObjectiveOption("kill", "minecraft:skeleton", 5, 8, 12, 34),
            new ObjectiveOption("kill", "minecraft:spider", 5, 8, 12, 30),
            new ObjectiveOption("kill", "minecraft:creeper", 3, 5, 8, 45)
    );

    private static final List<ObjectiveOption> MINING_OBJECTIVES = List.of(
            new ObjectiveOption("collect", "minecraft:coal", 48, 96, 160, 14),
            new ObjectiveOption("collect", "minecraft:copper_ingot", 32, 64, 128, 18),
            new ObjectiveOption("collect", "minecraft:iron_ingot", 16, 32, 64, 35),
            new ObjectiveOption("collect", "minecraft:redstone", 48, 96, 160, 24),
            new ObjectiveOption("collect", "minecraft:lapis_lazuli", 24, 48, 96, 30),
            new ObjectiveOption("collect", "minecraft:gold_ingot", 8, 16, 32, 55),
            new ObjectiveOption("collect", "minecraft:diamond", 2, 6, 12, 150)
    );

    private static final List<ObjectiveOption> SUPPLY_OBJECTIVES = List.of(
            new ObjectiveOption("collect", "minecraft:cooked_beef", 24, 48, 80, 22),
            new ObjectiveOption("collect", "minecraft:cooked_porkchop", 24, 48, 80, 22),
            new ObjectiveOption("collect", "minecraft:cooked_chicken", 24, 48, 80, 20),
            new ObjectiveOption("collect", "minecraft:bread", 32, 64, 96, 18),
            new ObjectiveOption("collect", "minecraft:arrow", 32, 64, 128, 18),
            new ObjectiveOption("collect", "minecraft:string", 16, 32, 64, 22),
            new ObjectiveOption("collect", "minecraft:bone", 32, 64, 96, 20),
            new ObjectiveOption("collect", "minecraft:gunpowder", 16, 32, 64, 35),
            new ObjectiveOption("collect", "minecraft:spider_eye", 8, 16, 32, 38),
            new ObjectiveOption("collect", "minecraft:rotten_flesh", 48, 96, 160, 14)
    );

    private static final List<ObjectiveOption> ADVANCED_HUNT_OBJECTIVES = List.of(
            new ObjectiveOption("kill", "minecraft:enderman", 2, 4, 6, 90),
            new ObjectiveOption("kill", "minecraft:witch", 2, 3, 5, 95),
            new ObjectiveOption("kill", "minecraft:guardian", 3, 5, 8, 85),
            new ObjectiveOption("kill", "minecraft:ghast", 1, 2, 4, 120),
            new ObjectiveOption("kill", "minecraft:vindicator", 2, 4, 6, 100)
    );

    private static final List<BossQuestOption> BOSS_OBJECTIVES = List.of(
            new BossQuestOption("minecraft:warden", "伏守者", 1, 5200),
            new BossQuestOption("minecraft:wither", "凋零", 1, 6200),
            new BossQuestOption("minecraft:ender_dragon", "終界龍", 1, 8000),
            new BossQuestOption("minecraft:elder_guardian", "遠古深海守衛", 1, 4800)
    );

    private final Map<String, QuestType> questTypes = new ConcurrentHashMap<>();
    private final List<QuestTemplate> questPool = new ArrayList<>();
    private final Random random = new Random();

    private List<String> cachedItemIds = null;
    private List<String> cachedEntityIds = null;

    private void ensureRegistryCache() {
        if (cachedItemIds == null) {
            // 黑名單：排除生怪磚、屏障等無法取得的技術性物品
            Set<String> blacklist = Set.of(
                "minecraft:spawner", "minecraft:barrier", "minecraft:command_block", 
                "minecraft:jigsaw", "minecraft:structure_block", "minecraft:light",
                "minecraft:bedrock", "minecraft:end_portal_frame",
                "minecraft:structure_void", "minecraft:void_air", "minecraft:cave_air",
                "minecraft:knowledge_book", "minecraft:command_block_minecart",
                "minecraft:bundle", "minecraft:reinforced_deepslate", "minecraft:dragon_egg",
                "minecraft:elytra", "minecraft:enchanted_golden_apple", "minecraft:trident",
                "minecraft:nether_star", "minecraft:budding_amethyst",
                "minecraft:chainmail_helmet", "minecraft:chainmail_chestplate", 
                "minecraft:chainmail_leggings", "minecraft:chainmail_boots"
            );
            cachedItemIds = RpgRegistryBridge.itemIds().stream()
                    .map(Identifier::toString)
                    .filter(id -> !id.equals("minecraft:air") && !blacklist.contains(id))
                    .filter(id -> !id.contains("spawn_egg")) // 過濾所有生怪蛋
                    .filter(id -> !id.contains("music_disc")) // 過濾所有唱片
                    .collect(Collectors.toList());
        }
        if (cachedEntityIds == null) {
            // 僅保留非 MISC 類別的實體，排除船、礦車、箭矢等非生物
            cachedEntityIds = RpgRegistryBridge.entityTypes()
                    .filter(type -> type.getCategory() != net.minecraft.world.entity.MobCategory.MISC)
                    .map(type -> RpgRegistryBridge.entityTypeId(type).toString())
                    .collect(Collectors.toList());
        }
    }
    
    // ==================== 任務類型註冊 ====================
    
    @Override
    public void registerQuestType(QuestType type) {
        questTypes.put(type.getStringId(), type);
    }
    
    @Override
    public Optional<QuestType> getQuestType(String typeId) {
        return Optional.ofNullable(questTypes.get(typeId));
    }
    
    @Override
    public Collection<QuestType> getAllQuestTypes() {
        return questTypes.values();
    }
    
    // ==================== 玩家任務 ====================
    
    @Override
    public List<Quest> getDailyQuests(Player player) {
        QuestContainer container = getContainer(player);
        long now = System.currentTimeMillis();
        long diff = now - container.getLastRefreshTime();
        
        // 加入 1 秒緩衝 (59,000 ms)，避免時鐘偏移導致刷新失敗
        long refreshThreshold = QuestConfig.Time.REFRESH_INTERVAL_MILLIS - QuestConfig.Time.REFRESH_CHECK_BUFFER_MILLIS;
        if (diff >= refreshThreshold || container.getLastRefreshTime() == 0) {
            com.yichede.yichederrpg.YiCheDeRPG.LOGGER.info("觸發任務刷新判斷: diff={}, last={}", diff, container.getLastRefreshTime());
            refreshDailyQuests(player);
        }
        return container.getAvailableQuests();
    }
    
    @Override
    public void refreshDailyQuests(Player player) {
        QuestContainer container = getContainer(player);
        long now = System.currentTimeMillis();
        com.yichede.yichederrpg.YiCheDeRPG.LOGGER.info("正在為玩家 {} 刷新任務清單...", player.getName().getString());
        
        container.setLastRefreshTime(now);
        container.ageActiveQuestsAndRemoveExpired(2);
        container.clearAvailableQuests();
        
        Set<String> activeQuestIds = normalActiveQuestIds(container);
        List<Quest> selected = generateQuests(player, 6, activeQuestIds).stream()
                .filter(quest -> !activeQuestIds.contains(quest.id()))
                .collect(Collectors.toList());
        container.setAvailableQuests(selected);
        
        com.yichede.yichederrpg.YiCheDeRPG.LOGGER.info("玩家 {} 的任務已刷新，新任務數量: {}", player.getName().getString(), selected.size());
    }

    @Override
    public boolean submitQuest(Player player, String questId) {
        if (!(player instanceof ServerPlayer serverPlayer)) return false;
        
        QuestContainer container = getContainer(player);
        Quest quest = container.getActiveQuests().get(questId);
        
        if (quest == null) {
            YiCheDeRPG.LOGGER.warn("[任務提交] 找不到任務: id={}, 玩家={}", questId, player.getName().getString());
            return false;
        }

        if (TutorialQuestManager.isTutorialQuest(quest)) {
            return false;
        }

        if (SpiritVeinMainQuestManager.isMainQuest(quest)) {
            YiCheDeRPG.LOGGER.warn("Rejected quest-board submission for system-managed main quest: quest={}, player={}",
                    questId, player.getName().getString());
            return false;
        }

        if (quest.rewardClaimed()) return false;

        String typeId = quest.typeId();
        
        // 採集與複合採集類的特殊扣除判定
        if (!quest.completed()) {
            if ("yichederrpg:universal".equals(typeId)) {
                // 處理 UniversalQuestType 的提交 (包含採集項目的檢查與扣除)
                if (checkAndHandleUniversalSubmission(serverPlayer, quest)) {
                    quest = container.getActiveQuests().get(questId); // 獲取更新後的任務實例
                } else {
                    return false;
                }
            }
            if ("yichederrpg:collect_item".equals(typeId)) {
                String itemId = quest.params().get("item");
                int target = quest.targetAmount();
                if (itemId != null && countItems(serverPlayer, itemId) >= target) {
                    removeItems(serverPlayer, itemId, target);
                    quest = quest.withProgress(target);
                    container.updateQuest(quest);
                    YiCheDeRPG.LOGGER.info("[任務提交] 單一採集扣除成功: {}", questId);
                } else {
                    return false;
                }
            } else if ("yichederrpg:composite_collect".equals(typeId)) {
                Map<String, Integer> reqs = parseCompositeRequirements(quest.params());
                if (hasAllItems(serverPlayer, reqs)) {
                    removeAllItems(serverPlayer, reqs);
                    quest = quest.withProgress(quest.targetAmount());
                    container.updateQuest(quest);
                    YiCheDeRPG.LOGGER.info("[任務提交] 複合採集扣除成功: {}", questId);
                } else {
                    return false;
                }
            } else if ("yichederrpg:kill_and_submit".equals(typeId)) {
                // 檢查擊殺進度是否已滿
                int killAmount = Integer.parseInt(quest.params().getOrDefault("kill_amount", "10"));
                if (quest.currentProgress() < killAmount) return false;

                // 檢查並扣除物資
                String itemId = quest.params().get("submit_item");
                int submitAmount = Integer.parseInt(quest.params().getOrDefault("submit_amount", "10"));
                if (itemId != null && countItems(serverPlayer, itemId) >= submitAmount) {
                    removeItems(serverPlayer, itemId, submitAmount);
                    quest = quest.withProgress(quest.targetAmount()); // 標記為完全完成
                    container.updateQuest(quest);
                    YiCheDeRPG.LOGGER.info("[任務提交] 擊殺並提交扣除成功: {}", questId);
                } else {
                    return false;
                }
            }
        }

        // 重新確認完成狀態
        if (quest.completed()) {
            // 原子化領獎
            container.updateQuest(quest.withRewardClaimed());
            container.completeQuest(questId);
            
            for (QuestReward reward : quest.rewards()) {
                if (reward.type() == QuestReward.RewardType.EXPERIENCE) {
                    int experience = resolveQuestExperience(reward.amount(), quest, serverPlayer);
                    int granted = com.yichede.yichederrpg.experience.ExperienceBalance.grantExperienceAndGetActual(serverPlayer, experience);
                    YiCheDeRPG.LOGGER.info("[任務獎勵] 已發放 XP: {} 給玩家 {}", granted, player.getName().getString());
                } else if (reward.type() == QuestReward.RewardType.ITEM) {
                    if (!reward.itemStack().isEmpty()) {
                        serverPlayer.getInventory().add(reward.itemStack().copy());
                    }
                }
            }
            
            com.yichede.yichederrpg.network.packet.quest.SyncQuestsPacket.sync(serverPlayer);
            return true;
        }

        return false;
    }

    private Map<String, Integer> parseCompositeRequirements(Map<String, String> params) {
        Map<String, Integer> reqs = new HashMap<>();
        try {
            int count = Integer.parseInt(params.getOrDefault("item_count", "0"));
            for (int i = 0; i < count; i++) {
                String item = params.get("item_" + i);
                int amount = Integer.parseInt(params.getOrDefault("amount_" + i, "0"));
                if (item != null && amount > 0) reqs.put(item, amount);
            }
        } catch (Exception ignored) {}
        return reqs;
    }

    private boolean hasAllItems(ServerPlayer player, Map<String, Integer> reqs) {
        for (Map.Entry<String, Integer> entry : reqs.entrySet()) {
            if (countItems(player, entry.getKey()) < entry.getValue()) return false;
        }
        return true;
    }

    private void removeAllItems(ServerPlayer player, Map<String, Integer> reqs) {
        for (Map.Entry<String, Integer> entry : reqs.entrySet()) {
            removeItems(player, entry.getKey(), entry.getValue());
        }
    }

    private int countItems(ServerPlayer player, String itemId) {
        try {
            Identifier rl = Identifier.parse(itemId);
            Item targetItem = RpgRegistryBridge.itemOrAir(rl);
            if (targetItem == Items.AIR) return 0;
            int total = 0;
            for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
                net.minecraft.world.item.ItemStack stack = player.getInventory().getItem(i);
                if (stack.is(targetItem)) total += stack.getCount();
            }
            return total;
        } catch (Exception e) {
            return 0;
        }
    }

    private void removeItems(ServerPlayer player, String itemId, int count) {
        try {
            Identifier rl = Identifier.parse(itemId);
            Item targetItem = RpgRegistryBridge.itemOrAir(rl);
            if (targetItem == Items.AIR) return;
            int remaining = count;
            for (int i = 0; i < player.getInventory().getContainerSize() && remaining > 0; i++) {
                net.minecraft.world.item.ItemStack stack = player.getInventory().getItem(i);
                if (stack.is(targetItem)) {
                    int toTake = Math.min(stack.getCount(), remaining);
                    stack.shrink(toTake);
                    remaining -= toTake;
                }
            }
        } catch (Exception ignored) {}
    }

    private List<Quest> generateQuests(Player player, int count, Set<String> blockedQuestIds) {
        ensureRegistryCache();
        List<Quest> result = new ArrayList<>();
        
        // 50% 機率生成從模板池選取的任務，50% 生成完全隨機的委託任務
        int templateCount = count / 2;
        int dynamicCount = count - templateCount;

        // 1. 從模板池挑選 (保留現有固定任務)
        if (!questPool.isEmpty()) {
            QuestContainer container = getContainer(player);
            List<String> history = container.getRecentHistory();
            List<QuestTemplate> soloPool = questPool.stream()
                    .filter(t -> t.mode() == QuestMode.SOLO)
                    .filter(t -> !blockedQuestIds.contains(t.id().toString()))
                    .collect(Collectors.toList());
            result.addAll(pickRandomQuests(soloPool, templateCount, history, player));
        }

        boolean generatedBossQuest = false;
        if (random.nextDouble() < BOSS_QUEST_CHANCE) {
            Quest bossQuest = generateBossQuest(player);
            result.add(bossQuest);
            generatedBossQuest = true;
            announceBossQuest(player, bossQuest);
        }

        // 2. 生成動態多目標任務 (萬用系統)
        for (int i = generatedBossQuest ? 1 : 0; i < dynamicCount; i++) {
            result.add(generateDynamicUniversalQuest(player));
        }

        return result;
    }

    private Set<String> normalActiveQuestIds(QuestContainer container) {
        return container.getActiveQuests().values().stream()
                .filter(quest -> !TutorialQuestManager.isTutorialQuest(quest))
                .map(Quest::id)
                .collect(Collectors.toSet());
    }

    private Quest generateDynamicUniversalQuest(Player player) {
        QuestDifficulty diff = chooseDifficulty(player);
        int objCount = switch (diff) {
            case EASY -> 2;
            case NORMAL -> 2 + random.nextInt(2);
            case HARD -> 3 + random.nextInt(2);
        };
        Map<String, String> params = new HashMap<>();
        params.put("obj_count", String.valueOf(objCount));

        List<ObjectiveOption> pool = buildObjectivePool(player);
        Collections.shuffle(pool, random);
        long totalScore = 0;

        for (int i = 0; i < objCount; i++) {
            ObjectiveOption objective = pool.get(i % pool.size());
            int amount = objective.amount(diff, random);

            params.put("obj_" + i + "_type", objective.type());
            params.put("obj_" + i + "_target", objective.target());
            params.put("obj_" + i + "_amount", String.valueOf(amount));
            params.put("obj_" + i + "_progress", "0");
            totalScore += objective.scorePerUnit() * amount;
        }

        String typeId = "yichederrpg:universal";
        QuestType type = questTypes.get(typeId);
        int expReward = balanceQuestBoardExperience(
                (int)(totalScore * diff.getRewardMultiplier() + 180),
                diff,
                ExperienceBalance.QuestRewardKind.LONG_COMMISSION,
                player
        );
        List<QuestReward> rewards = List.of(QuestReward.experience(expReward));

        return new Quest(
                "dynamic_" + UUID.randomUUID().toString().substring(0, 8),
                Component.translatable("quest.yichederrpg.generated_commission", 1000 + random.nextInt(9000)),
                Component.translatable("quest.yichederrpg.generated_commission.description"),
                typeId,
                type,
                diff,
                QuestMode.SOLO,
                false,
                objCount,
                0,
                rewards,
                params,
                false,
                false
        );
    }

    private Quest generateBossQuest(Player player) {
        BossQuestOption boss = BOSS_OBJECTIVES.get(random.nextInt(BOSS_OBJECTIVES.size()));
        Map<String, String> params = new HashMap<>();
        params.put("quest_kind", "boss");
        params.put("obj_count", "1");
        params.put("obj_0_type", "kill");
        params.put("obj_0_target", boss.entityId());
        params.put("obj_0_amount", String.valueOf(boss.amount()));
        params.put("obj_0_progress", "0");

        String typeId = "yichederrpg:universal";
        QuestType type = questTypes.get(typeId);
        int reward = balanceQuestBoardExperience(
                boss.expReward() + Math.max(0, player.experienceLevel) * 40,
                QuestDifficulty.HARD,
                ExperienceBalance.QuestRewardKind.BOSS,
                player
        );

        return new Quest(
                "boss_" + UUID.randomUUID().toString().substring(0, 8),
                Component.translatable("quest.yichederrpg.boss_order", boss.displayName()),
                Component.translatable("quest.yichederrpg.boss_order.description"),
                typeId,
                type,
                QuestDifficulty.HARD,
                QuestMode.SOLO,
                false,
                1,
                0,
                List.of(QuestReward.experience(reward)),
                params,
                false,
                false
        );
    }

    private void announceBossQuest(Player player, Quest bossQuest) {
        if (player instanceof ServerPlayer serverPlayer) {
            serverPlayer.level().getServer().getPlayerList().broadcastSystemMessage(
                    Component.translatable("message.yichederrpg.boss_quest_refreshed", bossQuest.displayName()),
                    false
            );
        }
    }

    private QuestDifficulty chooseDifficulty(Player player) {
        int level = Math.max(0, player.experienceLevel);
        if (level < 15) {
            return random.nextDouble() < 0.75 ? QuestDifficulty.EASY : QuestDifficulty.NORMAL;
        }
        if (level < 35) {
            double roll = random.nextDouble();
            if (roll < 0.25) return QuestDifficulty.EASY;
            if (roll < 0.80) return QuestDifficulty.NORMAL;
            return QuestDifficulty.HARD;
        }
        double roll = random.nextDouble();
        if (roll < 0.15) return QuestDifficulty.EASY;
        if (roll < 0.55) return QuestDifficulty.NORMAL;
        return QuestDifficulty.HARD;
    }

    private List<ObjectiveOption> buildObjectivePool(Player player) {
        int level = Math.max(0, player.experienceLevel);
        List<ObjectiveOption> pool = new ArrayList<>();
        pool.addAll(BASIC_GATHER_OBJECTIVES);
        pool.addAll(HUNT_OBJECTIVES);
        pool.addAll(SUPPLY_OBJECTIVES);

        for (ObjectiveOption objective : MINING_OBJECTIVES) {
            if (objective.target().equals("minecraft:redstone") || objective.target().equals("minecraft:lapis_lazuli")
                    || objective.target().equals("minecraft:gold_ingot")) {
                if (level >= 20) pool.add(objective);
            } else if (objective.target().equals("minecraft:diamond")) {
                if (level >= 40) pool.add(objective);
            } else {
                pool.add(objective);
            }
        }

        if (level >= 30) {
            pool.addAll(ADVANCED_HUNT_OBJECTIVES);
        }
        return pool;
    }

    private boolean isBoss(Identifier rl) {
        String path = rl.getPath();
        return path.contains("dragon") || path.contains("wither") || path.contains("warden") || path.contains("elder_guardian");
    }

    private boolean isStrongMob(EntityType<?> type) {
        String id = RpgRegistryBridge.entityTypeId(type).getPath();
        return id.contains("ravager") || id.contains("ghast") || id.contains("evoker") || 
               id.contains("enderman") || id.contains("iron_golem") || id.contains("guardian") ||
               id.contains("zombie_villager") || id.contains("witch") || id.contains("vindicator");
    }

    private long getItemValueScore(Item item) {
        if (item == Items.AIR) return 1;
        
        String id = RpgRegistryBridge.itemId(item).toString();
        // 手動指定高價值物品評分，以降低要求數量並提高獎勵
        if (id.contains("refine_stone_premium")) return 1200;
        if (id.contains("refine_stone_rare")) return 400;
        if (id.contains("refine_stone_uncommon")) return 150;
        if (id.contains("netherite_")) return 800;
        if (id.contains("diamond_")) return 200;

        long score = 10;
        // 1.21 Rarity 獲取方式
        var rarity = item.components().get(net.minecraft.core.component.DataComponents.RARITY);
        if (rarity != null) {
            score *= switch (rarity) {
                case UNCOMMON -> 3;
                case RARE -> 10;
                case EPIC -> 50;
                default -> 1;
            };
        }
        // 1.21.10 遷移：使用組件判斷工具與裝備
        if (item.components().has(net.minecraft.core.component.DataComponents.TOOL) ||
            RpgArmorBridge.isHumanoidArmor(item.getDefaultInstance())) {
            score *= 5;
        }
        
        // EnchantedBookItem 已移除，改為直接判斷物品
        if (item == Items.ENCHANTED_BOOK) {
            score *= 20;
        }
        return score;
    }

    private List<Quest> pickRandomQuests(List<QuestTemplate> pool, int count, List<String> history, Player player) {
        List<Quest> result = new ArrayList<>();
        if (pool.isEmpty()) return result;

        List<QuestTemplate> candidates = new ArrayList<>(pool);
        for (int i = 0; i < count && !candidates.isEmpty(); i++) {
            double totalWeight = 0;
            for (QuestTemplate t : candidates) {
                double weight = t.weight();
                if (history.contains(t.id().toString())) weight *= 0.1;
                totalWeight += weight;
            }

            double r = random.nextDouble() * totalWeight;
            double currentWeight = 0;
            QuestTemplate selected = candidates.get(0);
            for (QuestTemplate t : candidates) {
                double weight = t.weight();
                if (history.contains(t.id().toString())) weight *= 0.1;
                currentWeight += weight;
                if (currentWeight >= r) {
                    selected = t;
                    break;
                }
            }

            result.add(createQuestFromTemplate(selected, player));
            candidates.remove(selected);
        }
        return result;
    }

    private Quest createQuestFromTemplate(QuestTemplate template, Player player) {
        QuestType type = questTypes.get(template.questTypeId());
        QuestDifficulty diff = template.allowedDifficulties().get(random.nextInt(template.allowedDifficulties().size()));
        
        int target = type != null ? type.generateTargetAmount(diff) : 10;

        // 如果是指定擊殺任務，且目標是稀有/中立生物，則下修數量
        if (type instanceof KillSpecificMobQuestType && template.params().containsKey("entity")) {
            try {
                Identifier entityId = Identifier.parse(template.params().get("entity"));
                EntityType<?> entityType = RpgRegistryBridge.entityTypeOrNull(entityId);
                if (entityType != null && isRareOrNeutralMob(entityId, entityType)) {
                    target = Math.max(1, target / 3);
                }
            } catch (Exception ignored) {}
        }
        
        Component desc;
        if (type instanceof KillSpecificMobQuestType ksm) {
            desc = ksm.generateDescriptionWithParams(target, template.params());
        } else if (type instanceof CollectItemQuestType ciq) {
            desc = ciq.generateDescriptionWithParams(target, template.params());
        } else if (type instanceof ExploreLocationQuestType elq) {
            desc = elq.generateDescriptionWithParams(target, template.params());
        } else if (type instanceof DungeonCompleteQuestType dcq) {
            desc = dcq.generateDescriptionWithParams(target, template.params());
        } else if (type instanceof CompositeCollectQuestType ccq) {
            desc = ccq.generateDescriptionWithParams(target, template.params());
        } else {
            desc = type != null ? type.generateDescription(target) : Component.translatable("quest.yichederrpg.no_description");
        }

        List<QuestReward> rewards = new ArrayList<>(generateRewards(diff, player));
        if (template.id().getPath().startsWith("herbalist_")) {
            rewards.add(QuestReward.item(new ItemStack(ModItems.ALCHEMY_FORMULA_CLUE.get(), diff == QuestDifficulty.HARD ? 2 : 1)));
        }

        return new Quest(
                template.id().toString(),
                template.displayName(),
                desc,
                template.questTypeId(),
                type,
                diff,
                template.mode(),
                template.isDungeon(),
                target,
                0,
                rewards,
                template.params(),
                false,
                false
        );
    }

    private List<QuestReward> generateRewards(QuestDifficulty diff, Player player) {
        List<QuestReward> rewards = new ArrayList<>();
        int[] expRange = diff.getExpRange();
        int exp = balanceQuestBoardExperience(
                expRange[0] + random.nextInt(expRange[1] - expRange[0] + 1),
                diff,
                ExperienceBalance.QuestRewardKind.STANDARD,
                player
        );
        rewards.add(QuestReward.experience(exp));
        return rewards;
    }

    private int halveQuestBoardExperience(int amount) {
        return Math.max(1, amount / 2);
    }

    private int balanceQuestBoardExperience(int amount, QuestDifficulty difficulty, ExperienceBalance.QuestRewardKind kind, Player player) {
        int playerLevel = player != null ? player.experienceLevel : 0;
        return ExperienceBalance.applyQuestRewardBalance(halveQuestBoardExperience(amount), difficulty, kind, playerLevel);
    }
    
    @Override
    public int getProgress(Player player, String questId) {
        return getContainer(player).getProgress(questId);
    }
    
    @Override
    public void updateProgress(Player player, String questId, int amount) {
        QuestContainer container = getContainer(player);
        Quest quest = container.getActiveQuests().get(questId);
        if (quest == null) return;

        if (quest.mode() == QuestMode.PARTY && player instanceof net.minecraft.server.level.ServerPlayer serverPlayer) {
            shareProgress(serverPlayer, quest, amount);
        } else {
            applyProgress(player, quest, amount);
        }
    }

    private void applyProgress(Player player, Quest quest, int amount) {
        QuestContainer container = getContainer(player);
        Quest updated = quest.withProgress(quest.currentProgress() + amount);
        container.updateQuest(updated);
        
        if (player instanceof net.minecraft.server.level.ServerPlayer serverPlayer) {
            com.yichede.yichederrpg.network.packet.quest.SyncQuestsPacket.sync(serverPlayer);
        }
    }

    private void shareProgress(net.minecraft.server.level.ServerPlayer player, Quest quest, int amount) {
        net.minecraft.server.MinecraftServer server = player.level().getServer();
        if (server == null) return;

        var partyOpt = com.yichede.yichederrpg.party.PartyAPI.rosterOf(server, player.getUUID());

        if (partyOpt.isEmpty()) {
            applyProgress(player, quest, amount);
            return;
        }

        for (UUID memberId : partyOpt.get().members()) {
            net.minecraft.server.level.ServerPlayer member = server.getPlayerList().getPlayer(memberId);
            if (member == null) continue;

            Quest memberQuest = getContainer(member).getActiveQuests().get(quest.id());
            if (memberQuest != null) applyProgress(member, memberQuest, amount);
        }
    }
    
    @Override
    public void setProgress(Player player, String questId, int progress) {
        QuestContainer container = getContainer(player);
        Quest quest = container.getActiveQuests().get(questId);
        if (quest != null) {
            Quest updated = quest.withProgress(progress);
            container.updateQuest(updated);
        }
    }
    
    @Override
    public boolean isCompleted(Player player, String questId) {
        Quest quest = getContainer(player).getActiveQuests().get(questId);
        return quest != null && quest.completed();
    }
    
    @Override
    public boolean claimReward(Player player, String questId) {
        QuestContainer container = getContainer(player);
        Quest quest = container.getActiveQuests().get(questId);

        if (TutorialQuestManager.isTutorialQuest(quest) || SpiritVeinMainQuestManager.isMainQuest(quest)) {
            return false;
        }
        
        if (quest == null || !quest.completed() || quest.rewardClaimed()) {
            YiCheDeRPG.LOGGER.warn("[任務領獎] 失敗: quest={}, completed={}, claimed={}", 
                quest != null, quest != null && quest.completed(), quest != null && quest.rewardClaimed());
            return false;
        }
        
        container.updateQuest(quest.withRewardClaimed());
        container.completeQuest(questId);
        
        for (QuestReward reward : quest.rewards()) {
            if (reward.type() == QuestReward.RewardType.EXPERIENCE) {
                int experience = resolveQuestExperience(reward.amount(), quest, player);
                com.yichede.yichederrpg.experience.ExperienceBalance.grantExperienceAndGetActual(player, experience);
                YiCheDeRPG.LOGGER.info("[任務領獎] 發放經驗值: {}, 玩家={}", experience, player.getName().getString());
            } else if (reward.type() == QuestReward.RewardType.ITEM) {
                if (!reward.itemStack().isEmpty()) {
                    player.getInventory().add(reward.itemStack().copy());
                }
            }
        }
        
        return true;
    }

    private int resolveQuestExperience(int amount, Quest quest, Player player) {
        return QuestRewardResolver.resolveExperience(amount, quest, player);
    }
    
    @Override
    public boolean isRewardClaimed(Player player, String questId) {
        Quest quest = getContainer(player).getActiveQuests().get(questId);
        return quest != null && quest.rewardClaimed();
    }
    
    @Override
    public int getStreak(Player player) {
        return getContainer(player).getStreak();
    }
    
    @Override
    public boolean isAllCompleted(Player player) {
        return false;
    }
    
    @Override
    public void addToQuestPool(QuestTemplate template) {
        questPool.add(template);
    }
    
    @Override
    public void removeFromQuestPool(String templateId) {
        questPool.removeIf(t -> t.id().toString().equals(templateId));
    }
    
    private boolean checkAndHandleUniversalSubmission(ServerPlayer player, Quest quest) {
        Map<String, String> params = quest.params();
        int count = Integer.parseInt(params.getOrDefault("obj_count", "0"));
        Map<String, Integer> itemsToTake = new HashMap<>();

        for (int i = 0; i < count; i++) {
            String type = params.get("obj_" + i + "_type");
            String target = params.get("obj_" + i + "_target");
            int amount = Integer.parseInt(params.getOrDefault("obj_" + i + "_amount", "0"));

            if ("kill".equals(type)) {
                int progress = Integer.parseInt(params.getOrDefault("obj_" + i + "_progress", "0"));
                if (progress < amount) return false; // 擊殺未達標
            } else if ("collect".equals(type)) {
                if (countItems(player, target) < amount) return false; // 物品不足
                itemsToTake.put(target, amount);
            }
        }

        // 所有條件達成，扣除物品
        itemsToTake.forEach((id, amt) -> removeItems(player, id, amt));
        
        // 更新進度為完成
        Quest updated = quest.withProgress(quest.targetAmount());
        getContainer(player).updateQuest(updated);
        return true;
    }

    private QuestContainer getContainer(Player player) {
        return RpgPlayerBridge.quests(player);
    }

    private boolean isRareOrNeutralMob(Identifier rl, EntityType<?> type) {
        if (type == null) return false;
        String path = rl.getPath();
        
        // 使用者指定的稀有或中立生物
        if (path.contains("frog") || path.contains("tadpole") || path.contains("shulker") || 
            path.contains("triceratops") || path.contains("sniffer") || path.contains("turtle")) {
            return true;
        }

        // 判定中立/被動生物類別
        net.minecraft.world.entity.MobCategory category = type.getCategory();
        return category != net.minecraft.world.entity.MobCategory.MONSTER && 
               category != net.minecraft.world.entity.MobCategory.MISC;
    }

    private String getFoodDropForMob(String entityId) {
        return switch (entityId) {
            case "minecraft:pig", "minecraft:hoglin" -> "minecraft:porkchop";
            case "minecraft:cow", "minecraft:mooshroom" -> "minecraft:beef";
            case "minecraft:sheep", "minecraft:goat" -> "minecraft:mutton";
            case "minecraft:chicken" -> "minecraft:chicken";
            case "minecraft:rabbit" -> "minecraft:rabbit";
            case "minecraft:salmon" -> "minecraft:salmon";
            case "minecraft:cod" -> "minecraft:cod";
            case "minecraft:squid" -> "minecraft:ink_sac";
            case "minecraft:glow_squid" -> "minecraft:glow_ink_sac";
            default -> null;
        };
    }

    private record ObjectiveOption(String type, String target, int easyAmount, int normalAmount, int hardAmount,
                                   long scorePerUnit, int randomMin, int randomMax) {
        ObjectiveOption(String type, String target, int easyAmount, int normalAmount, int hardAmount, long scorePerUnit) {
            this(type, target, easyAmount, normalAmount, hardAmount, scorePerUnit, 0, 0);
        }

        static ObjectiveOption randomAmount(String type, String target, int minAmount, int maxAmount, long scorePerUnit) {
            return new ObjectiveOption(type, target, minAmount, maxAmount, maxAmount, scorePerUnit, minAmount, maxAmount);
        }

        int amount(QuestDifficulty difficulty, Random random) {
            if (randomMax >= randomMin && randomMin > 0) {
                return randomMin + random.nextInt(randomMax - randomMin + 1);
            }
            return switch (difficulty) {
                case EASY -> easyAmount;
                case NORMAL -> normalAmount;
                case HARD -> hardAmount;
            };
        }
    }

    private record BossQuestOption(String entityId, String displayName, int amount, int expReward) {
    }
}
