package com.yichede.yichederrpg.network.packet;

import com.yichede.yichederrpg.api.RPGSystemAPI;
import com.yichede.yichederrpg.api.Rarity;
import com.yichede.yichederrpg.network.ModNetworking;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.ClientboundCustomPayloadPacket;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Mob;
import net.neoforged.neoforge.network.handling.IPayloadContext;

@SuppressWarnings("null")
public record RequestMonsterDataPacket(int entityId) implements CustomPacketPayload {

    public static final Type<RequestMonsterDataPacket> TYPE = new Type<>(ModNetworking.id("request_monster_data"));

    public static final StreamCodec<ByteBuf, RequestMonsterDataPacket> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.INT, RequestMonsterDataPacket::entityId,
            RequestMonsterDataPacket::new
    );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(RequestMonsterDataPacket packet, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (!(context.player() instanceof ServerPlayer player)) {
                return;
            }
            var level = player.level();
            var entity = level.getEntity(packet.entityId());
            if (!(entity instanceof Mob mob)) {
                return;
            }
            var monsterAPIOpt = RPGSystemAPI.getMonsterAPI();
            if (monsterAPIOpt.isEmpty()) {
                return;
            }
            var api = monsterAPIOpt.get();
            var tag = mob.getPersistentData();
            int tagLevel = tag.getIntOr("yichederrpg:level", 0);
            int tagRarity = tag.getIntOr("yichederrpg:rarity", -1);
            
            int lvl;
            Rarity rarity;
            
            if (tagLevel > 0) {
                lvl = tagLevel;
            } else if (api.isRPGMonster(mob)) {
                lvl = api.getMonsterLevel(mob);
            } else {
                lvl = 20;
            }
            
            if (tagRarity >= 0) {
                rarity = Rarity.fromIndex(tagRarity);
            } else if (api.isRPGMonster(mob)) {
                rarity = api.getRarity(mob);
            } else {
                rarity = Rarity.UNCOMMON;
            }
            player.connection.send(new ClientboundCustomPayloadPacket(
                    new SyncMonsterDataPacket(mob.getId(), rarity.ordinal(), lvl)
            ));
        });
    }
}




