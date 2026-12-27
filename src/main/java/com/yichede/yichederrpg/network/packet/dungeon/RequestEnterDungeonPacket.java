package com.yichede.yichederrpg.network.packet.dungeon;

import com.yichede.yichederrpg.YiCheDeRPG;
import com.yichede.yichederrpg.dungeon.DungeonManager;
import com.yichede.yichederrpg.network.ModNetworking;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record RequestEnterDungeonPacket(String dungeonId, int challengeLevel, String difficulty) implements CustomPacketPayload {
    public RequestEnterDungeonPacket(String dungeonId) { this(dungeonId, 0, "normal"); }
    public static final Type<RequestEnterDungeonPacket> TYPE = new Type<>(ModNetworking.id("request_enter_dungeon"));

    public static final StreamCodec<ByteBuf, RequestEnterDungeonPacket> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.STRING_UTF8,
            RequestEnterDungeonPacket::dungeonId,
            ByteBufCodecs.VAR_INT,
            RequestEnterDungeonPacket::challengeLevel,
            ByteBufCodecs.STRING_UTF8,
            RequestEnterDungeonPacket::difficulty,
            RequestEnterDungeonPacket::new
    );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(final RequestEnterDungeonPacket payload, final IPayloadContext context) {
        YiCheDeRPG.LOGGER.info("收到副本進入請求: {}", payload.dungeonId);
        context.enqueueWork(() -> {
            if (context.player() instanceof ServerPlayer player) {
                YiCheDeRPG.LOGGER.info("正在為玩家 {} 處理副本進入...", player.getName().getString());
                DungeonManager.DungeonType.fromId(payload.dungeonId).ifPresentOrElse(type -> {
                    if (payload.challengeLevel < 0 || payload.challengeLevel > 500
                            || java.util.Arrays.stream(com.yichede.yichederrpg.dungeon.DungeonDifficulty.values()).noneMatch(d -> d.getId().equals(payload.difficulty))) return;
                    DungeonManager.enterDungeon(player, type, payload.challengeLevel, com.yichede.yichederrpg.dungeon.DungeonDifficulty.fromId(payload.difficulty));
                }, () -> {
                    YiCheDeRPG.LOGGER.warn("未知的副本類型 ID: {}", payload.dungeonId);
                    com.yichede.yichederrpg.platform.RpgPlayerBridge.sendClientMessage(player, Component.translatable("message.yichederrpg.dungeon_unknown_type"), false);
                });
            }
        });
    }
}
