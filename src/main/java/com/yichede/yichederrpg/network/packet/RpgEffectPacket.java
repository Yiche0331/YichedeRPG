package com.yichede.yichederrpg.network.packet;

import com.yichede.yichederrpg.network.ModNetworking;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

public record RpgEffectPacket(
        String effectId,
        double x,
        double y,
        double z,
        double targetX,
        double targetY,
        double targetZ,
        float radius,
        float scale,
        int durationTicks,
        long seed,
        String instanceKey,
        String dimension,
        long endsAt,
        int ownerId
) implements CustomPacketPayload {
    public RpgEffectPacket(String id, double x, double y, double z, double tx, double ty, double tz,
                           float radius, float scale, int duration, long seed) {
        this(id, x, y, z, tx, ty, tz, radius, scale, duration, seed, "", "", 0, -1);
    }
    public static final Type<RpgEffectPacket> TYPE = new Type<>(ModNetworking.id("rpg_effect"));

    public static final StreamCodec<ByteBuf, RpgEffectPacket> STREAM_CODEC = new StreamCodec<>() {
        @Override
        public RpgEffectPacket decode(ByteBuf buffer) {
            String effectId = ByteBufCodecs.STRING_UTF8.decode(buffer);
            double x = ByteBufCodecs.DOUBLE.decode(buffer);
            double y = ByteBufCodecs.DOUBLE.decode(buffer);
            double z = ByteBufCodecs.DOUBLE.decode(buffer);
            double targetX = ByteBufCodecs.DOUBLE.decode(buffer);
            double targetY = ByteBufCodecs.DOUBLE.decode(buffer);
            double targetZ = ByteBufCodecs.DOUBLE.decode(buffer);
            float radius = buffer.readFloat();
            float scale = buffer.readFloat();
            int durationTicks = ByteBufCodecs.VAR_INT.decode(buffer);
            long seed = buffer.readLong();
            return new RpgEffectPacket(effectId, x, y, z, targetX, targetY, targetZ, radius, scale, durationTicks, seed,
                    ByteBufCodecs.STRING_UTF8.decode(buffer), ByteBufCodecs.STRING_UTF8.decode(buffer), buffer.readLong(), buffer.readInt());
        }

        @Override
        public void encode(ByteBuf buffer, RpgEffectPacket packet) {
            ByteBufCodecs.STRING_UTF8.encode(buffer, packet.effectId());
            ByteBufCodecs.DOUBLE.encode(buffer, packet.x());
            ByteBufCodecs.DOUBLE.encode(buffer, packet.y());
            ByteBufCodecs.DOUBLE.encode(buffer, packet.z());
            ByteBufCodecs.DOUBLE.encode(buffer, packet.targetX());
            ByteBufCodecs.DOUBLE.encode(buffer, packet.targetY());
            ByteBufCodecs.DOUBLE.encode(buffer, packet.targetZ());
            buffer.writeFloat(packet.radius());
            buffer.writeFloat(packet.scale());
            ByteBufCodecs.VAR_INT.encode(buffer, packet.durationTicks());
            buffer.writeLong(packet.seed());
            ByteBufCodecs.STRING_UTF8.encode(buffer, packet.instanceKey());
            ByteBufCodecs.STRING_UTF8.encode(buffer, packet.dimension());
            buffer.writeLong(packet.endsAt());
            buffer.writeInt(packet.ownerId());
        }
    };

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
