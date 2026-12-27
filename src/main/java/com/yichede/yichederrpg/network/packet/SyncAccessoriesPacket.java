package com.yichede.yichederrpg.network.packet;

import com.yichede.yichederrpg.accessory.AccessoryContainer;
import com.yichede.yichederrpg.network.ModNetworking;
import com.yichede.yichederrpg.platform.RpgNetworkBridge;
import com.yichede.yichederrpg.platform.RpgPlayerBridge;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;

public record SyncAccessoriesPacket(
        List<ItemStack> items
) implements CustomPacketPayload {

    public static final Type<SyncAccessoriesPacket> TYPE = new Type<>(ModNetworking.id("sync_accessories"));

    public static final StreamCodec<RegistryFriendlyByteBuf, SyncAccessoriesPacket> STREAM_CODEC =
            new StreamCodec<>() {
                @Override
                public SyncAccessoriesPacket decode(RegistryFriendlyByteBuf buf) {
                    int size = buf.readByte();
                    List<ItemStack> items = new ArrayList<>(size);
                    for (int i = 0; i < size; i++) {
                        items.add(ItemStack.OPTIONAL_STREAM_CODEC.decode(buf));
                    }
                    return new SyncAccessoriesPacket(items);
                }

                @Override
                public void encode(RegistryFriendlyByteBuf buf, SyncAccessoriesPacket packet) {
                    buf.writeByte(packet.items.size());
                    for (ItemStack stack : packet.items) {
                        ItemStack.OPTIONAL_STREAM_CODEC.encode(buf, stack);
                    }
                }
            };

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void sync(ServerPlayer player) {
        AccessoryContainer container = RpgPlayerBridge.accessories(player);
        List<ItemStack> items = new ArrayList<>(AccessoryContainer.SLOT_COUNT);
        for (int i = 0; i < AccessoryContainer.SLOT_COUNT; i++) {
            items.add(container.getItem(i).copy());
        }
        RpgNetworkBridge.sendToPlayer(player, new SyncAccessoriesPacket(items));
    }
}
