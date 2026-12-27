package com.yichede.yichederrpg.network.packet.quest;

import com.yichede.yichederrpg.YiCheDeRPG;
import com.yichede.yichederrpg.api.RPGSystemAPI;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import com.yichede.yichederrpg.platform.RpgPlayerBridge;
import com.yichede.yichederrpg.quest.SpiritVeinMainQuestManager;

public record CompleteQuestPacket(String questId) implements CustomPacketPayload {
    
    public static final Type<CompleteQuestPacket> TYPE = new Type<>(Identifier.fromNamespaceAndPath(YiCheDeRPG.MOD_ID, "complete_quest"));
    
    public static final StreamCodec<FriendlyByteBuf, CompleteQuestPacket> STREAM_CODEC = CustomPacketPayload.codec(
            CompleteQuestPacket::write, CompleteQuestPacket::new);
    
    public CompleteQuestPacket(FriendlyByteBuf buffer) {
        this(buffer.readUtf());
    }
    
    public void write(FriendlyByteBuf buffer) {
        buffer.writeUtf(questId);
    }
    
    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
    
    public static void handle(CompleteQuestPacket payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (context.player() instanceof ServerPlayer player) {
                var quest = RpgPlayerBridge.quests(player).getActiveQuests().get(payload.questId());
                if (SpiritVeinMainQuestManager.isMainQuest(quest)) {
                    com.yichede.yichederrpg.platform.RpgPlayerBridge.sendClientMessage(player,
                            Component.translatable("message.yichederrpg.main_quest.wrong_report_npc"), false);
                    return;
                }
                RPGSystemAPI.getQuestAPI().ifPresent(api -> {
                    // 使用原子化的提交方法 (包含檢查、扣除、領獎與同步)
                    if (api.submitQuest(player, payload.questId())) {
                        com.yichede.yichederrpg.platform.RpgPlayerBridge.sendClientMessage(player, Component.translatable("message.yichederrpg.quest_complete_success"), false);
                    } else {
                        com.yichede.yichederrpg.platform.RpgPlayerBridge.sendClientMessage(player, Component.translatable("message.yichederrpg.quest_complete_failed"), false);
                    }
                });
            }
        });
    }
}
