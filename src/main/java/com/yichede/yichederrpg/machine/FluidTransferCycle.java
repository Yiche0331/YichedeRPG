package com.yichede.yichederrpg.machine;

import net.neoforged.neoforge.transfer.ResourceHandler;
import net.neoforged.neoforge.transfer.ResourceHandlerUtil;
import net.neoforged.neoforge.transfer.fluid.FluidResource;
import net.neoforged.neoforge.transfer.transaction.Transaction;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Set;
import java.util.function.BiPredicate;

/** One cycle: no world lookups, no failed-attempt throttle that reduces normal throughput. */
public final class FluidTransferCycle {
    public record Port(Object storage, Object route, ResourceHandler<FluidResource> handler,
                       boolean source, boolean target) {}
    public record Result(int moved, FluidResource fluid) {}
    private FluidTransferCycle() {}
    public static Result transfer(List<Port> ports, int budget, int sourceOffset, int targetOffset,
                                  BiPredicate<Object, Object> reachable) {
        List<Port> sources = new ArrayList<>(), targets = new ArrayList<>();
        var resources = new IdentityHashMap<ResourceHandler<FluidResource>, List<FluidResource>>();
        for (Port port : ports) {
            if (port.source()) {
                var available = resources.computeIfAbsent(port.handler(), FluidTransferCycle::available);
                if (!available.isEmpty()) sources.add(port);
            }
            if (port.target()) targets.add(port);
        }
        if (sources.isEmpty() || targets.isEmpty() || budget <= 0) return new Result(0, FluidResource.EMPTY);
        // AUTO loops must not receive and re-export the same fluid during a single cycle.
        Set<Object> received = new HashSet<>(), donated = new HashSet<>();
        Set<ResourceHandler<FluidResource>> receivedHandlers = java.util.Collections.newSetFromMap(new IdentityHashMap<>());
        Set<ResourceHandler<FluidResource>> donatedHandlers = java.util.Collections.newSetFromMap(new IdentityHashMap<>());
        int remaining = budget;
        FluidResource visible = FluidResource.EMPTY;
        // Empty/full/incompatible ports are classified once per fluid, not once for every source pair.
        var candidates = new java.util.HashMap<FluidResource, List<Port>>();
        for (int s = 0; s < sources.size() && remaining > 0; s++) {
            Port source = sources.get(Math.floorMod(sourceOffset + s, sources.size()));
            if (received.contains(source.storage()) || receivedHandlers.contains(source.handler())) continue;
            for (FluidResource resource : resources.get(source.handler())) {
                if (!contains(source.handler(), resource)) continue;
                List<Port> accepting = candidates.computeIfAbsent(resource,
                        fluid -> targets.stream().filter(port -> hasRoom(port.handler(), fluid)).toList());
                for (int t = 0; t < accepting.size() && remaining > 0; t++) {
                    Port target = accepting.get(Math.floorMod(targetOffset + t, accepting.size()));
                    if (source.storage().equals(target.storage()) || source.handler() == target.handler()
                            || donated.contains(target.storage()) || donatedHandlers.contains(target.handler())
                            || !hasRoom(target.handler(), resource) || !reachable.test(source.route(), target.route())) continue;
                    try (Transaction transaction = Transaction.openRoot()) {
                        int moved = ResourceHandlerUtil.move(source.handler(), target.handler(), resource::equals, remaining, transaction);
                        if (moved <= 0) continue;
                        transaction.commit();
                        remaining -= moved;
                        received.add(target.storage()); receivedHandlers.add(target.handler());
                        donated.add(source.storage()); donatedHandlers.add(source.handler());
                        if (visible.isEmpty()) visible = resource;
                    }
                    if (!contains(source.handler(), resource)) break;
                }
            }
        }
        return new Result(budget - remaining, visible);
    }
    private static List<FluidResource> available(ResourceHandler<FluidResource> handler) {
        List<FluidResource> result = new ArrayList<>();
        for (int slot = 0; slot < handler.size(); slot++) {
            FluidResource resource = handler.getResource(slot);
            if (!resource.isEmpty() && handler.getAmountAsLong(slot) > 0 && !result.contains(resource)) result.add(resource);
        }
        return result;
    }
    private static boolean contains(ResourceHandler<FluidResource> handler, FluidResource resource) {
        for (int slot = 0; slot < handler.size(); slot++)
            if (resource.equals(handler.getResource(slot)) && handler.getAmountAsLong(slot) > 0) return true;
        return false;
    }
    private static boolean hasRoom(ResourceHandler<FluidResource> handler, FluidResource resource) {
        for (int slot = 0; slot < handler.size(); slot++) {
            FluidResource current = handler.getResource(slot);
            if ((current.isEmpty() || current.equals(resource)) && handler.isValid(slot, resource)
                    && handler.getAmountAsLong(slot) < handler.getCapacityAsLong(slot, resource)) return true;
        }
        return false;
    }
}
