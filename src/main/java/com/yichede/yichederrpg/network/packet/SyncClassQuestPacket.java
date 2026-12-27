package com.yichede.yichederrpg.network.packet;

import com.yichede.yichederrpg.job.ClassQuestContainer;
import com.yichede.yichederrpg.job.client.ClassQuestClientData;
import com.yichede.yichederrpg.network.ModNetworking;
import com.yichede.yichederrpg.platform.RpgNetworkBridge;
import com.yichede.yichederrpg.platform.RpgPlayerBridge;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record SyncClassQuestPacket(
        String advancementStageId,
        String activeAdvancementQuestId,
        int kills,
        int secondaryProgress,
        boolean materialsSubmitted,
        boolean trainingActive,
        boolean trainingCleared,
        int advancementTier,
        int accumulatedGrowthLevel,
        String firstJobSupplyFlow,
        String secondJobSupplyFlow,
        String thirdJobSupplyFlow
) implements CustomPacketPayload {
    public static final Type<SyncClassQuestPacket> TYPE = new Type<>(ModNetworking.id("sync_class_quest"));

    public static final StreamCodec<ByteBuf, SyncClassQuestPacket> STREAM_CODEC = new StreamCodec<>() {
        @Override
        public SyncClassQuestPacket decode(ByteBuf buffer) {
            String advancementStageId = ByteBufCodecs.STRING_UTF8.decode(buffer);
            String activeAdvancementQuestId = ByteBufCodecs.STRING_UTF8.decode(buffer);
            int kills = ByteBufCodecs.INT.decode(buffer);
            int secondaryProgress = ByteBufCodecs.INT.decode(buffer);
            boolean materialsSubmitted = ByteBufCodecs.BOOL.decode(buffer);
            boolean trainingActive = ByteBufCodecs.BOOL.decode(buffer);
            boolean trainingCleared = ByteBufCodecs.BOOL.decode(buffer);
            int advancementTier = ByteBufCodecs.INT.decode(buffer);
            int accumulatedGrowthLevel = ByteBufCodecs.INT.decode(buffer);
            String firstJobSupplyFlow = ByteBufCodecs.STRING_UTF8.decode(buffer);
            String secondJobSupplyFlow = ByteBufCodecs.STRING_UTF8.decode(buffer);
            String thirdJobSupplyFlow = ByteBufCodecs.STRING_UTF8.decode(buffer);
            return new SyncClassQuestPacket(
                    advancementStageId,
                    activeAdvancementQuestId,
                    kills,
                    secondaryProgress,
                    materialsSubmitted,
                    trainingActive,
                    trainingCleared,
                    advancementTier,
                    accumulatedGrowthLevel,
                    firstJobSupplyFlow,
                    secondJobSupplyFlow,
                    thirdJobSupplyFlow
            );
        }

        @Override
        public void encode(ByteBuf buffer, SyncClassQuestPacket packet) {
            ByteBufCodecs.STRING_UTF8.encode(buffer, packet.advancementStageId());
            ByteBufCodecs.STRING_UTF8.encode(buffer, packet.activeAdvancementQuestId());
            ByteBufCodecs.INT.encode(buffer, packet.kills());
            ByteBufCodecs.INT.encode(buffer, packet.secondaryProgress());
            ByteBufCodecs.BOOL.encode(buffer, packet.materialsSubmitted());
            ByteBufCodecs.BOOL.encode(buffer, packet.trainingActive());
            ByteBufCodecs.BOOL.encode(buffer, packet.trainingCleared());
            ByteBufCodecs.INT.encode(buffer, packet.advancementTier());
            ByteBufCodecs.INT.encode(buffer, packet.accumulatedGrowthLevel());
            ByteBufCodecs.STRING_UTF8.encode(buffer, packet.firstJobSupplyFlow());
            ByteBufCodecs.STRING_UTF8.encode(buffer, packet.secondJobSupplyFlow());
            ByteBufCodecs.STRING_UTF8.encode(buffer, packet.thirdJobSupplyFlow());
        }
    };

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(SyncClassQuestPacket packet, IPayloadContext context) {
        context.enqueueWork(() -> ClassQuestClientData.update(
                packet.advancementStageId(),
                packet.activeAdvancementQuestId(),
                packet.kills(),
                packet.secondaryProgress(),
                packet.materialsSubmitted(),
                packet.trainingActive(),
                packet.trainingCleared(),
                packet.advancementTier(),
                packet.accumulatedGrowthLevel(),
                packet.firstJobSupplyFlow(),
                packet.secondJobSupplyFlow(),
                packet.thirdJobSupplyFlow()
        ));
    }

    public static void sync(ServerPlayer player) {
        ClassQuestContainer container = RpgPlayerBridge.classQuests(player);
        RpgNetworkBridge.sendToPlayer(player, new SyncClassQuestPacket(
                container.getAdvancementStage().id(),
                container.getActiveAdvancementQuest().id(),
                container.getKills(),
                container.getSecondaryProgress(),
                container.isMaterialsSubmitted(),
                container.isTrainingActive(),
                container.isTrainingCleared(),
                container.getAdvancementTier(),
                container.getAccumulatedGrowthLevel(),
                container.getStarterSupplyFlow(1),
                container.getStarterSupplyFlow(2),
                container.getStarterSupplyFlow(3)
        ));
    }
}
