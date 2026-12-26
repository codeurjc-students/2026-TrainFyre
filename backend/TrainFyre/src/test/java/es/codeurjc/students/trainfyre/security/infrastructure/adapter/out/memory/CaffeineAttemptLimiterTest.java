package es.codeurjc.students.trainfyre.security.infrastructure.adapter.out.memory;

import es.codeurjc.students.trainfyre.security.domain.AttemptLimit;
import es.codeurjc.students.trainfyre.security.domain.TooManyAttemptsException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class CaffeineAttemptLimiterTest {

    private static final Instant START = Instant.parse("2026-12-26T10:00:00Z");
    private static final Duration PERIOD = Duration.ofMinutes(15);
    private static final AttemptLimit LIMIT = new AttemptLimit("sign-in", 3, PERIOD);
    private static final AttemptLimit ANOTHER_LIMIT = new AttemptLimit("emails", 3, PERIOD);
    private static final String PABLO = "pablo";

    private final Clock clock = mock(Clock.class);
    private final CaffeineAttemptLimiter limiter = new CaffeineAttemptLimiter(clock);

    @BeforeEach
    void setUp() {
        when(clock.instant()).thenReturn(START);
    }

    @Test
    void shouldAcceptAsManyAttemptsAsTheLimitAndNoMore() {
        useAllTheAttempts();

        assertThatExceptionOfType(TooManyAttemptsException.class).isThrownBy(() -> limiter.count(LIMIT, PABLO));
    }

    @Test
    void shouldOnlyAllowAnotherWhileThereAreAttemptsLeft() {
        limiter.count(LIMIT, PABLO);
        limiter.count(LIMIT, PABLO);
        assertThatCode(() -> limiter.assertAllowed(LIMIT, PABLO)).doesNotThrowAnyException();

        limiter.count(LIMIT, PABLO);
        assertThatExceptionOfType(TooManyAttemptsException.class).isThrownBy(() -> limiter.assertAllowed(LIMIT, PABLO));
    }

    @Test
    void shouldNotCountWhatIsOnlyAsked() {
        for (int time = 0; time < 10; time++) limiter.assertAllowed(LIMIT, PABLO);

        assertThatCode(this::useAllTheAttempts).doesNotThrowAnyException();
    }

    @Test
    void shouldTellHowLongIsLeftOfThePeriodThatBeganWithTheFirstAttempt() {
        useAllTheAttempts();
        when(clock.instant()).thenReturn(START.plus(Duration.ofMinutes(10)));

        assertThatExceptionOfType(TooManyAttemptsException.class).isThrownBy(() -> limiter.count(LIMIT, PABLO))
                .satisfies(tooMany -> assertThat(tooMany.getRetryAfter()).isEqualTo(Duration.ofMinutes(5)));
        assertThatExceptionOfType(TooManyAttemptsException.class).isThrownBy(() -> limiter.assertAllowed(LIMIT, PABLO))
                .satisfies(tooMany -> assertThat(tooMany.getRetryAfter()).isEqualTo(Duration.ofMinutes(5)));
    }

    @Test
    void shouldBeginAgainWhenThePeriodEndsEvenIfItWasTriedMeanwhile() {
        useAllTheAttempts();
        assertThatExceptionOfType(TooManyAttemptsException.class).isThrownBy(() -> limiter.count(LIMIT, PABLO));
        when(clock.instant()).thenReturn(START.plus(PERIOD));

        assertThatCode(() -> limiter.assertAllowed(LIMIT, PABLO)).doesNotThrowAnyException();
        assertThatCode(this::useAllTheAttempts).doesNotThrowAnyException();
    }

    @Test
    void shouldCountEachSubjectAndEachLimitApart() {
        useAllTheAttempts();

        assertThatCode(() -> limiter.count(LIMIT, "alice")).doesNotThrowAnyException();
        assertThatCode(() -> limiter.count(ANOTHER_LIMIT, PABLO)).doesNotThrowAnyException();
    }

    @Test
    void shouldNotLoseCountWhenTheyTryAtTheSameTime() {
        AtomicInteger accepted = new AtomicInteger();

        try (var threads = Executors.newFixedThreadPool(8)) {
            for (int time = 0; time < 200; time++) {
                threads.submit(() -> {
                    limiter.count(LIMIT, PABLO);
                    accepted.incrementAndGet();
                });
            }
        }

        assertThat(accepted).hasValue(LIMIT.maxAttempts());
    }

    private void useAllTheAttempts() {
        for (int time = 0; time < LIMIT.maxAttempts(); time++) limiter.count(LIMIT, PABLO);
    }
}
