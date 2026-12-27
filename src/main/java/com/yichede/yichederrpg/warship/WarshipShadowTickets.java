package com.yichede.yichederrpg.warship;

import com.yichede.yichederrpg.platform.RpgSavedDataBridge;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;
import java.util.*;

/** Persistent ownership ledger. Releasing a lease never deletes ship blocks or touches unowned tickets. */
public final class WarshipShadowTickets extends SavedData {
    public static final SavedDataType<WarshipShadowTickets> TYPE = RpgSavedDataBridge.type(
            "yichederrpg_warship_shadow_leases", WarshipShadowTickets::new, WarshipShadowTickets::load, WarshipShadowTickets::save);
    private record Lease(BlockPos anchor, Set<Long> owned) {}
    private final Map<UUID, Lease> leases = new HashMap<>();
    private final Map<Long, UUID> owners = new HashMap<>();
    private boolean ownersDirty = true;
    private final Map<UUID, PrunePass> prunePasses = new HashMap<>();
    private record PrunePass(int revision, ArrayDeque<Long> candidates) {}
    public static WarshipShadowTickets get(MinecraftServer server) { return RpgSavedDataBridge.overworld(server, TYPE); }
    public boolean occupied(BlockPos anchor) { return leases.values().stream().anyMatch(l -> l.anchor.equals(anchor)); }
    public UUID ownerAt(BlockPos position) {
        long chunk = ChunkPos.pack(position.getX() >> 4, position.getZ() >> 4);
        if (ownersDirty) {
            owners.clear();
            leases.forEach((id,lease) -> lease.owned.forEach(value -> owners.putIfAbsent(value,id)));
            ownersDirty = false;
        }
        return owners.get(chunk);
    }

