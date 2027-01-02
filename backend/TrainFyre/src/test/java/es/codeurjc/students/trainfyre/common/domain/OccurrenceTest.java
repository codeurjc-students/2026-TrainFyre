package es.codeurjc.students.trainfyre.common.domain;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.time.Duration;
import java.time.ZoneOffset;
import java.time.ZonedDateTime;
import java.util.stream.Stream;



class OccurrenceTest {

    private ZonedDateTime timestamp = ZonedDateTime.parse("2026-03-27T12:37:00+01:00[Europe/Madrid]");
    private Duration duration = Duration.ofMinutes(30);

    @Test
    void shouldRejectNullTimestamp(){
        assertThrows(IllegalArgumentException.class, () ->{
           new Occurrence(null, duration);
        });
    }

    @Test
    void durationShouldBeZeroIfNull(){
        Occurrence occurrence = new Occurrence(timestamp, null);
        assertEquals(Duration.ZERO, occurrence.duration());
    }

    @Test
    void durationShouldNotBeNegative(){
        assertThrows(IllegalArgumentException.class, () -> {
            new Occurrence(timestamp, Duration.ofMinutes(-2));
        });
    }

    @Test
    void shouldReturnInstantaneusIfDurationIsZero(){
        Occurrence occurrence = new Occurrence(timestamp, Duration.ZERO);
        assertEquals(true, occurrence.isInstantaneous());
    }

    @Test
    void shouldReturnEndTime(){
        Occurrence occurrence = new Occurrence(timestamp, duration);
        assertEquals(timestamp.plus(duration), occurrence.endsAt());
    }

    private static final ZonedDateTime IN_MADRID = ZonedDateTime.parse("2026-03-27T12:37:00+01:00[Europe/Madrid]");
    private static final Duration ONE_HOUR = Duration.ofHours(1);

    @Test
    void shouldBeEqualWhenItIsTheSameInstantWrittenInAnotherZone() {
        Occurrence reported = new Occurrence(IN_MADRID, ONE_HOUR);
        Occurrence stored = new Occurrence(IN_MADRID.withZoneSameInstant(ZoneOffset.UTC), ONE_HOUR);

        assertThat(stored).isEqualTo(reported).hasSameHashCodeAs(reported);
    }

    static Stream<Arguments> differentOccurrences() {
        return Stream.of(
                Arguments.of("another instant", new Occurrence(IN_MADRID.plusSeconds(1), ONE_HOUR)),
                Arguments.of("the same local time of another zone", new Occurrence(IN_MADRID.withZoneSameLocal(ZoneOffset.UTC), ONE_HOUR)),
                Arguments.of("another duration", new Occurrence(IN_MADRID, ONE_HOUR.plusMinutes(1))),
                Arguments.of("an end that is not known", new Occurrence(IN_MADRID, ONE_HOUR, true)),
                Arguments.of("nothing", null)
        );
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("differentOccurrences")
    void shouldNotBeEqualWhenTheInstantTheDurationOrKnowingTheEndDiffer(String scenario, Occurrence other) {
        assertThat(new Occurrence(IN_MADRID, ONE_HOUR)).isNotEqualTo(other);
    }

    @Test
    void shouldHaveAKnownEndUnlessItSaysOtherwise() {
        assertThat(new Occurrence(IN_MADRID, ONE_HOUR).openEnded()).isFalse();
        assertThat(new Occurrence(IN_MADRID, ONE_HOUR, true).openEnded()).isTrue();
    }

    private static final long FRACTION_OF_A_SECOND = 866_528_174;

    static Stream<Arguments> timesWithFractionsOfASecond() {
        return Stream.of(
                Arguments.of("the start", IN_MADRID.plusNanos(FRACTION_OF_A_SECOND), ONE_HOUR),
                Arguments.of("the duration", IN_MADRID, ONE_HOUR.plusNanos(FRACTION_OF_A_SECOND)),
                Arguments.of("both, although it ends at a whole second",
                        IN_MADRID.plusNanos(FRACTION_OF_A_SECOND), ONE_HOUR.minusNanos(FRACTION_OF_A_SECOND))
        );
    }

    @ParameterizedTest(name = "in {0}")
    @MethodSource("timesWithFractionsOfASecond")
    void shouldStartAndEndAtAWholeSecondWhenThereAreFractions(String scenario, ZonedDateTime start, Duration lasting) {
        assertThat(new Occurrence(start, lasting)).isEqualTo(new Occurrence(IN_MADRID, ONE_HOUR));
    }
}
