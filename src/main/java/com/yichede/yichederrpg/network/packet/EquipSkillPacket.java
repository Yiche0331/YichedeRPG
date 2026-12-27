package com.yichede.yichederrpg.network.packet;

import com.yichede.yichederrpg.YiCheDeRPG;
import com.yichede.yichederrpg.api.RPGSystemAPI;
import com.yichede.yichederrpg.network.ModNetworking;
import com.yichede.yichederrpg.quest.TutorialQuestManager;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record EquipSkillPacket(
        String skillId,
        int slot,
        boolean unequip,
        boolean activeSlot
) implements CustomPacketPayload {

    public static final Type<EquipSkillPacket> TYPE = new Type<>(ModNetworking.id("equip_skill"));

    public static final StreamCodec<ByteBuf, EquipSkillPacket> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.STRING_UTF8, EquipSkillPacket::skillId,
            ByteBufCodecs.INT, EquipSkillPacket::slot,
            ByteBufCodecs.BOOL, EquipSkillPacket::unequip,
            ByteBufCodecs.BOOL, EquipSkillPacket::activeSlot,
            EquipSkillPacket::new
    );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(EquipSkillPacket packet, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (!(context.player() instanceof ServerPlayer player)) {
                return;
            }

            RPGSystemAPI.getSkillAPI().ifPresent(skillAPI -> {
                if (packet.unequip) {
                    skillAPI.unequipSkill(player, packet.slot, packet.activeSlot);
                    YiCheDeRPG.LOGGER.debug("Player {} unequipped {} skill slot {}",
                            player.getName().getString(), packet.activeSlot ? "active" : "passive", packet.slot);
                    return;
                }

                boolean success = skillAPI.equipSkill(player, packet.skillId, packet.slot, packet.activeSlot);
                if (success) {
                    TutorialQuestManager.recordSkillEquipped(player, packet.activeSlot);
                }
                YiCheDeRPG.LOGGER.debug("Player {} equipped {} skill {} to slot {}: {}",
                        player.getName().getString(), packet.activeSlot ? "active" : "passive",
                        packet.skillId, packet.slot, success);
            });
        });
    }
}
