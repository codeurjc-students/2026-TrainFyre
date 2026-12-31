package es.codeurjc.students.trainfyre.statistics.domain;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.EnumSource;

import java.time.Duration;

import static org.assertj.core.api.Assertions.assertThat;

class DelayBandTest {

    @ParameterizedTest(name = "{0} is {1}")
    @CsvSource({
            "PT-2M, UP_TO_3", "PT0S, UP_TO_3", "PT3M, UP_TO_3",
            "PT3M1S, UP_TO_5", "PT5M, UP_TO_5",
            "PT5M1S, UP_TO_10", "PT10M, UP_TO_10",
            "PT10M1S, UP_TO_15", "PT15M, UP_TO_15",
            "PT15M1S, OVER_15", "PT3H, OVER_15"
    })
    void shouldIncludeItsLimit(Duration delay, DelayBand band) {
        assertThat(DelayBand.of(delay)).isEqualTo(band);
    }

    @ParameterizedTest
    @EnumSource
    void shouldBeOnTimeUpToFiveMinutes(DelayBand band) {
        assertThat(band.isOnTime()).isEqualTo(band == DelayBand.UP_TO_3 || band == DelayBand.UP_TO_5);
    }
}
