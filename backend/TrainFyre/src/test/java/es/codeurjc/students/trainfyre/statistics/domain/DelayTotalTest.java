package es.codeurjc.students.trainfyre.statistics.domain;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.time.Duration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class DelayTotalTest {

    @ParameterizedTest(name = "{0} counts as {1}")
    @CsvSource({"PT4M, PT4M", "PT0S, PT0S", "PT-2M, PT0S"})
    void shouldBeOneTripWhoseDelayIsZeroIfItWasEarly(Duration delay, Duration total) {
        assertThat(DelayTotal.of(delay)).isEqualTo(new DelayTotal(1, total));
    }

    @Test
    void shouldAddUpTheTripsAndTheirDelays() {
        assertThat(new DelayTotal(2, Duration.ofMinutes(9)).plus(new DelayTotal(1, Duration.ofMinutes(4))))
                .isEqualTo(new DelayTotal(3, Duration.ofMinutes(13)));
    }

    @Test
    void shouldNotBeWithoutATotalNorHaveNegativeTrips() {
        assertThatThrownBy(() -> new DelayTotal(1, null)).isInstanceOf(NullPointerException.class);
        assertThatThrownBy(() -> new DelayTotal(-1, Duration.ZERO)).isInstanceOf(IllegalArgumentException.class);
    }
}
