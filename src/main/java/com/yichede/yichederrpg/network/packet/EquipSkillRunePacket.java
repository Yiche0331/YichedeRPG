package com.yichede.yichederrpg.network.packet;

import com.yichede.yichederrpg.YiCheDeRPG;
import com.yichede.yichederrpg.network.ModNetworking;
import com.yichede.yichederrpg.platform.RpgPlayerBridge;
import com.yichede.yichederrpg.skill.rune.SkillRuneManager;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record EquipSkillRunePacket(String skillId, String runeId) implements CustomPacketPayload {

    public static final Type<EquipSkillRunePacket> TYPE = new Type<>(ModNetworking.id("equip_skill_rune"));

    public static final StreamCodec<ByteBuf, EquipSkillRunePacket> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.STRING_UTF8, EquipSkillRunePacket::skillId,
            ByteBufCodecs.STRING_UTF8, EquipSkillRunePacket::runeId,
            EquipSkillRunePacket::new
    );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(EquipSkillRunePacket packet, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (!(context.player() instanceof ServerPlayer player)) {
                return;
            }

            SkillRuneManager.EquipResult result = SkillRuneManager.equipRune(player, packet.skillId, packet.runeId);
            if (result == SkillRuneManager.EquipResult.SUCCESS) {
                RpgPlayerBridge.sendClientMessage(player, Component.literal("\u6280\u80fd\u7b26\u6587\u5df2\u66f4\u65b0"), true);
            } else {
                RpgPlayerBridge.sendClientMessage(player, Component.literal("\u7121\u6cd5\u88dd\u5099\u6b64\u6280\u80fd\u7b26\u6587\uff1a" + result.name()), true);
            }
            YiCheDeRPG.LOGGER.debug("Player {} equip rune {} for {}: {}",
                    player.getName().getString(), packet.runeId, packet.skillId, result);
        });
    }
}
