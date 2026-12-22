package es.codeurjc.students.trainfyre.statistics.infrastructure.adapter.out.persistance;

import java.time.Duration;
import java.util.function.LongSupplier;

/**
 * Remembers how many rows there are, because counting them reads the whole table and every page of a list shows the
 * total. Whoever writes must invalidate it. It also expires, for the rows that others delete or that expire.
 */
public final class CachedCount {

    static final Duration MAX_AGE = Duration.ofSeconds(10);

    private final LongSupplier counter;
    private final LongSupplier nanoTime;
    private boolean known;
    private long count;
    private long countedAt;

    public CachedCount(LongSupplier counter) {
        this(counter, System::nanoTime);
    }

    CachedCount(LongSupplier counter, LongSupplier nanoTime) {
        this.counter = counter;
        this.nanoTime = nanoTime;
    }

    public synchronized long get() {
        long now = nanoTime.getAsLong();
        if (!known || now - countedAt >= MAX_AGE.toNanos()) {
            count = counter.getAsLong();
            countedAt = now;
            known = true;
        }

        return count;
    }

    public synchronized void invalidate() {
        known = false;
    }
}
