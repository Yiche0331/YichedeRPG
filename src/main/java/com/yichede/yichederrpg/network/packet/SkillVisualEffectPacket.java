package com.yichede.yichederrpg.network.packet;

import com.yichede.yichederrpg.network.ModNetworking;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

public record SkillVisualEffectPacket(
        int effectType,
        double x,
        double y,
        double z,
        double targetX,
        double targetY,
        double targetZ,
        float radius,
        float scale,
        int durationTicks
) implements CustomPacketPayload {
    public static final Type<SkillVisualEffectPacket> TYPE = new Type<>(ModNetworking.id("skill_visual_effect"));

    public static final StreamCodec<ByteBuf, SkillVisualEffectPacket> STREAM_CODEC = new StreamCodec<>() {
        @Override
        public SkillVisualEffectPacket decode(ByteBuf buffer) {
            int effectType = ByteBufCodecs.VAR_INT.decode(buffer);
            double x = ByteBufCodecs.DOUBLE.decode(buffer);
            double y = ByteBufCodecs.DOUBLE.decode(buffer);
            double z = ByteBufCodecs.DOUBLE.decode(buffer);
            double targetX = ByteBufCodecs.DOUBLE.decode(buffer);
            double targetY = ByteBufCodecs.DOUBLE.decode(buffer);
            double targetZ = ByteBufCodecs.DOUBLE.decode(buffer);
            float radius = buffer.readFloat();
            float scale = buffer.readFloat();
            int durationTicks = ByteBufCodecs.VAR_INT.decode(buffer);
            return new SkillVisualEffectPacket(effectType, x, y, z, targetX, targetY, targetZ, radius, scale, durationTicks);
        }

        @Override
        public void encode(ByteBuf buffer, SkillVisualEffectPacket packet) {
            ByteBufCodecs.VAR_INT.encode(buffer, packet.effectType());
            ByteBufCodecs.DOUBLE.encode(buffer, packet.x());
            ByteBufCodecs.DOUBLE.encode(buffer, packet.y());
            ByteBufCodecs.DOUBLE.encode(buffer, packet.z());
            ByteBufCodecs.DOUBLE.encode(buffer, packet.targetX());
            ByteBufCodecs.DOUBLE.encode(buffer, packet.targetY());
            ByteBufCodecs.DOUBLE.encode(buffer, packet.targetZ());
            buffer.writeFloat(packet.radius());
            buffer.writeFloat(packet.scale());
            ByteBufCodecs.VAR_INT.encode(buffer, packet.durationTicks());
        }
    };

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
