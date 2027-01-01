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

    /**
     * Each trip is its delay in minutes, {@code x} if it was cancelled or {@code ?} if nobody knows how it arrived, followed by
     * the initial of the severity that affects it, if any.
     */
    private static ServiceHour hourWith(String... trips) {
        return ServiceHour.of(SEVEN, Arrays.stream(trips).map(PunctualityTest::trip).toList());
    }

    private static ServedTrip trip(String result) {
        String arrival = result.replaceAll("[A-Z]", "");
        FinalDelay delay = arrival.matches("[x?]") ? null : new FinalDelay(Duration.ofMinutes(Long.parseLong(arrival)), false);
        Severity severity = Arrays.stream(Severity.values())
                .filter(value -> result.endsWith(value.name().substring(0, 1))).findFirst().orElse(null);

        return ServedTrip.of("T1", SEVEN, SEVEN.plusSeconds(3600), arrival.equals("x"), 0, delay).affectedBy(severity);
    }

    @Test
    void shouldAddUpTheTripsOfItsHours() {
        Punctuality punctuality = Punctuality.of(List.of(hourWith("0", "4", "x"), hourWith("4", "12", "?")));

        assertThat(punctuality.trips()).isEqualTo(6);
        assertThat(punctuality.cancelled()).isEqualTo(1);
        assertThat(punctuality.known()).isEqualTo(5);
        assertThat(punctuality.onTime()).isEqualTo(3);
        assertThat(punctuality.delays()).containsOnly(
                Map.entry(DelayBand.UP_TO_3, new DelayTotal(1, Duration.ZERO)),
                Map.entry(DelayBand.UP_TO_5, new DelayTotal(2, Duration.ofMinutes(8))),
                Map.entry(DelayBand.UP_TO_15, new DelayTotal(1, Duration.ofMinutes(12))));
        assertThat(punctuality.tripsWith(DelayBand.UP_TO_5)).isEqualTo(2);
        assertThat(punctuality.tripsWith(DelayBand.OVER_15)).isZero();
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

    @ParameterizedTest(name = "{0}: {1}%")
    @CsvSource({
            "0 20 ?, 100", "0 0 0 x, 75", "0 0 0 0C, 75", "0 0 0 0H, 87",
            "0M 0L 0I ?, 100", "xC xH xM 0, 25", "0C 0C, 0", "0H 0H, 50"
    })
    void shouldTakeFromTheServiceTheCancelledTripsTheOnesOfACriticalIncidenceAndHalfOfTheOnesOfAHighOne(String trips, int percentage) {
        Punctuality punctuality = Punctuality.of(List.of(hourWith(trips.split(" "))));

        assertThat(punctuality.servicePercentage()).contains(percentage);
    }

    @ParameterizedTest(name = "{0}: {1}")
    @CsvSource({"0 0, 100", "0 20, 75", "0 0 0 x, 75", "0 5 6 0H, 81", "20C 20C, 0", "0C ? ?, "})
    void shouldScoreTheMeanOfThePunctualityAndTheServiceOnlyIfThePunctualityIsKnown(String trips, Integer score) {
        Punctuality punctuality = Punctuality.of(List.of(hourWith(trips.split(" "))));

        assertThat(punctuality.reliability().orElse(null)).isEqualTo(score);
    }

    @Test
    void shouldNotKnowAnythingWithoutTrips() {
        Punctuality punctuality = Punctuality.of(List.of());

        assertThat(punctuality.trips()).isZero();
        assertThat(punctuality.onTimePercentage()).isEmpty();
        assertThat(punctuality.meanLateness()).isEmpty();
        assertThat(punctuality.servicePercentage()).isEmpty();
        assertThat(punctuality.reliability()).isEmpty();
    }
}
