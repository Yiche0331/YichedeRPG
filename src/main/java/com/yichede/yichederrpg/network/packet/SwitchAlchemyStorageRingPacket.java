package com.yichede.yichederrpg.network.packet;

import com.yichede.yichederrpg.menu.AlchemyFurnaceMenu;
import com.yichede.yichederrpg.network.ModNetworking;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record SwitchAlchemyStorageRingPacket(boolean herbRing, int direction) implements CustomPacketPayload {
    public static final Type<SwitchAlchemyStorageRingPacket> TYPE = new Type<>(ModNetworking.id("switch_alchemy_storage_ring"));

    public static final StreamCodec<FriendlyByteBuf, SwitchAlchemyStorageRingPacket> STREAM_CODEC = new StreamCodec<>() {
        @Override
        public SwitchAlchemyStorageRingPacket decode(FriendlyByteBuf buf) {
            return new SwitchAlchemyStorageRingPacket(buf.readBoolean(), buf.readVarInt());
        }

        @Override
        public void encode(FriendlyByteBuf buf, SwitchAlchemyStorageRingPacket packet) {
            buf.writeBoolean(packet.herbRing());
            buf.writeVarInt(packet.direction());
        }
    };

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(SwitchAlchemyStorageRingPacket packet, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (!(context.player() instanceof ServerPlayer player)) {
                return;
            }
            if (player.containerMenu instanceof AlchemyFurnaceMenu menu) {
                menu.switchStorageRing(packet.herbRing(), packet.direction());
            }
        });
    }
}