    /** Preflight the whole addition before acquiring any tickets. Never share another ship's chunks. */
    public static boolean extend(SpiritWarshipEntity ship, Collection<BlockPos> localPositions) {
        if (!(ship.level() instanceof ServerLevel source)) return false;
        ServerLevel shadow = source.getServer().getLevel(WarshipDimensions.MACHINE_SPACE);
        WarshipShadowTickets ledger = get(source.getServer());
        Lease lease = ledger.leases.get(ship.getUUID());
        if (shadow == null || lease == null || !lease.anchor.equals(ship.shadowAnchor())) return false;
        Set<Long> added = new HashSet<>();
        for (BlockPos local : localPositions) {
            BlockPos pos = lease.anchor.offset(local);
            if (shadow.isOutsideBuildHeight(pos)) return false;
            UUID owner = ledger.ownerAt(pos);
            long chunk = ChunkPos.pack(pos.getX() >> 4, pos.getZ() >> 4);
            if (owner != null && !owner.equals(ship.getUUID())) return false;
            if (!lease.owned.contains(chunk)) {
                if (shadow.getForceLoadedChunks().contains(chunk)) return false;
                added.add(chunk);
            }
        }
        if (added.isEmpty()) return true;
        MutationJournal<Long> staged = new MutationJournal<>();
        try {
            for (long value : added) staged.mutate(value, packed -> {
                ChunkPos chunk = ChunkPos.unpack(packed);
                if (!shadow.setChunkForced(chunk.x(), chunk.z(), true)) throw new IllegalStateException("Shadow ticket rejected");
                shadow.getChunk(chunk.x(), chunk.z());
            });
            Set<Long> all = new HashSet<>(lease.owned); all.addAll(added);
            ledger.claim(ship.getUUID(), lease.anchor, all);
            staged.commit();
            return true;
        } catch (RuntimeException failure) {
            staged.rollback(packed -> { ChunkPos chunk = ChunkPos.unpack(packed); shadow.setChunkForced(chunk.x(), chunk.z(), false); });
            return false;
        }
    }
    public void claim(UUID ship, BlockPos anchor, Set<Long> owned) {
        Lease existing = leases.get(ship);
        if (existing != null && !existing.anchor.equals(anchor)) throw new IllegalStateException("Ship shadow lease changed");
        for (var entry : leases.entrySet()) if (!entry.getKey().equals(ship)
                && !Collections.disjoint(entry.getValue().owned, owned))
            throw new IllegalStateException("Ship shadow chunks already owned");
        leases.put(ship, new Lease(anchor.immutable(), Set.copyOf(owned)));
        ownersDirty = true;
        prunePasses.remove(ship);
        setDirty();
    }
    /** At most two loaded empty chunks per pass. Never loads chunks to inspect or edits world contents. */
    public static void pruneUnused(SpiritWarshipEntity ship) {
        if (!(ship.level() instanceof ServerLevel source)) return;
        ServerLevel shadow = source.getServer().getLevel(WarshipDimensions.MACHINE_SPACE);
        WarshipShadowTickets ledger = get(source.getServer());
        Lease lease = ledger.leases.get(ship.getUUID());
        if (shadow == null || lease == null) return;
        PrunePass pass = ledger.prunePasses.get(ship.getUUID());
        if (pass == null || pass.revision != ship.structureRevision()) {
            Set<Long> required = new HashSet<>();
            for (ShipBlockData block : ship.blocks()) {
                // Unknown machines can operate remotely. No safe bound for their dependencies: retain all tickets.
                String namespace = com.yichede.yichederrpg.platform.RpgRegistryBridge.blockId(block.state().getBlock()).getNamespace();
                if (block.state().hasBlockEntity() && !namespace.equals("minecraft")
                        && !namespace.equals("yichederrpg") && !namespace.equals("yichederrpg_warship")) {
                    ledger.prunePasses.put(ship.getUUID(), new PrunePass(ship.structureRevision(), new ArrayDeque<>()));
                    return;
                }
                BlockPos pos = lease.anchor.offset(block.localPos());
                addRequiredHalo(required, pos.getX() >> 4, pos.getZ() >> 4);
            }
            Set<Long> candidates = new HashSet<>(lease.owned); candidates.removeAll(required);
            pass = new PrunePass(ship.structureRevision(), new ArrayDeque<>(candidates));
            ledger.prunePasses.put(ship.getUUID(), pass);
        }
        Set<Long> keep = null;
        for (int budget = 0; budget < 2 && !pass.candidates.isEmpty(); budget++) {
            long packed = pass.candidates.remove(); ChunkPos pos = ChunkPos.unpack(packed);
            var chunk = shadow.getChunkSource().getChunkNow(pos.x(), pos.z());
            if (chunk == null || !chunk.getBlockEntities().isEmpty() || chunk.getBlockTicks().count() != 0
                    || chunk.getFluidTicks().count() != 0) continue;
            boolean empty = true;
            for (var section : chunk.getSections()) if (!section.hasOnlyAir()
                    || section.getStates().maybeHas(state -> !state.is(net.minecraft.world.level.block.Blocks.AIR)
                    && !state.is(net.minecraft.world.level.block.Blocks.CAVE_AIR)
                    && !state.is(net.minecraft.world.level.block.Blocks.VOID_AIR))) { empty = false; break; }
            if (!empty || !shadow.getEntities((net.minecraft.world.entity.Entity)null,
                    new net.minecraft.world.phys.AABB(pos.x()*16,shadow.getMinY(),pos.z()*16,
                            pos.x()*16+16,shadow.getMaxY()+1,pos.z()*16+16)).isEmpty()) continue;
            if (keep == null) keep = new HashSet<>(lease.owned);
            shadow.setChunkForced(pos.x(), pos.z(), false);
            keep.remove(packed);
        }
        if (keep != null) {
            ledger.leases.put(ship.getUUID(), new Lease(lease.anchor, Set.copyOf(keep)));
            ledger.ownersDirty = true; ledger.setDirty();
        }
    }
    public static void addRequiredHalo(Set<Long> chunks, int x, int z) {
        for (int dx=-1;dx<=1;dx++) for (int dz=-1;dz<=1;dz++) chunks.add(ChunkPos.pack(x+dx,z+dz));
    }
    public static boolean wake(SpiritWarshipEntity ship) {
        if (!(ship.level() instanceof ServerLevel source)) return false;
        ServerLevel shadow = source.getServer().getLevel(WarshipDimensions.MACHINE_SPACE);
        if (shadow == null) return false;
        Lease lease = get(source.getServer()).leases.get(ship.getUUID());
        List<ShipBlockData> structure = ship.blocks();
        if (structure.isEmpty() || structure.size() > WarshipConstants.MAX_BLOCKS || !ship.hullBounds().fits()) return false;
        // Legacy allocations may be adopted only after checking the actual core's ship UUID.
        // Never restore an older entity snapshot over the authoritative machine-space blocks.
        if (lease == null) {
            BlockPos anchor = ship.shadowAnchor();
            if (get(source.getServer()).occupied(anchor)) return false;
            boolean verified = structure.stream().filter(b -> ship.needsStateRecovery() || b.state().is(WarshipContent.CORE.get()))
                    .anyMatch(b -> shadow.getBlockEntity(anchor.offset(b.localPos())) instanceof WarshipCoreBlockEntity core
                            && ship.getUUID().equals(core.attachedShipId()));
            if (!verified) return false;
            Set<Long> chunks = new HashSet<>();
            for (ShipBlockData block : structure) {
                BlockPos pos = anchor.offset(block.localPos());
                UUID owner = get(source.getServer()).ownerAt(pos);
                if (owner != null && !owner.equals(ship.getUUID())) return false;
                chunks.add(ChunkPos.pack(pos.getX() >> 4, pos.getZ() >> 4));
            }
            get(source.getServer()).claim(ship.getUUID(), anchor, chunks);
            lease = get(source.getServer()).leases.get(ship.getUUID());
        }
        if (!lease.anchor.equals(ship.shadowAnchor())) return false;
        for (long value : lease.owned) {
            ChunkPos chunk = ChunkPos.unpack(value);
            shadow.setChunkForced(chunk.x(), chunk.z(), true);
            shadow.getChunk(chunk.x(), chunk.z());
        }
        for (ShipBlockData block : structure) {
            // Recovery may not know which old numeric ID used to be the core; verify actual block entities.
            if (!ship.needsStateRecovery() && !block.state().is(WarshipContent.CORE.get())) continue;
            if (!lease.owned.contains(ChunkPos.pack((lease.anchor.getX() + block.localPos().getX()) >> 4,
                    (lease.anchor.getZ() + block.localPos().getZ()) >> 4))) continue;
            if (shadow.getBlockEntity(lease.anchor.offset(block.localPos())) instanceof WarshipCoreBlockEntity core
                    && ship.getUUID().equals(core.attachedShipId())) {
                // Every source position must belong to this lease before reading a recovered structure.
                boolean owned = structure.stream().allMatch(b -> leaseOwns(get(source.getServer()), ship, b.localPos()));
                if (owned && ship.recoverStateFromShadow(shadow)) return true;
                break;
            }
        }
        release(shadow, lease);
        return false;
    }
    private static boolean leaseOwns(WarshipShadowTickets ledger, SpiritWarshipEntity ship, BlockPos local) {
        return ship.getUUID().equals(ledger.ownerAt(ship.shadowAnchor().offset(local)));
    }
    public static void sleep(SpiritWarshipEntity ship) {
        if (!(ship.level() instanceof ServerLevel source)) return;
        ServerLevel shadow = source.getServer().getLevel(WarshipDimensions.MACHINE_SPACE);
        Lease lease = get(source.getServer()).leases.get(ship.getUUID());
        if (shadow != null && lease != null) release(shadow, lease);
    }
    private static void release(ServerLevel shadow, Lease lease) {
        for (long value : lease.owned) {
            ChunkPos chunk = ChunkPos.unpack(value);
            shadow.setChunkForced(chunk.x(), chunk.z(), false);
        }
    }
    public static void releaseSession(MinecraftServer server) {
        ServerLevel shadow = server.getLevel(WarshipDimensions.MACHINE_SPACE);
        if (shadow != null) for (Lease lease : get(server).leases.values()) release(shadow, lease);
    }
    public static WarshipShadowTickets load(CompoundTag tag, HolderLookup.Provider provider) {
        WarshipShadowTickets data = new WarshipShadowTickets();
        ListTag values = tag.getListOrEmpty("Leases");
        for (int i = 0; i < values.size(); i++) {
            CompoundTag value = values.getCompoundOrEmpty(i);
            try {
                UUID id = UUID.fromString(value.getStringOr("Ship", ""));
                Set<Long> chunks = new HashSet<>();
                for (long chunk : value.getLongArray("Chunks").orElse(new long[0])) chunks.add(chunk);
                data.leases.put(id, new Lease(BlockPos.of(value.getLongOr("Anchor", 0)), Set.copyOf(chunks)));
            } catch (IllegalArgumentException ignored) { /* Preserve world load for malformed unrelated entries. */ }
        }
        return data;
    }
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider provider) {
        ListTag values = new ListTag();
        leases.forEach((id, lease) -> {
            CompoundTag value = new CompoundTag();
            value.putString("Ship", id.toString());
            value.putLong("Anchor", lease.anchor.asLong());
            value.putLongArray("Chunks", lease.owned.stream().mapToLong(Long::longValue).sorted().toArray());
            values.add(value);
        });
        tag.put("Leases", values);
        return tag;
    }
}
