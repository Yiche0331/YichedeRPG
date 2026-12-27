package com.yichede.yichederrpg.network.packet;

import com.yichede.yichederrpg.YiCheDeRPG;
import com.yichede.yichederrpg.network.ModNetworking;
import com.yichede.yichederrpg.platform.RpgNetworkBridge;
import com.yichede.yichederrpg.platform.RpgPlayerBridge;
import com.yichede.yichederrpg.skill.SkillContainer;
import com.yichede.yichederrpg.skill.client.SkillClientData;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

import java.util.HashMap;
import java.util.Map;

public record SyncSkillRunesPacket(
        Map<String, String> equippedRunes,
        Map<String, Integer> unlockedRuneLevels
) implements CustomPacketPayload {

    public static final Type<SyncSkillRunesPacket> TYPE = new Type<>(ModNetworking.id("sync_skill_runes"));

    public static final StreamCodec<ByteBuf, SyncSkillRunesPacket> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.map(HashMap::new, ByteBufCodecs.STRING_UTF8, ByteBufCodecs.STRING_UTF8),
            SyncSkillRunesPacket::equippedRunes,
            ByteBufCodecs.map(HashMap::new, ByteBufCodecs.STRING_UTF8, ByteBufCodecs.INT),
            SyncSkillRunesPacket::unlockedRuneLevels,
            SyncSkillRunesPacket::new
    );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(SyncSkillRunesPacket packet, IPayloadContext context) {
        context.enqueueWork(() -> {
            SkillClientData.updateRunes(packet.equippedRunes, packet.unlockedRuneLevels);
            YiCheDeRPG.LOGGER.debug("Synced skill rune data: {} equipped, {} unlocked",
                    packet.equippedRunes.size(), packet.unlockedRuneLevels.size());
        });
    }

    public static void sync(ServerPlayer player) {
        SkillContainer container = RpgPlayerBridge.skills(player);
        RpgNetworkBridge.sendToPlayer(player, new SyncSkillRunesPacket(
                new HashMap<>(container.getEquippedRunes()),
                new HashMap<>(container.getUnlockedRuneLevels())
        ));
    }
}
