package com.yichede.yichederrpg.machine;

import java.util.ArrayDeque;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** A face is described from its owning pipe: INPUT receives, OUTPUT sends. */
public final class FluidPipeRouting {
    private FluidPipeRouting() {}
    public static boolean canFlow(FluidSideMode from, FluidSideMode to) {
        return from.allowsExtract() && to.allowsInsert();
    }
    public static <T> Set<T> reachable(Map<T, List<T>> edges, T start) {
        Set<T> visited = new HashSet<>();
        ArrayDeque<T> queue = new ArrayDeque<>();
        visited.add(start);
        queue.add(start);
        while (!queue.isEmpty()) {
            for (T next : edges.getOrDefault(queue.removeFirst(), List.of())) {
                if (visited.add(next)) queue.addLast(next);
            }
        }
        return visited;
    }
}
