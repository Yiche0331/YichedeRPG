package com.yichede.yichederrpg.network.packet;

import com.yichede.yichederrpg.menu.AlchemyFurnaceMenu;
import com.yichede.yichederrpg.network.ModNetworking;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record InjectAlchemyManaPacket() implements CustomPacketPayload {
    public static final Type<InjectAlchemyManaPacket> TYPE = new Type<>(ModNetworking.id("inject_alchemy_mana"));

    public static final StreamCodec<FriendlyByteBuf, InjectAlchemyManaPacket> STREAM_CODEC = new StreamCodec<>() {
        @Override
        public InjectAlchemyManaPacket decode(FriendlyByteBuf buf) {
            return new InjectAlchemyManaPacket();
        }

        @Override
        public void encode(FriendlyByteBuf buf, InjectAlchemyManaPacket packet) {
        }
    };

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(InjectAlchemyManaPacket packet, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (!(context.player() instanceof ServerPlayer player)) {
                return;
            }
            if (!(player.containerMenu instanceof AlchemyFurnaceMenu menu) || menu.blockEntity() == null) {
                return;
            }
            menu.blockEntity().injectMana(player);
            menu.broadcastChanges();
        });
    }
}
