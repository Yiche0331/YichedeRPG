package com.yichede.yichederrpg.network.packet;

import com.yichede.yichederrpg.network.ModNetworking;
import io.netty.buffer.ByteBuf;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.world.phys.Vec3;

/** Cosmetic only. No entity references, targeting instructions, or client-to-server variant. */
public record CombatVisualBatchPacket(List<Visual> visuals) implements CustomPacketPayload {
    public static final int LIMIT = 64;
    public static final int TRAIL = 0, CRIT = 1, TURRET = 2;
    public static final Type<CombatVisualBatchPacket> TYPE = new Type<>(ModNetworking.id("combat_visual_batch"));

    public record Visual(int kind, Vec3 from, Vec3 to, double ringY) {
        public Visual {
            if (kind < TRAIL || kind > TURRET || !finite(from) || !finite(to) || !Double.isFinite(ringY))
                throw new IllegalArgumentException("Invalid combat visual");
        }
        private static boolean finite(Vec3 point) {
            return Double.isFinite(point.x) && Double.isFinite(point.y) && Double.isFinite(point.z);
        }
        public boolean visible(Vec3 eye) {
            if (kind == TRAIL) return eye.distanceToSqr(from) < 96 * 96;
            if (kind == CRIT) return eye.distanceToSqr(from) <= 34 * 34;
            // Include observers near the middle of the beam, not only its endpoints.
            Vec3 span = to.subtract(from);
            double len = span.lengthSqr();
            double t = len == 0 ? 0 : Math.clamp(eye.subtract(from).dot(span) / len, 0, 1);
            return eye.distanceToSqr(from.add(span.scale(t))) <= 34 * 34
                    || eye.distanceToSqr(to.x, ringY, to.z) <= 34 * 34;
        }
    }

    public CombatVisualBatchPacket {
        checkSize(visuals.size());
        visuals = List.copyOf(visuals);
    }
    private static void checkSize(int size) {
        if (size < 1 || size > LIMIT) throw new IllegalArgumentException("Combat visual count: " + size);
    }

    public static final StreamCodec<ByteBuf, CombatVisualBatchPacket> STREAM_CODEC = new StreamCodec<>() {
        @Override public CombatVisualBatchPacket decode(ByteBuf buf) {
            int count = buf.readUnsignedByte();
            checkSize(count);
            var effects = new ArrayList<Visual>(count);
            for (int i = 0; i < count; i++) {
                int kind = buf.readUnsignedByte();
                if (kind > TURRET) throw new IllegalArgumentException("Unknown combat visual");
                Vec3 start = read(buf);
                Vec3 end = kind == CRIT ? start : read(buf);
                effects.add(new Visual(kind, start, end, kind == TURRET ? buf.readDouble() : 0));
            }
            return new CombatVisualBatchPacket(effects);
        }
        @Override public void encode(ByteBuf buf, CombatVisualBatchPacket packet) {
            buf.writeByte(packet.visuals.size());
            for (Visual effect : packet.visuals) {
                buf.writeByte(effect.kind);
                write(buf, effect.from);
                if (effect.kind != CRIT) write(buf, effect.to);
                if (effect.kind == TURRET) buf.writeDouble(effect.ringY);
            }
        }
        private static void write(ByteBuf buf, Vec3 p) { buf.writeDouble(p.x).writeDouble(p.y).writeDouble(p.z); }
        private static Vec3 read(ByteBuf buf) { return new Vec3(buf.readDouble(), buf.readDouble(), buf.readDouble()); }
    };

    @Override public Type<CombatVisualBatchPacket> type() { return TYPE; }
}
