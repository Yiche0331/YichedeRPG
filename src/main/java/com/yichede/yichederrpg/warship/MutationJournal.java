package com.yichede.yichederrpg.warship;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/** Records BEFORE invoking code that may partially mutate and then throw. Server-thread confined. */
public final class MutationJournal<T> {
    private final List<T> touched = new ArrayList<>();

    public void mutate(T before, Consumer<T> mutation) {
        touched.add(before);
        mutation.accept(before);
    }

    /** Attempt every undo even if one adapter fails; never silently declare a partial rollback successful. */
    public void rollback(Consumer<T> restore) {
        RuntimeException failure = null;
        for (int i = touched.size() - 1; i >= 0; i--) {
            try {
                restore.accept(touched.get(i));
            } catch (RuntimeException e) {
                if (failure == null) failure = new IllegalStateException("Incomplete warship rollback");
                failure.addSuppressed(e);
            }
        }
        if (failure != null) throw failure;
        touched.clear();
    }

    public void commit() { touched.clear(); }
    public int size() { return touched.size(); }
}
