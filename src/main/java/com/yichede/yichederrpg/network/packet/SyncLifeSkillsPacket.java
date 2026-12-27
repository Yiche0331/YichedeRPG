package com.yichede.yichederrpg.network.packet;

import com.yichede.yichederrpg.YiCheDeRPG;
import com.yichede.yichederrpg.lifeskill.LifeSkillContainer;
import com.yichede.yichederrpg.lifeskill.LifeSkillType;
import com.yichede.yichederrpg.lifeskill.client.LifeSkillClientData;
import com.yichede.yichederrpg.network.ModNetworking;
import com.yichede.yichederrpg.platform.RpgNetworkBridge;
import com.yichede.yichederrpg.platform.RpgPlayerBridge;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

import java.util.HashMap;
import java.util.Map;

public record SyncLifeSkillsPacket(
        Map<String, Integer> levels,
        Map<String, Double> exp
) implements CustomPacketPayload {

    public static final Type<SyncLifeSkillsPacket> TYPE = com.yichede.yichederrpg.platform.RpgPayloadBridge.type("sync_life_skills");

    @SuppressWarnings({"null", "nullness"})
    public static final StreamCodec<ByteBuf, SyncLifeSkillsPacket> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.map(HashMap::new, ByteBufCodecs.STRING_UTF8, ByteBufCodecs.INT),
            SyncLifeSkillsPacket::levels,
            ByteBufCodecs.map(HashMap::new, ByteBufCodecs.STRING_UTF8, ByteBufCodecs.DOUBLE),
            SyncLifeSkillsPacket::exp,
            SyncLifeSkillsPacket::new
    );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(SyncLifeSkillsPacket packet, IPayloadContext context) {
        context.enqueueWork(() -> {
            LifeSkillClientData.update(packet.levels, packet.exp);
            if (YiCheDeRPG.LOGGER.isDebugEnabled()) {
                // localized log message removed
            }
        });
    }

    public static void sync(ServerPlayer player) {
        LifeSkillContainer container = RpgPlayerBridge.lifeSkills(player);
        Map<String, Integer> levels = new HashMap<>();
        Map<String, Double> exp = new HashMap<>();

        for (LifeSkillType type : LifeSkillType.values()) {
            levels.put(type.id(), container.getLevel(type));
            exp.put(type.id(), container.getExp(type));
        }

        RpgNetworkBridge.sendToPlayer(player, new SyncLifeSkillsPacket(levels, exp));
    }
}
