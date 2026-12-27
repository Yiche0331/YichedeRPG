package com.yichede.yichederrpg.network.packet.quest;

import com.yichede.yichederrpg.YiCheDeRPG;
import com.yichede.yichederrpg.api.RPGSystemAPI;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record RequestQuestRefreshPacket() implements CustomPacketPayload {
    
    public static final Type<RequestQuestRefreshPacket> TYPE = new Type<>(Identifier.fromNamespaceAndPath(YiCheDeRPG.MOD_ID, "request_quest_refresh"));
    
    public static final StreamCodec<FriendlyByteBuf, RequestQuestRefreshPacket> STREAM_CODEC = CustomPacketPayload.codec(
            (payload, buffer) -> {}, buffer -> new RequestQuestRefreshPacket());
    
    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
    
    public static void handle(RequestQuestRefreshPacket payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (context.player() instanceof ServerPlayer serverPlayer) {
                YiCheDeRPG.LOGGER.info("[任務請求] 收到來自玩家 {} 的主動刷新請求", serverPlayer.getName().getString());
                
                RPGSystemAPI.getQuestAPI().ifPresentOrElse(api -> {
                    // 主動調用 API 檢查刷新 (API 內已有 59s 緩衝)
                    api.getDailyQuests(serverPlayer);
                    // 無論是否觸發刷新，都強制同步一次，確保客戶端時間與伺服器一致
                    SyncQuestsPacket.sync(serverPlayer);
                    YiCheDeRPG.LOGGER.info("[任務請求] 已完成玩家 {} 的數據同步", serverPlayer.getName().getString());
                }, () -> {
                    YiCheDeRPG.LOGGER.error("[任務請求] 無法處理請求：QuestAPI 尚未註冊！");
                });
            }
        });
    }
}
