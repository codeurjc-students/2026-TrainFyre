package es.codeurjc.students.trainfyre.statistics.infrastructure.adapter.out.persistance;

import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.util.concurrent.atomic.AtomicLong;

import static org.assertj.core.api.Assertions.assertThat;

class CachedCountTest {

    private final AtomicLong nanoTime = new AtomicLong();
    private final AtomicLong stored = new AtomicLong(5);
    private final AtomicLong counts = new AtomicLong();
    private final CachedCount count = new CachedCount(() -> {
        counts.incrementAndGet();
        return stored.get();
    }, nanoTime::get);

    @Test
    void shouldCountOnlyOnceWhileTheResultIsRecent() {
        assertThat(count.get()).isEqualTo(5);
        stored.set(9);
        nanoTime.addAndGet(CachedCount.MAX_AGE.minusNanos(1).toNanos());

        assertThat(count.get()).isEqualTo(5);
        assertThat(counts.get()).isEqualTo(1);
    }

    @Test
    void shouldCountAgainWhenTheResultIsOldBecauseRowsCanExpireByThemselves() {
        count.get();
        stored.set(9);
        nanoTime.addAndGet(CachedCount.MAX_AGE.toNanos());

        assertThat(count.get()).isEqualTo(9);
    }

    @Test
    void shouldCountAgainAfterAWrite() {
        count.get();
        stored.set(6);

        count.invalidate();

        assertThat(count.get()).isEqualTo(6);
    }

    @Test
    void shouldKeepTheResultForTenSeconds() {
        assertThat(CachedCount.MAX_AGE).isEqualTo(Duration.ofSeconds(10));
    }
}
