package com.yichede.yichederrpg.network.packet.quest;

import com.yichede.yichederrpg.YiCheDeRPG;
import com.yichede.yichederrpg.platform.RpgPlayerBridge;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import com.yichede.yichederrpg.quest.SpiritVeinMainQuestManager;
import com.yichede.yichederrpg.quest.TutorialQuestManager;

public record AbandonQuestPacket(String questId) implements CustomPacketPayload {
    public static final Type<AbandonQuestPacket> TYPE = new Type<>(Identifier.fromNamespaceAndPath(YiCheDeRPG.MOD_ID, "abandon_quest"));
    public static final StreamCodec<FriendlyByteBuf, AbandonQuestPacket> STREAM_CODEC = CustomPacketPayload.codec(
            AbandonQuestPacket::write, AbandonQuestPacket::new);

    public AbandonQuestPacket(FriendlyByteBuf buffer) {
        this(buffer.readUtf());
    }

    public void write(FriendlyByteBuf buffer) {
        buffer.writeUtf(questId);
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(AbandonQuestPacket payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (context.player() instanceof ServerPlayer player) {
                var container = RpgPlayerBridge.quests(player);
                var quest = container.getActiveQuests().get(payload.questId());
                if (quest != null && !TutorialQuestManager.isTutorialQuest(quest)
                        && !SpiritVeinMainQuestManager.isMainQuest(quest)) {
                    container.abandonQuest(payload.questId());
                    com.yichede.yichederrpg.platform.RpgPlayerBridge.sendClientMessage(player, Component.translatable("message.yichederrpg.quest_abandoned"), false);
                }
                SyncQuestsPacket.sync(player);
            }
        });
    }
}
