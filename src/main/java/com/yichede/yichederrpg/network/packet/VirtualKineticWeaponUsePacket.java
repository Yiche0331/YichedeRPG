package com.yichede.yichederrpg.network.packet;

import com.yichede.yichederrpg.equipment.VirtualKineticWeaponHandler;
import com.yichede.yichederrpg.network.ModNetworking;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record VirtualKineticWeaponUsePacket(boolean using) implements CustomPacketPayload {
    public static final Type<VirtualKineticWeaponUsePacket> TYPE = new Type<>(ModNetworking.id("virtual_kinetic_weapon_use"));

    public static final StreamCodec<ByteBuf, VirtualKineticWeaponUsePacket> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.BOOL,
            VirtualKineticWeaponUsePacket::using,
            VirtualKineticWeaponUsePacket::new
    );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(VirtualKineticWeaponUsePacket packet, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (!(context.player() instanceof ServerPlayer player)) {
                return;
            }
            if (packet.using()) {
                VirtualKineticWeaponHandler.start(player);
            } else {
                VirtualKineticWeaponHandler.stop(player);
            }
        });
    }
}
