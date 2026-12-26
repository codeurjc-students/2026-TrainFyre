package es.codeurjc.students.trainfyre.security.domain;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import java.time.Duration;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThatNoException;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class AttemptLimitTest {

    private static final Duration PERIOD = Duration.ofMinutes(15);

    @Test
    void shouldAcceptASingleAttempt() {
        assertThatNoException().isThrownBy(() -> new AttemptLimit("sign-in", 1, PERIOD));
    }

    @ParameterizedTest(name = "[{index}] name={0}, attempts={1}, period={2}")
    @MethodSource("invalidLimits")
    void shouldRejectALimitThatLimitsNothing(String name, int attempts, Duration period, Class<? extends Throwable> reason) {
        assertThatThrownBy(() -> new AttemptLimit(name, attempts, period)).isInstanceOf(reason);
    }

    private static Stream<Arguments> invalidLimits() {
        return Stream.of(
                Arguments.of(null, 1, PERIOD, NullPointerException.class),
                Arguments.of("sign-in", 1, null, NullPointerException.class),
                Arguments.of("sign-in", 0, PERIOD, IllegalArgumentException.class),
                Arguments.of("sign-in", 1, Duration.ZERO, IllegalArgumentException.class)
        );
    }
}
