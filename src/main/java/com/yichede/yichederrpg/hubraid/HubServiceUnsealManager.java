package com.yichede.yichederrpg.hubraid;

import com.yichede.yichederrpg.dimension.HubIslandGenerator;
import com.yichede.yichederrpg.dimension.ModDimensions;
import com.yichede.yichederrpg.network.packet.OpenHubServiceUnsealScreenPacket;
import com.yichede.yichederrpg.platform.RpgNetworkBridge;
import com.yichede.yichederrpg.registry.ModBlocks;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

import java.util.List;

public final class HubServiceUnsealManager {
    // Weak level keys do not retain worlds after integrated-server shutdown.
    private static final java.util.Map<ServerLevel, MaintenanceTickGate> CORE_CHECKS = new java.util.WeakHashMap<>();
    private static final double INTERACT_RANGE_SQR = 10.0D * 10.0D;

    private HubServiceUnsealManager() {
    }

    public static BlockPos corePos() {
        return HubIslandGenerator.getSpiritPoolCorePos().above(3);
    }

    private static BlockPos legacyCorePos() {
        return HubIslandGenerator.getSpiritPoolCorePos().above(4);
    }

    public static boolean isUnsealCore(ServerLevel level, BlockPos pos) {
        return level != null && ModDimensions.isRPGHub(level) && corePos().equals(pos);
    }

    public static void ensureCoreBlock(ServerLevel hub) {
        if (hub == null || !ModDimensions.isRPGHub(hub) || !HubIslandGenerator.isIslandReady(hub)) {
            return;
        }
        BlockPos pos = corePos();
        if (hub.getChunkSource().getChunkNow(pos.getX() >> 4, pos.getZ() >> 4) == null) return;
        BlockPos legacyPos = legacyCorePos();
        if (!legacyPos.equals(pos) && hub.getBlockState(legacyPos).is(ModBlocks.HUB_RAID_CORE.get())) {
            hub.setBlock(legacyPos, Blocks.AIR.defaultBlockState(), 3);
        }
        BlockState state = hub.getBlockState(pos);
        if (state.is(ModBlocks.HUB_RAID_CORE.get())) {
            return;
        }
        if (state.isAir()) {
            hub.setBlock(pos, ModBlocks.HUB_RAID_CORE.get().defaultBlockState(), 3);
        }
    }

    public static void onRaidFailed(ServerLevel hub, HubRaidSavedData data) {
        data.serviceUnsealProgress = 0;
        data.setDirty();
        ensureCoreBlock(hub);
    }

    public static void tick(ServerLevel hub, HubRaidSavedData data, long now) {
        if (hub != null && !hub.players().isEmpty()
                && CORE_CHECKS.computeIfAbsent(hub, ignored -> new MaintenanceTickGate()).due(now, 20)) {
            ensureCoreBlock(hub);
        }
        if (data.serviceUnsealProgress > 0) {
            data.serviceUnsealProgress = 0;
            data.setDirty();
        }
    }

    public static void openScreen(ServerPlayer player) {
        RpgNetworkBridge.sendToPlayer(player, OpenHubServiceUnsealScreenPacket.from(snapshot(player)));
    }

    public static void submitFromPlayer(ServerPlayer player) {
        if (!(player.level() instanceof ServerLevel hub) || !ModDimensions.isRPGHub(hub)) {
            player.sendSystemMessage(Component.literal("只能在空島靈脈核心前查看狀態。").withStyle(ChatFormatting.GRAY));
            return;
        }
        if (player.distanceToSqr(corePos().getX() + 0.5D, corePos().getY() + 0.5D, corePos().getZ() + 0.5D) > INTERACT_RANGE_SQR) {
            player.sendSystemMessage(Component.literal("請靠近靈脈核心查看狀態。").withStyle(ChatFormatting.GRAY));
            openScreen(player);
            return;
        }

        HubRaidSavedData data = HubRaidSavedData.get(hub.getServer());
        if (data.serviceUnsealProgress > 0) {
            data.serviceUnsealProgress = 0;
            data.setDirty();
        }
        player.sendSystemMessage(Component.literal("新突襲規則不再封印 NPC，無需提交解封材料。")
                .withStyle(ChatFormatting.GRAY));
        openScreen(player);
    }

    public static OpenHubServiceUnsealScreenPacket.Snapshot snapshot(ServerPlayer player) {
        return new OpenHubServiceUnsealScreenPacket.Snapshot(
                false,
                0,
                0,
                0L,
                0L,
                "空島 NPC 功能不再因突襲失敗而封印。失敗後 1 小時內，靈能工具耗時為 1.5 倍，聚靈池效率降為三分之一。",
                false,
                List.of()
        );
    }

}
