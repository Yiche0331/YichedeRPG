package com.yichede.yichederrpg.compute;

import java.lang.foreign.*;
import java.lang.invoke.MethodHandle;
import java.nio.file.Path;

import static java.lang.foreign.ValueLayout.*;

/** Independent of Minecraft. Never pin a Java heap array for the duration of a flood fill. */
final class RustHullConnectivity implements HullConnectivity, AutoCloseable {
    private final Arena lifetime = Arena.ofShared();
    private final MethodHandle call;
    private static final ThreadLocal<MemorySegment> INPUT = ThreadLocal.withInitial(
            () -> Arena.ofAuto().allocate(JAVA_INT, 32_768 * 3));

    RustHullConnectivity(Path library) {
        try {
            var symbols = SymbolLookup.libraryLookup(library.toAbsolutePath(), lifetime);
            call = Linker.nativeLinker().downcallHandle(symbols.findOrThrow("yiche_hull_v1"),
                    FunctionDescriptor.of(JAVA_INT, ADDRESS, JAVA_INT, JAVA_INT));
        } catch (RuntimeException | Error failure) {
            lifetime.close();
            throw failure;
        }
    }

    @Override public void close() { lifetime.close(); }

    @Override
    public boolean allReachSeeds(int[] xyz, int seeds) {
        int count = xyz.length / 3;
        if (xyz.length % 3 != 0 || seeds < 0 || seeds > count)
            throw new IllegalArgumentException("Expected XYZ triples with a valid seed prefix");
        if (seeds == count) return true;
        if (seeds == 0) return false;
        if (count > 32_768) return JavaHullConnectivity.allReachSeeds(xyz, seeds);
        try {
            MemorySegment input = INPUT.get();
            MemorySegment.copy(xyz, 0, input, JAVA_INT, 0, xyz.length);
            int result = (int) call.invokeExact(input, count, seeds);
            return switch (result) {
                case 0 -> false;
                case 1 -> true;
                case -1 -> JavaHullConnectivity.allReachSeeds(xyz, seeds);
                default -> throw new IllegalStateException("Invalid native result: " + result);
            };
        } catch (Throwable failure) {
            if (failure instanceof Error error) throw error;
            throw new IllegalStateException("Hull native call failed", failure);
        }
    }
}
