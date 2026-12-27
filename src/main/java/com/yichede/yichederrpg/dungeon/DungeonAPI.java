package com.yichede.yichederrpg.dungeon;

import com.yichede.yichederrpg.YiCheDeRPG;
import com.yichede.yichederrpg.api.RPGSystemAPI;
import com.yichede.yichederrpg.platform.RpgPlayerBridge;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.event.entity.living.LivingDropsEvent;

import java.util.Arrays;
import java.util.Optional;
import java.util.UUID;

/** Server-thread entry points. No mutable registries, sessions or loot containers escape. */
public final class DungeonAPI {
    private final AncientCaveInstances caves = new AncientCaveInstances();
    private final DungeonRewards rewards = new DungeonRewards();

    DungeonAPI() {}

    public static DungeonAPI get() {
        return RPGSystemAPI.getAPI(DungeonAPI.class)
                .orElseThrow(() -> new IllegalStateException("副本模組尚未載入"));
    }

    public AncientCaveInstances ancientCaves() {
        return caves;
    }

    public DungeonRewards rewards() {
        return rewards;
    }

    static boolean invalidChallenge(int challengeLevel, String difficulty) {
        return challengeLevel < 0 || challengeLevel > 500
                || Arrays.stream(DungeonDifficulty.values()).noneMatch(d -> d.getId().equals(difficulty));
    }

    public void requestEntry(ServerPlayer player, String dungeonId, int challengeLevel, String difficulty) {
        DungeonManager.DungeonType.fromId(dungeonId).ifPresentOrElse(type -> {
            if (invalidChallenge(challengeLevel, difficulty)) return;
            DungeonManager.enterDungeon(player, type, challengeLevel, DungeonDifficulty.fromId(difficulty));
        }, () -> {
            YiCheDeRPG.LOGGER.warn("未知的副本類型 ID: {}", dungeonId);
            RpgPlayerBridge.sendClientMessage(player, Component.translatable("message.yichederrpg.dungeon_unknown_type"), false);
        });
    }

    public void acceptInvite(ServerPlayer player, UUID sessionId) {
        DungeonEntryInviteManager.accept(player.level().getServer(), player, sessionId);
    }

    public void declineInvite(ServerPlayer player, UUID sessionId) {
        DungeonEntryInviteManager.decline(player.level().getServer(), player, sessionId);
    }

    public int cancel(ServerPlayer player) {
        return DungeonSessions.cancel(player);
    }

    public record Instance(UUID id, String typeId, int targetLevel, boolean riftBossPhase, boolean animalTransportUsed) {
        static Instance from(DungeonSavedData.InstanceInfo info) {
            return new Instance(info.uuid(), info.typeId(), info.targetLevel(),
                    "rift".equals(info.typeId()) && info.riftProgress() >= 1.0f, info.animalTransportUsed());
        }
    }

    public Optional<Instance> instanceAt(ServerLevel level, BlockPos pos) {
        return DungeonManager.findInstanceAt(level, pos).map(Instance::from);
    }

    public void markAnimalTransportUsed(ServerLevel level, UUID instanceId) {
        DungeonSavedData.get(level).markAnimalTransportUsed(instanceId);
    }

    public void openLoot(ServerPlayer player) {
        LootChestInteractionHandler.openLootGui(player, player.level());
    }

    public void addReward(ServerLevel level, UUID playerId, ItemStack stack) {
        DungeonLootSavedData.get(level).addLoot(playerId, stack);
    }

    public boolean redirectBonusDrop(ServerLevel level, ServerPlayer player, BlockPos source, ItemStack stack) {
        return DungeonMiningLootHandler.redirectBonusDrop(level, player, source, stack);
    }

    public void redirectMobDrops(LivingDropsEvent event) {
        DungeonLootRouting.redirect(event);
    }
}
