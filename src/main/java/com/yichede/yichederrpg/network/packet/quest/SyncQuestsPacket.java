package com.yichede.yichederrpg.network.packet.quest;

import com.yichede.yichederrpg.api.quest.Quest;
import com.yichede.yichederrpg.network.ModNetworking;
import com.yichede.yichederrpg.platform.RpgNetworkBridge;
import com.yichede.yichederrpg.quest.QuestContainer;
import com.yichede.yichederrpg.quest.QuestProgressHelper;
import com.yichede.yichederrpg.quest.QuestRewardResolver;
import com.yichede.yichederrpg.quest.client.QuestClientData;
import com.yichede.yichederrpg.platform.RpgPlayerBridge;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

import java.util.Comparator;
import java.util.List;

public record SyncQuestsPacket(
        List<Quest> availableQuests,
        List<Quest> activeQuests,
        long lastRefreshTime
) implements CustomPacketPayload {

    public static final Type<SyncQuestsPacket> TYPE = new Type<>(ModNetworking.id("sync_quests"));
    private static final StreamCodec<ByteBuf, List<Quest>> QUEST_LIST_CODEC =
            ByteBufCodecs.fromCodec(QuestContainer.QUEST_CODEC, net.minecraft.nbt.NbtAccounter::defaultQuota)
                    .apply(ByteBufCodecs.list());

    public static final StreamCodec<ByteBuf, SyncQuestsPacket> STREAM_CODEC = new StreamCodec<>() {
        @Override
        public SyncQuestsPacket decode(ByteBuf buffer) {
            List<Quest> available = QUEST_LIST_CODEC.decode(buffer);
            List<Quest> active = QUEST_LIST_CODEC.decode(buffer);
            long lastRefresh = buffer.readLong();
            return new SyncQuestsPacket(available, active, lastRefresh);
        }

        @Override
        public void encode(ByteBuf buffer, SyncQuestsPacket packet) {
            QUEST_LIST_CODEC.encode(buffer, packet.availableQuests());
            QUEST_LIST_CODEC.encode(buffer, packet.activeQuests());
            buffer.writeLong(packet.lastRefreshTime());
        }
    };

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(SyncQuestsPacket packet, IPayloadContext context) {
        context.enqueueWork(() ->
                QuestClientData.update(packet.availableQuests(), packet.activeQuests(), packet.lastRefreshTime()));
    }

    public static void sync(ServerPlayer player) {
        QuestContainer container = RpgPlayerBridge.quests(player);
        List<Quest> available = container.getAvailableQuests().stream()
                .map(quest -> QuestRewardResolver.forDisplay(player, quest))
                .toList();
        List<Quest> active = container.getActiveQuests().values().stream()
                .map(quest -> QuestProgressHelper.forDisplay(player, quest))
                .map(quest -> QuestRewardResolver.forDisplay(player, quest))
                .filter(QuestProgressHelper::shouldShowOnHud)
                .sorted(Comparator.comparingInt(QuestProgressHelper::hudOrder).thenComparing(Quest::id))
                .toList();
        RpgNetworkBridge.sendToPlayer(player, new SyncQuestsPacket(available, active, container.getLastRefreshTime()));
    }
}
