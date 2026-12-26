package es.codeurjc.students.trainfyre.security.infrastructure.config;

import es.codeurjc.students.trainfyre.security.domain.PasswordChecksBusyException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.awaitility.Awaitility.await;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

@Timeout(10)
class ConcurrencyLimitedPasswordEncoderTest {

    private static final int LIMIT = 2;
    private static final int CALLS = 12;
    private static final int NONE_WAITING = 0;

    private final PasswordEncoder delegate = mock(PasswordEncoder.class);

    @Test
    void shouldAnswerWhatTheDelegateAnswers() {
        when(delegate.encode("raw")).thenReturn("hash");
        when(delegate.matches("raw", "hash")).thenReturn(true);
        when(delegate.upgradeEncoding("hash")).thenReturn(true);
        PasswordEncoder encoder = new ConcurrencyLimitedPasswordEncoder(delegate, LIMIT, NONE_WAITING);

        assertThat(encoder.encode("raw")).isEqualTo("hash");
        assertThat(encoder.matches("raw", "hash")).isTrue();
        assertThat(encoder.matches("other", "hash")).isFalse();
        assertThat(encoder.upgradeEncoding("hash")).isTrue();
    }

    @Test
    void shouldNeverHashMorePasswordsAtOnceThanTheLimit() throws InterruptedException {
        AtomicInteger running = new AtomicInteger();
        AtomicInteger highest = new AtomicInteger();
        CountDownLatch done = new CountDownLatch(CALLS);
        PasswordEncoder encoder = new ConcurrencyLimitedPasswordEncoder(new SlowEncoder(running, highest), LIMIT, CALLS);

        try (var threads = Executors.newFixedThreadPool(CALLS)) {
            for (int call = 0; call < CALLS; call++) {
                threads.submit(() -> {
                    encoder.matches("raw", "hash");
                    done.countDown();
                });
            }
            done.await();
        }

        assertThat(highest.get()).isBetween(1, LIMIT);
    }

    @Test
    void shouldFreeThePlaceWhenTheDelegateFails() {
        when(delegate.matches("raw", "broken")).thenThrow(new IllegalArgumentException("broken hash"));
        when(delegate.matches("raw", "hash")).thenReturn(true);
        PasswordEncoder encoder = new ConcurrencyLimitedPasswordEncoder(delegate, 1, NONE_WAITING);

        assertThatThrownBy(() -> encoder.matches("raw", "broken")).isInstanceOf(IllegalArgumentException.class);

        assertThat(encoder.matches("raw", "hash")).isTrue();
    }

    @Test
    void shouldRejectAtOnceThePasswordsThatDoNotFitInTheQueueAndAcceptThemLater() throws InterruptedException {
        CountDownLatch checking = new CountDownLatch(1);
        CountDownLatch release = new CountDownLatch(1);
        when(delegate.matches("raw", "slow")).thenAnswer(call -> {
            checking.countDown();
            return release.await(5, TimeUnit.SECONDS);
        });
        PasswordEncoder encoder = new ConcurrencyLimitedPasswordEncoder(delegate, 1, 1);

        try (var threads = Executors.newFixedThreadPool(2)) {
            threads.submit(() -> encoder.matches("raw", "slow"));
            checking.await();
            Thread waiting = Thread.ofVirtual().start(() -> encoder.matches("raw", "slow"));
            await().until(() -> waiting.getState() == Thread.State.WAITING);

            assertThatThrownBy(() -> encoder.matches("raw", "slow")).isInstanceOf(PasswordChecksBusyException.class);
            assertThatThrownBy(() -> encoder.encode("raw")).isInstanceOf(PasswordChecksBusyException.class);

            release.countDown();
            waiting.join();
        }

        assertThatCode(() -> encoder.matches("raw", "slow")).doesNotThrowAnyException();
    }

    @ParameterizedTest(name = "limit={0}, waiting={1}")
    @CsvSource({"0, 1", "1, -1"})
    void shouldRejectALimitThatIsNotPositiveOrAQueueThatIsNegative(int limit, int maxWaiting) {
        assertThatThrownBy(() -> new ConcurrencyLimitedPasswordEncoder(delegate, limit, maxWaiting)).isInstanceOf(IllegalArgumentException.class);
    }

    private record SlowEncoder(AtomicInteger running, AtomicInteger highest) implements PasswordEncoder {

        @Override
        public String encode(CharSequence rawPassword) {
            throw new UnsupportedOperationException();
        }

        @Override
        public boolean matches(CharSequence rawPassword, String encodedPassword) {
            highest.accumulateAndGet(running.incrementAndGet(), Math::max);
            try {
                Thread.sleep(20);
            } catch (InterruptedException interrupted) {
                Thread.currentThread().interrupt();
            }
            running.decrementAndGet();
            return true;
        }
    }
}
