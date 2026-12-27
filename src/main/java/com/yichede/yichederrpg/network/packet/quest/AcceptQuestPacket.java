package com.yichede.yichederrpg.network.packet.quest;

import com.yichede.yichederrpg.YiCheDeRPG;
import com.yichede.yichederrpg.api.quest.Quest;
import com.yichede.yichederrpg.quest.QuestConfig;
import com.yichede.yichederrpg.quest.QuestContainer;
import com.yichede.yichederrpg.quest.TutorialQuestManager;
import com.yichede.yichederrpg.quest.SpiritVeinMainQuestManager;
import com.yichede.yichederrpg.platform.RpgPlayerBridge;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record AcceptQuestPacket(String questId) implements CustomPacketPayload {

    public static final Type<AcceptQuestPacket> TYPE = new Type<>(Identifier.fromNamespaceAndPath(YiCheDeRPG.MOD_ID, "accept_quest"));

    public static final StreamCodec<FriendlyByteBuf, AcceptQuestPacket> STREAM_CODEC = CustomPacketPayload.codec(
            AcceptQuestPacket::write, AcceptQuestPacket::new);

    public AcceptQuestPacket(FriendlyByteBuf buffer) {
        this(buffer.readUtf());
    }

    public void write(FriendlyByteBuf buffer) {
        buffer.writeUtf(questId);
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(AcceptQuestPacket payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (context.player() instanceof ServerPlayer player) {
                QuestContainer container = RpgPlayerBridge.quests(player);
                long normalActiveQuests = container.getActiveQuests().values().stream()
                        .filter(quest -> !TutorialQuestManager.isTutorialQuest(quest))
                        .filter(quest -> !SpiritVeinMainQuestManager.isMainQuest(quest))
                        .count();
                if (normalActiveQuests >= QuestConfig.MAX_ACTIVE_QUESTS) {
                    com.yichede.yichederrpg.platform.RpgPlayerBridge.sendClientMessage(player, Component.translatable("message.yichederrpg.quest_active_full", QuestConfig.MAX_ACTIVE_QUESTS, QuestConfig.MAX_ACTIVE_QUESTS), false);
                    SyncQuestsPacket.sync(player);
                    return;
                }

                Quest target = container.getAvailableQuests().stream()
                        .filter(q -> q.id().equals(payload.questId()))
                        .filter(q -> !TutorialQuestManager.isTutorialQuest(q))
                        .filter(q -> !SpiritVeinMainQuestManager.isMainQuest(q))
                        .findFirst()
                        .orElse(null);

                if (target != null) {
                    container.acceptQuest(target);
                    com.yichede.yichederrpg.platform.RpgPlayerBridge.sendClientMessage(player, Component.translatable("message.yichederrpg.quest_accepted", target.displayName()), false);
                    SyncQuestsPacket.sync(player);
                }
            }
        });
    }
}
