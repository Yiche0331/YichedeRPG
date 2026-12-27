package com.yichede.yichederrpg.network.packet;

import com.yichede.yichederrpg.YiCheDeRPG;
import com.yichede.yichederrpg.api.RPGSystemAPI;
import com.yichede.yichederrpg.job.ClassQuestManager;
import com.yichede.yichederrpg.network.ModNetworking;
import com.yichede.yichederrpg.platform.RpgPlayerBridge;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.protocol.common.ClientboundCustomPayloadPacket;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

@SuppressWarnings("null")
public record AllocatePointPacket(
    String attributeId,
    int amount
) implements CustomPacketPayload {
    
    public static final Type<AllocatePointPacket> TYPE = new Type<>(ModNetworking.id("allocate_point"));
    
    public static final StreamCodec<ByteBuf, AllocatePointPacket> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.STRING_UTF8, AllocatePointPacket::attributeId,
            ByteBufCodecs.INT, AllocatePointPacket::amount,
            AllocatePointPacket::new
    );
    
    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
    
    public static void handle(AllocatePointPacket packet, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (context.player() instanceof ServerPlayer player) {
                var attrAPI = RPGSystemAPI.getAttributeAPI();
                if (attrAPI.isPresent()) {
                    boolean success = attrAPI.get().allocatePoint(player, packet.attributeId, packet.amount);
                    YiCheDeRPG.LOGGER.debug("玩家 {} 分配 {} 點到 {}: {}", 
                            player.getName().getString(), packet.amount, packet.attributeId, success);
                    
                    if (success) {
                        // 同步最新屬性與點數
                        var container = RpgPlayerBridge.attributes(player);
                        var api = (com.yichede.yichederrpg.attribute.AttributeAPIImpl) attrAPI.get();
                        api.applyImmediateHealth(player);
                        var definitions = api.getDefinitions();
                        var snapshot = definitions.keySet().stream().collect(
                                java.util.stream.Collectors.toMap(
                                        id -> id,
                                        id -> api.getAttribute(player, id)
                                )
                        );
                        var baseSnapshot = definitions.keySet().stream().collect(
                                java.util.stream.Collectors.toMap(
                                        id -> id,
                                        id -> api.getBaseAttribute(player, id)
                                )
                        );
                        player.connection.send(new ClientboundCustomPayloadPacket(
                                new com.yichede.yichederrpg.network.packet.SyncAttributesPacket(
                                        snapshot,
                                        baseSnapshot,
                                        container.getAvailablePoints(),
                                        ClassQuestManager.data(player).getAdvancementStage().id()
                                )
                        ));
                    }
                }
            }
        });
    }
}

