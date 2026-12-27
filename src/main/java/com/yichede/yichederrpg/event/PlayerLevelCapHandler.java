package com.yichede.yichederrpg.event;

import com.yichede.yichederrpg.YiCheDeRPG;
import com.yichede.yichederrpg.attribute.AttributeContainer;
import com.yichede.yichederrpg.attribute.AttributeTypes;
import com.yichede.yichederrpg.config.RPGConfig;
import com.yichede.yichederrpg.experience.ExperienceBalance;
import com.yichede.yichederrpg.job.ClassQuestContainer;
import com.yichede.yichederrpg.job.ClassQuestManager;
import com.yichede.yichederrpg.job.PlayerClass;
import com.yichede.yichederrpg.platform.RpgPlayerBridge;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.entity.player.PlayerXpEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

@EventBusSubscriber(modid = YiCheDeRPG.MOD_ID)
public final class PlayerLevelCapHandler {
    private static final String VANILLA_ORB_BALANCED_TAG = "yichederrpg:vanilla_xp_balanced";
    private static final String LEVEL_CAP_NOTICE_TICK_TAG = "yichederrpg:level_cap_notice_tick";
    private static final int LEVEL_CAP_NOTICE_COOLDOWN_TICKS = 200;
    private static final double PRIMARY_DEFAULT = 1.0;

