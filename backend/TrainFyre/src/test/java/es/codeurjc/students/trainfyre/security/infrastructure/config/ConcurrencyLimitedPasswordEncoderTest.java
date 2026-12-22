package es.codeurjc.students.trainfyre.security.infrastructure.config;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

@Timeout(10)
class ConcurrencyLimitedPasswordEncoderTest {

    private static final int LIMIT = 2;
    private static final int CALLS = 12;

    private final PasswordEncoder delegate = mock(PasswordEncoder.class);

    @Test
    void shouldAnswerWhatTheDelegateAnswers() {
        when(delegate.encode("raw")).thenReturn("hash");
        when(delegate.matches("raw", "hash")).thenReturn(true);
        when(delegate.upgradeEncoding("hash")).thenReturn(true);
        PasswordEncoder encoder = new ConcurrencyLimitedPasswordEncoder(delegate, LIMIT);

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
        PasswordEncoder encoder = new ConcurrencyLimitedPasswordEncoder(new SlowEncoder(running, highest), LIMIT);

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
        PasswordEncoder encoder = new ConcurrencyLimitedPasswordEncoder(delegate, 1);

        assertThatThrownBy(() -> encoder.matches("raw", "broken")).isInstanceOf(IllegalArgumentException.class);

        assertThat(encoder.matches("raw", "hash")).isTrue();
    }

    @Test
    void shouldRejectALimitThatIsNotPositive() {
        assertThatThrownBy(() -> new ConcurrencyLimitedPasswordEncoder(delegate, 0)).isInstanceOf(IllegalArgumentException.class);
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
