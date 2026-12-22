package es.codeurjc.students.trainfyre.statistics.infrastructure.adapter.out.persistance;

import java.time.Duration;
import java.util.function.LongSupplier;

/**
 * Remembers how many rows there are, because counting them reads the whole table and every page of a list shows the
 * total. Whoever writes must invalidate it. It also expires, for the rows that others delete or that expire.
 */
public final class CachedCount {

    static final Duration MAX_AGE = Duration.ofSeconds(10);

    public CachedCount(LongSupplier counter) {
        this(counter, System::nanoTime);
    }

    CachedCount(LongSupplier counter, LongSupplier nanoTime) {
        // Red phase: not implemented yet.
    }

    public synchronized long get() {
        throw new UnsupportedOperationException();
    }

    public synchronized void invalidate() {
        throw new UnsupportedOperationException();
    }
}
