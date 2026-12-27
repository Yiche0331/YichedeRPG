package com.yichede.yichederrpg.firearm;

import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.lang.foreign.Arena;
import java.lang.foreign.FunctionDescriptor;
import java.lang.foreign.Linker;
import java.lang.foreign.MemorySegment;
import java.lang.foreign.SymbolLookup;
import java.lang.invoke.MethodHandle;
import java.util.List;

import static java.lang.foreign.ValueLayout.*;

/** Trial-only FFM adapter. Reuse native scratch, never candidate lists or game objects. */
final class RustFirearmMath {
    static final int MAX_BOXES = 1024;
    record Hit(int index, Vec3 point) {}
    private record Buffer(MemorySegment boxes, MemorySegment point) {}
    private static final ThreadLocal<Buffer> BUFFERS = ThreadLocal.withInitial(() -> {
        var arena = Arena.ofAuto();
        return new Buffer(arena.allocate(JAVA_DOUBLE, MAX_BOXES * 6), arena.allocate(JAVA_DOUBLE, 3));
    });
    private final MethodHandle flight;
    private final MethodHandle sweep;

    RustFirearmMath(SymbolLookup symbols) {
        var linker = Linker.nativeLinker();
        flight = linker.downcallHandle(symbols.findOrThrow("yiche_trial_flight_v1"),
                FunctionDescriptor.of(JAVA_DOUBLE, JAVA_DOUBLE, JAVA_DOUBLE, JAVA_DOUBLE, JAVA_DOUBLE, JAVA_INT));
        sweep = linker.downcallHandle(symbols.findOrThrow("yiche_trial_sweep_v1"),
                FunctionDescriptor.of(JAVA_INT, ADDRESS, JAVA_INT, JAVA_DOUBLE, JAVA_DOUBLE, JAVA_DOUBLE,
                        JAVA_DOUBLE, JAVA_DOUBLE, JAVA_DOUBLE, JAVA_DOUBLE, ADDRESS));
    }

    double flightTime(double horizontalSq, double vertical, double speed, double gravity, int life) {
        if (life > 1024) throw new IllegalArgumentException("outside trial profile");
        try {
            return (double) flight.invokeExact(horizontalSq, vertical, speed, gravity, life);
        } catch (Throwable failure) {
            throw failed(failure);
        }
    }

    Hit closest(List<AABB> boxes, Vec3 start, Vec3 end, double limit) {
        int count = boxes.size();
        if (count == 0) return null;
        if (count > MAX_BOXES) throw new IllegalArgumentException("too many candidates");
        var work = BUFFERS.get();
        var input = work.boxes;
        var output = work.point;
        for (int i = 0; i < count; i++) {
            AABB box = boxes.get(i);
            long offset = i * 6L;
            input.setAtIndex(JAVA_DOUBLE, offset, box.minX);
            input.setAtIndex(JAVA_DOUBLE, offset + 1, box.minY);
            input.setAtIndex(JAVA_DOUBLE, offset + 2, box.minZ);
            input.setAtIndex(JAVA_DOUBLE, offset + 3, box.maxX);
            input.setAtIndex(JAVA_DOUBLE, offset + 4, box.maxY);
            input.setAtIndex(JAVA_DOUBLE, offset + 5, box.maxZ);
        }
        int index;
        try {
            index = (int) sweep.invokeExact(input, count, start.x, start.y, start.z, end.x, end.y, end.z, limit, output);
        } catch (Throwable failure) {
            throw failed(failure);
        }
        if (index == -1) return null;
        if (index < 0 || index >= count) throw new IllegalStateException("invalid native index " + index);
        return new Hit(index, new Vec3(output.getAtIndex(JAVA_DOUBLE, 0), output.getAtIndex(JAVA_DOUBLE, 1),
                output.getAtIndex(JAVA_DOUBLE, 2)));
    }

    private static IllegalStateException failed(Throwable cause) {
        if (cause instanceof Error error) throw error;
        return new IllegalStateException("Firearm trial invocation failed", cause);
    }
}
