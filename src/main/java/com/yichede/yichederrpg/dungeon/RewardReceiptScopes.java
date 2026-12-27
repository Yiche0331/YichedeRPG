package com.yichede.yichederrpg.dungeon;

import net.minecraft.nbt.CompoundTag;
import java.util.*;

/** Compact closed-scope tombstones. This journal is serialized in the SAME file as the loot.
 * Never forget a closed scope: an old session file can be replayed after a partial save. */
public final class RewardReceiptScopes {
    private long namespace = UUID.randomUUID().getMostSignificantBits();
    private long issued;
    private long closedThrough;
    private final NavigableMap<Long, Long> closedAhead = new TreeMap<>();
    private final Set<UUID> legacyClosed = new HashSet<>();

    public UUID allocate() {
        if (issued == Long.MAX_VALUE) throw new IllegalStateException("Reward scope exhausted");
        return new UUID(namespace, ++issued);
    }
    /** A session snapshot may have reached disk ahead of this file's allocator snapshot. */
    public void observe(UUID id) {
        if (id.getMostSignificantBits() == namespace && id.getLeastSignificantBits() > issued)
            issued = id.getLeastSignificantBits();
    }
    public boolean closed(UUID id) {
        if (id.getMostSignificantBits() != namespace) return legacyClosed.contains(id);
        long serial = id.getLeastSignificantBits();
        return serial <= 0 || serial > issued || serial <= closedThrough || inClosedRange(serial);
    }
    public boolean knownClosed(UUID id) {
        if (id.getMostSignificantBits() != namespace) return legacyClosed.contains(id);
        long serial = id.getLeastSignificantBits();
        return serial > 0 && serial <= issued && (serial <= closedThrough || inClosedRange(serial));
    }
    public void close(UUID id) {
        if (id.getMostSignificantBits() != namespace) { legacyClosed.add(id); return; }
        long serial = id.getLeastSignificantBits();
        if (serial <= 0 || serial > issued || serial <= closedThrough) return;
        closeRange(serial, serial);
    }
    private boolean inClosedRange(long serial) {
        var previous = closedAhead.floorEntry(serial);
        return previous != null && previous.getValue() >= serial;
    }
    private void closeRange(long start, long end) {
        if (start > end || end <= closedThrough) return;
        start = Math.max(start, closedThrough + 1);
        var previous = closedAhead.floorEntry(start);
        if (previous != null && previous.getValue() >= start - 1) {
            start = previous.getKey(); end = Math.max(end, previous.getValue()); closedAhead.remove(previous.getKey());
        }
        var next = closedAhead.ceilingEntry(start);
        while (next != null && next.getKey() - 1 <= end) {
            end = Math.max(end, next.getValue()); closedAhead.remove(next.getKey()); next = closedAhead.ceilingEntry(start);
        }
        if (start == closedThrough + 1) closedThrough = end;
        else closedAhead.put(start, end);
    }
    /** Called only after restart recovery has established the authoritative remaining activities. */
    public void closeAllExcept(Set<UUID> active) {
        var open = new TreeSet<Long>();
        for (UUID id : active) if (id.getMostSignificantBits() == namespace && !closed(id)) open.add(id.getLeastSignificantBits());
        long from = 1;
        for (long serial : open) { closeRange(from, serial - 1); from = serial + 1; }
        closeRange(from, issued);
    }
    public static UUID scope(String receipt) {
        int slash = receipt.indexOf('/');
        if (slash < 0) return null;
        try { return UUID.fromString(receipt.substring(0, slash)); }
        catch (IllegalArgumentException ignored) { return null; }
    }
    public CompoundTag save() {
        CompoundTag tag = new CompoundTag();
        tag.putLong("namespace", namespace); tag.putLong("issued", issued); tag.putLong("closedThrough", closedThrough);
        long[] ranges = new long[closedAhead.size() * 2]; int r = 0;
        for (var range : closedAhead.entrySet()) { ranges[r++] = range.getKey(); ranges[r++] = range.getValue(); }
        tag.putLongArray("closedRanges", ranges);
        long[] legacy = new long[legacyClosed.size() * 2]; int i = 0;
        for (UUID id : legacyClosed) { legacy[i++] = id.getMostSignificantBits(); legacy[i++] = id.getLeastSignificantBits(); }
        tag.putLongArray("legacyClosed", legacy);
        return tag;
    }
    public static RewardReceiptScopes load(CompoundTag tag) {
        RewardReceiptScopes result = new RewardReceiptScopes();
        result.namespace = tag.getLongOr("namespace", result.namespace);
        result.issued = Math.max(0, tag.getLongOr("issued", 0));
        result.closedThrough = Math.clamp(tag.getLongOr("closedThrough", 0), 0, result.issued);
        long[] ranges = tag.getLongArray("closedRanges").orElse(new long[0]);
        for (int i = 0; i + 1 < ranges.length; i += 2)
            result.closeRange(Math.max(1, ranges[i]), Math.min(result.issued, ranges[i + 1]));
        long[] legacy = tag.getLongArray("legacyClosed").orElse(new long[0]);
        for (int i = 0; i + 1 < legacy.length; i += 2) result.legacyClosed.add(new UUID(legacy[i], legacy[i + 1]));
        return result;
    }
    public int tombstoneCount() { return closedAhead.size() + legacyClosed.size(); }
}