    private PlayerLevelCapHandler() {
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onXpPickup(PlayerXpEvent.PickupXp event) {
        var orb = event.getOrb();
        if (orb.getPersistentData().getBooleanOr(VANILLA_ORB_BALANCED_TAG, false)) {
            return;
        }

        int adjusted = ExperienceBalance.scaleVanillaExperienceOrb(orb.getValue());
        orb.setValue(adjusted);
        orb.getPersistentData().putBoolean(VANILLA_ORB_BALANCED_TAG, true);
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onXpChange(PlayerXpEvent.XpChange event) {
        if (event.getAmount() <= 0) {
            return;
        }

        Player player = event.getEntity();
        int maxLevel = getEffectiveMaxLevel(player);
        if (player instanceof ServerPlayer serverPlayer) {
            int allowed = Math.min(event.getAmount(), ExperienceBalance.getExperienceNeededToReachLevel(player, maxLevel));
            long overflow = (long) event.getAmount() - allowed;
            RpgPlayerBridge.lifeGrowth(player).addReserve(overflow);
            event.setAmount(allowed);
            if (overflow > 0) {
                com.yichede.yichederrpg.progression.LifeProgression.sync(serverPlayer, false);
                sendLevelCapNotice(player, maxLevel);
            }
            return;
        }
        if (player.experienceLevel >= maxLevel) {
            event.setAmount(0);
            enforceCap(player, false);
            sendLevelCapNotice(player, maxLevel);
            return;
        }

        int allowed = ExperienceBalance.getExperienceNeededToReachLevel(player, maxLevel);
        if (allowed <= 0) {
            event.setAmount(0);
        } else if (event.getAmount() > allowed) {
            event.setAmount(allowed);
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onLevelChange(PlayerXpEvent.LevelChange event) {
        if (event.getLevels() <= 0) {
            return;
        }

        Player player = event.getEntity();
        int maxLevel = getEffectiveMaxLevel(player);
        int remainingLevels = maxLevel - player.experienceLevel;
        if (remainingLevels <= 0) {
            event.setLevels(0);
            enforceCap(player, false);
            sendLevelCapNotice(player, maxLevel);
        } else if (event.getLevels() > remainingLevels) {
            event.setLevels(remainingLevels);
        }
    }

    @SubscribeEvent
    public static void onPlayerLogin(PlayerEvent.PlayerLoggedInEvent event) {
        enforceCap(event.getEntity(), true);
    }

    @SubscribeEvent
    public static void onPlayerChangedDimension(PlayerEvent.PlayerChangedDimensionEvent event) {
        enforceCap(event.getEntity(), false);
    }

    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent.Post event) {
        Player player = event.getEntity();
        if (player.level().isClientSide() || player.tickCount % 20 != 0) {
            return;
        }
        enforceCap(player, false);
    }

    private static void enforceCap(Player player, boolean notifyPlayer) {
        if (!(player instanceof ServerPlayer serverPlayer)) {
            return;
        }

        int maxLevel = getEffectiveMaxLevel(serverPlayer);
        boolean wasOverCap = serverPlayer.experienceLevel > maxLevel;
        boolean cappedExperience = false;

        if (serverPlayer.experienceLevel > maxLevel) {
            serverPlayer.setExperienceLevels(maxLevel);
            cappedExperience = true;
        }
        if (serverPlayer.experienceLevel >= maxLevel && serverPlayer.experienceProgress > 0.0F) {
            if (RpgPlayerBridge.lifeGrowth(player).rank().hasNext()) {
                RpgPlayerBridge.lifeGrowth(player).addReserve((long) Math.floor(
                        serverPlayer.experienceProgress * ExperienceBalance.getXpNeededForLevel(player, maxLevel)));
            }
            serverPlayer.setExperiencePoints(0);
            cappedExperience = true;
        }
        int cappedTotalExperience = ExperienceBalance.getTotalExperienceForLevel(serverPlayer, maxLevel);
        if (cappedExperience || serverPlayer.experienceLevel >= maxLevel || serverPlayer.totalExperience > cappedTotalExperience) {
            serverPlayer.totalExperience = cappedTotalExperience;
        }

        AttributeContainer container = RpgPlayerBridge.attributes(serverPlayer);
        container.setLevel(Math.min(serverPlayer.experienceLevel, maxLevel));
        int pointDelta = normalizeAttributeBudget(serverPlayer, container, Math.min(serverPlayer.experienceLevel, maxLevel), notifyPlayer);
        if (pointDelta != 0 || cappedExperience) {
            container.markAllDirty();
        }

        if (notifyPlayer) {
            if (pointDelta < 0) {
                int budgetLevel = Math.max(0, Math.min(serverPlayer.experienceLevel, maxLevel));
                serverPlayer.sendSystemMessage(Component.literal(
                        "已校正異常可用屬性點：目前等級預算為 " + getPointBudget(serverPlayer, budgetLevel)
                                + " 點，已分配的屬性不會被重置。"
                ).withStyle(ChatFormatting.YELLOW));
            } else if (cappedExperience) {
                serverPlayer.sendSystemMessage(levelCapMessage(serverPlayer, maxLevel).withStyle(ChatFormatting.YELLOW));
            }
        }
    }

    public static int normalizeAttributeBudget(ServerPlayer player, boolean notifyPlayer) {
        int maxLevel = getEffectiveMaxLevel(player);
        AttributeContainer container = RpgPlayerBridge.attributes(player);
        return normalizeAttributeBudget(player, container, Math.min(player.experienceLevel, maxLevel), notifyPlayer);
    }

    /** LevelChange fires before vanilla assigns its new level. Use the bounded target budget. */
    public static int normalizeUpcomingLevelBudget(ServerPlayer player, int targetLevel) {
        return normalizeAttributeBudget(player, RpgPlayerBridge.attributes(player),
                Math.clamp(targetLevel, 0, getEffectiveMaxLevel(player)), false);
    }

    private static int normalizeAttributeBudget(ServerPlayer player, AttributeContainer container, int budgetLevel, boolean notifyPlayer) {
        int safeBudgetLevel = Math.max(0, budgetLevel);
        int budget = getPointBudget(player, safeBudgetLevel);
        int spent = getSpentPrimaryPoints(container);
        int expectedAvailable = Math.max(0, budget - spent);
        int before = container.getAvailablePoints();

        if (before == expectedAvailable) {
            return 0;
        }

        container.setAvailablePoints(expectedAvailable);
        int delta = expectedAvailable - before;
        if (delta < 0) {
            YiCheDeRPG.LOGGER.info("玩家 {} 的異常可用屬性點已校正：等級 {}，已分配 {}，可用點 {} -> {}，目前預算 {}。",
                    player.getName().getString(), safeBudgetLevel, spent, before, expectedAvailable, budget);
        } else if (notifyPlayer) {
            YiCheDeRPG.LOGGER.info("玩家 {} 的可用屬性點已補齊：等級 {}，已分配 {}，可用點 {} -> {}，目前預算 {}。",
                    player.getName().getString(), safeBudgetLevel, spent, before, expectedAvailable, budget);
        }
        return delta;
    }

    private static int getMaxPlayerLevel() {
        return com.yichede.yichederrpg.progression.LifeRank.MAX_LEVEL;
    }

    private static int getEffectiveMaxLevel(Player player) {
        int globalMax = getMaxPlayerLevel();
        if (!(player instanceof ServerPlayer serverPlayer)) {
            return globalMax;
        }
        return Math.max(1, Math.min(globalMax, getClassStageLevelCap(serverPlayer)));
    }

    private static int getClassStageLevelCap(ServerPlayer player) {
        return RpgPlayerBridge.lifeGrowth(player).rank().lastLevel();
    }

    private static PlayerClass getCurrentClass(ServerPlayer player) {
        try {
            ClassQuestContainer container = RpgPlayerBridge.classQuests(player);
            return container.getCurrentClass();
        } catch (Exception ignored) {
            return PlayerClass.NONE;
        }
    }

    private static boolean hasClassStageCap(ServerPlayer player, int maxLevel) {
        int stageCap = getClassStageLevelCap(player);
        return stageCap <= maxLevel && stageCap < getMaxPlayerLevel();
    }

    private static MutableComponent levelCapMessage(ServerPlayer player, int maxLevel) {
        return Component.translatable(
                hasClassStageCap(player, maxLevel)
                        ? "life_growth.yichederrpg.rank_limit"
                        : "life_growth.yichederrpg.max_level",
                maxLevel
        );
    }

    private static void sendLevelCapNotice(Player player, int maxLevel) {
        if (!(player instanceof ServerPlayer serverPlayer) || !hasClassStageCap(serverPlayer, maxLevel)) {
            return;
        }
        long gameTime = serverPlayer.level().getGameTime();
        long lastNotice = serverPlayer.getPersistentData().getLongOr(LEVEL_CAP_NOTICE_TICK_TAG, 0L);
        if (gameTime - lastNotice < LEVEL_CAP_NOTICE_COOLDOWN_TICKS) {
            return;
        }
        serverPlayer.getPersistentData().putLong(LEVEL_CAP_NOTICE_TICK_TAG, gameTime);
        com.yichede.yichederrpg.platform.RpgPlayerBridge.sendClientMessage(serverPlayer, levelCapMessage(serverPlayer, maxLevel).withStyle(ChatFormatting.YELLOW), false);
    }

    private static int getPointBudget(ServerPlayer player, int maxLevel) {
        return ClassQuestManager.attributePointBudget(player, maxLevel);
    }

    private static int getSpentPrimaryPoints(AttributeContainer container) {
        return getSpentPrimaryPoints(container, AttributeTypes.STRENGTH)
                + getSpentPrimaryPoints(container, AttributeTypes.AGILITY)
                + getSpentPrimaryPoints(container, AttributeTypes.VITALITY)
                + getSpentPrimaryPoints(container, AttributeTypes.INTELLIGENCE)
                + getSpentPrimaryPoints(container, AttributeTypes.LUCK);
    }

    private static int getSpentPrimaryPoints(AttributeContainer container, String attributeId) {
        return Math.max(0, (int) Math.floor(container.getBaseValue(attributeId) - PRIMARY_DEFAULT));
    }

}
