package com.yichede.yichederrpg.network;

import com.yichede.yichederrpg.effect.CombatVisuals;
import com.yichede.yichederrpg.network.packet.CombatVisualBatchPacket;
import io.netty.buffer.Unpooled;
import java.util.*;
import net.minecraft.world.phys.Vec3;
import static com.yichede.yichederrpg.network.packet.CombatVisualBatchPacket.*;

final class CombatBatchTest {
    static void run() {
        var buffer = Unpooled.buffer();
        try {
            var trail = new Visual(TRAIL, new Vec3(29_999_000.13, -34.1, -135.4), new Vec3(29_999_002.1, -34.15, -135.9), 0);
            var crit = new Visual(CRIT, Vec3.ZERO, Vec3.ZERO, 0);
            var beam = new Visual(TURRET, new Vec3(-18, 0, 0), new Vec3(18, 0, 0), -1.5);
            if (!beam.visible(new Vec3(0, 0, 31))) throw new AssertionError("beam midpoint");
            var shots = new ArrayList<Visual>();
            for (int n = 1; n <= LIMIT; n++) {
                shots.add(n % 3 == 0 ? beam : n % 3 == 1 ? trail : crit);
                var packet = new CombatVisualBatchPacket(shots);
                STREAM_CODEC.encode(buffer.clear(), packet);
                if (!STREAM_CODEC.decode(buffer).equals(packet) || buffer.isReadable()) throw new AssertionError("batch roundtrip");
                for (var observer : List.of(Vec3.ZERO, trail.from(), new Vec3(36, 0, 0), new Vec3(999, 0, 0))) {
                    if (!CombatVisuals.select(shots, observer).equals(shots.stream().filter(s -> s.visible(observer)).toList()))
                        throw new AssertionError("observer filtering");
                }
            }
            for (int invalid : new int[]{0, LIMIT + 1, 255}) {
                try {
                    STREAM_CODEC.decode(buffer.clear().writeByte(invalid));
                    throw new AssertionError("bad visual count");
                } catch (IllegalArgumentException expected) { }
            }
            try {
                STREAM_CODEC.decode(buffer.clear().writeByte(1).writeByte(255));
                throw new AssertionError("unrecognized visual kind");
            } catch (IllegalArgumentException expected) { }
            try {
                STREAM_CODEC.decode(buffer.clear().writeByte(1).writeByte(CRIT)
                        .writeDouble(Double.NaN).writeDouble(0).writeDouble(0));
                throw new AssertionError("nonfinite position");
            } catch (IllegalArgumentException expected) { }
            try {
                STREAM_CODEC.decode(buffer.clear().writeByte(1).writeByte(TURRET).writeZero(48));
                throw new AssertionError("missing ring height");
            } catch (IndexOutOfBoundsException expected) { }
            STREAM_CODEC.encode(buffer.clear(), new CombatVisualBatchPacket(Collections.nCopies(7, trail)));
            if (buffer.readableBytes() != 344) throw new AssertionError("shotgun payload size");
            System.out.println("PASS: combat visual batches 1..64, recipient filtering, exact coordinates and limits.");
        } finally {
            buffer.release();
        }
    }
}
