package com.yichede.yichederrpg.network.packet;

import com.yichede.yichederrpg.menu.LootChestMenu;
import com.yichede.yichederrpg.network.ModNetworking;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record LootChestActionPacket(int action) implements CustomPacketPayload {
    public static final int PREVIOUS_PAGE = -1;
    public static final int NEXT_PAGE = 1;
    public static final int CLAIM_ALL = 100;

    public static final Type<LootChestActionPacket> TYPE = new Type<>(ModNetworking.id("loot_chest_action"));

    public static final StreamCodec<FriendlyByteBuf, LootChestActionPacket> STREAM_CODEC = new StreamCodec<>() {
        @Override
        public LootChestActionPacket decode(FriendlyByteBuf buf) {
            return new LootChestActionPacket(buf.readVarInt());
        }

        @Override
        public void encode(FriendlyByteBuf buf, LootChestActionPacket packet) {
            buf.writeVarInt(packet.action());
        }
    };

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(LootChestActionPacket packet, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (!(context.player() instanceof ServerPlayer player)) {
                return;
            }
            if (!(player.containerMenu instanceof LootChestMenu menu)) {
                return;
            }

            if (packet.action() == CLAIM_ALL) {
                menu.claimAll(player);
                return;
            }
            if (packet.action() == PREVIOUS_PAGE || packet.action() == NEXT_PAGE) {
                menu.changePage(packet.action());
            }
        });
    }
}
