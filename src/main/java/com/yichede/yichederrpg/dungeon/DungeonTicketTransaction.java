package com.yichede.yichederrpg.dungeon;

import java.util.*;
import java.util.function.*;

/** Validate everybody before the first debit. Caller must execute on a single server tick. */
public final class DungeonTicketTransaction {
    private DungeonTicketTransaction() {}
    public static <T> boolean charge(Collection<T> members, Predicate<T> holdsTicket, Consumer<T> debit, Consumer<T> rollback) {
        List<T> frozen = List.copyOf(new LinkedHashSet<>(members));
        if (frozen.isEmpty() || frozen.stream().anyMatch(holdsTicket.negate())) return false;
        List<T> charged = new ArrayList<>();
        try {
            for (T member : frozen) { debit.accept(member); charged.add(member); }
            return true;
        } catch (RuntimeException failure) {
            for (T member : charged) rollback.accept(member);
            throw failure;
        }
    }
}
