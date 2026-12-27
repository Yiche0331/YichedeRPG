package com.yichede.yichederrpg.network.packet;

import com.yichede.yichederrpg.YiCheDeRPG;
import com.yichede.yichederrpg.api.RPGSystemAPI;
import com.yichede.yichederrpg.network.ModNetworking;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record UpgradeSkillPacket(String skillId) implements CustomPacketPayload {

    public static final Type<UpgradeSkillPacket> TYPE = new Type<>(ModNetworking.id("upgrade_skill"));

    public static final StreamCodec<ByteBuf, UpgradeSkillPacket> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.STRING_UTF8, UpgradeSkillPacket::skillId,
            UpgradeSkillPacket::new
    );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(UpgradeSkillPacket packet, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (context.player() instanceof ServerPlayer player) {
                RPGSystemAPI.getSkillAPI().ifPresent(skillAPI -> {
                    boolean success = skillAPI.upgradeSkill(player, packet.skillId);
                    if (success) {
                        com.yichede.yichederrpg.platform.RpgPlayerBridge.sendClientMessage(player, Component.translatable("message.yichederrpg.skill_upgrade_success"), true);
                        YiCheDeRPG.LOGGER.debug("Player {} upgraded skill {}", player.getName().getString(), packet.skillId);
                    } else {
                        com.yichede.yichederrpg.platform.RpgPlayerBridge.sendClientMessage(player, Component.translatable("message.yichederrpg.skill_upgrade_failed"), true);
                        YiCheDeRPG.LOGGER.debug("Player {} failed to upgrade skill {}", player.getName().getString(), packet.skillId);
                    }
                });
            }
        });
    }
}
