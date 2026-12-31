package es.codeurjc.students.trainfyre.statistics.domain;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.time.Duration;
import java.time.Instant;
import java.util.Arrays;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class PunctualityTest {

    private static final Instant SEVEN = Instant.parse("2026-12-28T07:00:00Z");

    /** Each trip is its delay in minutes, {@code x} if it was cancelled or {@code ?} if nobody knows how it arrived. */
    private static ServiceHour hourWith(String... trips) {
        return ServiceHour.of(SEVEN, Arrays.stream(trips).map(PunctualityTest::trip).toList());
    }

    private static ServedTrip trip(String result) {
        Duration delay = result.matches("[x?]") ? null : Duration.ofMinutes(Long.parseLong(result));
        return ServedTrip.of("T1", SEVEN, SEVEN.plusSeconds(3600), result.equals("x"), 0, delay, false);
    }

    @Test
    void shouldAddUpTheTripsOfItsHours() {
        Punctuality punctuality = Punctuality.of(List.of(hourWith("0", "4", "x"), hourWith("4", "12", "?")));

        assertThat(punctuality.trips()).isEqualTo(6);
        assertThat(punctuality.cancelled()).isEqualTo(1);
        assertThat(punctuality.known()).isEqualTo(5);
        assertThat(punctuality.onTime()).isEqualTo(3);
        assertThat(punctuality.delays()).containsOnly(
                Map.entry(DelayBand.UP_TO_3, 1), Map.entry(DelayBand.UP_TO_5, 2), Map.entry(DelayBand.UP_TO_15, 1));
    }

    @ParameterizedTest(name = "{0}: {1}%")
    @CsvSource({
            "0 5 6, 66", "-3 0, 100", "0 x, 50", "9 x, 0",
            "0 ?, 100", "0 0 ? ?, 100", "0 ? ?, ", "?, "
    })
    void shouldCountTheOnesOnTimeOutOfTheKnownOnesOnlyIfTheyAreHalfOfThemAtLeast(String trips, Integer percentage) {
        Punctuality punctuality = Punctuality.of(List.of(hourWith(trips.split(" "))));

        assertThat(punctuality.onTimePercentage().orElse(null)).isEqualTo(percentage);
    }

    @ParameterizedTest(name = "{0}: {1}")
    @CsvSource({"0 5 6 9, PT7M30S", "20 x ?, PT20M", "-4 5, ", "0 x, ", "20 ? ?, "})
    void shouldGiveTheMeanDelayOfOnlyTheOnesThatWereLate(String trips, Duration mean) {
        Punctuality punctuality = Punctuality.of(List.of(hourWith(trips.split(" "))));

        assertThat(punctuality.meanLateness().orElse(null)).isEqualTo(mean);
    }

    @Test
    void shouldNotKnowAnythingWithoutTrips() {
        Punctuality punctuality = Punctuality.of(List.of());

        assertThat(punctuality.trips()).isZero();
        assertThat(punctuality.onTimePercentage()).isEmpty();
        assertThat(punctuality.meanLateness()).isEmpty();
    }
}
