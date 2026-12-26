package es.codeurjc.students.trainfyre.security.infrastructure.adapter.out.memory;

import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;
import com.github.benmanes.caffeine.cache.Expiry;
import es.codeurjc.students.trainfyre.security.domain.AttemptLimit;
import es.codeurjc.students.trainfyre.security.domain.AttemptLimiter;
import es.codeurjc.students.trainfyre.security.domain.TooManyAttemptsException;
import lombok.RequiredArgsConstructor;
import org.jmolecules.architecture.hexagonal.SecondaryAdapter;
import org.springframework.stereotype.Component;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;

/**
 * Keeps the counters in the memory of the application, which is a single instance: they begin again when it restarts.
 * There is a maximum of them, so that trying from many places does not fill the memory.
 */
@SecondaryAdapter
@Component
@RequiredArgsConstructor
public class CaffeineAttemptLimiter implements AttemptLimiter {

    private static final int MAX_COUNTERS = 50_000;

    private final Clock clock;

    private final Cache<Counter, Attempts> attempts = Caffeine.newBuilder()
            .maximumSize(MAX_COUNTERS)
            .expireAfter(Expiry.<Counter, Attempts>writing((counter, made) -> counter.limit().period()))
            .build();

    @Override
    public void assertAllowed(AttemptLimit limit, String subject) {
        Attempts made = attempts.getIfPresent(new Counter(limit, subject));

        if (made != null) assertBelow(limit.maxAttempts(), made, clock.instant());
    }

    @Override
    public void count(AttemptLimit limit, String subject) {
        Instant now = clock.instant();

        Attempts made = attempts.asMap().compute(new Counter(limit, subject), (counter, before) ->
                before == null || before.areOverAt(now) ? new Attempts(1, now.plus(limit.period())) : before.andAnother());

        assertBelow(limit.maxAttempts() + 1, made, now);
    }

    private static void assertBelow(int maximum, Attempts made, Instant now) {
        if (made.number() < maximum || made.areOverAt(now)) return;

        throw new TooManyAttemptsException(Duration.between(now, made.end()));
    }

    private record Counter(AttemptLimit limit, String subject) {
    }

    /** How many attempts there have been in the period that ends at {@code end}. */
    private record Attempts(int number, Instant end) {

        Attempts andAnother() {
            return new Attempts(number + 1, end);
        }

        boolean areOverAt(Instant now) {
            return !now.isBefore(end);
        }
    }
}
