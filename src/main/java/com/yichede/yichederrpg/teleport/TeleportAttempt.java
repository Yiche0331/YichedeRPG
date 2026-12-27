package com.yichede.yichederrpg.teleport;

import java.util.ArrayList;
import java.util.List;
import java.util.function.BooleanSupplier;

/** Compensation coordinator, not a claim of atomicity across third-party teleport callbacks. */
public final class TeleportAttempt {
    private TeleportAttempt() {}
    public record Result(boolean success, boolean recovered, boolean refunded, List<RuntimeException> failures) {
        public Result { failures = List.copyOf(failures); }
    }
    public static Result execute(BooleanSupplier transfer, BooleanSupplier restore, Runnable refund) {
        List<RuntimeException> failures = new ArrayList<>();
        try {
            if (transfer.getAsBoolean()) return new Result(true, true, false, failures);
        } catch (RuntimeException failure) { failures.add(failure); }
        boolean recovered = false;
        boolean refunded = false;
        try { recovered = restore.getAsBoolean(); }
        catch (RuntimeException failure) { failures.add(failure); }
        // Even a rejected or throwing rollback must not skip the energy compensation.
        try { refund.run(); refunded = true; }
        catch (RuntimeException failure) { failures.add(failure); }
        return new Result(false, recovered, refunded, failures);
    }
}
