package com.yichede.yichederrpg.network.packet;

import com.yichede.yichederrpg.menu.SpiritForgingAnvilMenu;
import com.yichede.yichederrpg.network.ModNetworking;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record SetSpiritForgingAnvilNamePacket(int containerId, String name) implements CustomPacketPayload {
    public static final Type<SetSpiritForgingAnvilNamePacket> TYPE =
            new Type<>(ModNetworking.id("set_spirit_forging_anvil_name"));

    public static final StreamCodec<FriendlyByteBuf, SetSpiritForgingAnvilNamePacket> STREAM_CODEC = new StreamCodec<>() {
        @Override
        public SetSpiritForgingAnvilNamePacket decode(FriendlyByteBuf buf) {
            return new SetSpiritForgingAnvilNamePacket(buf.readVarInt(), buf.readUtf(50));
        }

        @Override
        public void encode(FriendlyByteBuf buf, SetSpiritForgingAnvilNamePacket packet) {
            buf.writeVarInt(packet.containerId());
            buf.writeUtf(packet.name, 50);
        }
    };

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(SetSpiritForgingAnvilNamePacket packet, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (!(context.player() instanceof ServerPlayer player)) {
                return;
            }
            if (!(player.containerMenu instanceof SpiritForgingAnvilMenu menu)
                    || menu.containerId != packet.containerId() || !menu.stillValid(player)) {
                return;
            }
            menu.setItemName(packet.name());
            menu.broadcastChanges();
        });
    }
}
