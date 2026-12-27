package es.codeurjc.students.trainfyre.ingest.domain;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.function.Executable;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ScheduledTripTest {

    private static final String EXTERNAL_ID = "1061L27757C5";
    private static final ScheduledCall FIRST = callAt("35012", "2026-12-28T07:10:00Z", "2026-12-28T07:11:00Z");
    private static final ScheduledCall SECOND = callAt("35010", "2026-12-28T07:15:00Z", "2026-12-28T07:16:00Z");
    private static final ScheduledCall BEFORE_THE_SECOND_LEAVES = callAt("35009", "2026-12-28T07:15:30Z", "2026-12-28T07:17:00Z");

    private static ScheduledCall callAt(String stop, String arrival, String departure) {
        return new ScheduledCall(stop, Instant.parse(arrival), Instant.parse(departure));
    }

    @Test
    void shouldKeepItsValuesAndStripTheTexts() {
        ScheduledTrip trip = new ScheduledTrip(" " + EXTERNAL_ID + " ", " Móstoles-El Soto ", List.of(FIRST, SECOND));

        assertThat(trip.externalId()).isEqualTo(EXTERNAL_ID);
        assertThat(trip.headsign()).isEqualTo("Móstoles-El Soto");
        assertThat(trip.calls()).containsExactly(FIRST, SECOND);
    }

    @ParameterizedTest(name = "[{index}] headsign=''{0}''")
    @NullSource
    @ValueSource(strings = {"", " "})
    void shouldHaveNoHeadsignWhenTheProviderDoesNotSayIt(String headsign) {
        assertThat(new ScheduledTrip(EXTERNAL_ID, headsign, List.of(FIRST, SECOND)).headsign()).isNull();
    }

    @Test
    void shouldNotChangeWhenTheGivenListChanges() {
        List<ScheduledCall> calls = new ArrayList<>(List.of(FIRST, SECOND));
        ScheduledTrip trip = new ScheduledTrip(EXTERNAL_ID, null, calls);

        calls.clear();

        assertThat(trip.calls()).containsExactly(FIRST, SECOND);
    }

    static Stream<Arguments> invalidCalls() {
        return Stream.of(
                Arguments.of("no stops", List.of()),
                Arguments.of("only one stop", List.of(FIRST)),
                Arguments.of("stops in the wrong order", List.of(SECOND, FIRST)),
                Arguments.of("an arrival before the previous departure", List.of(FIRST, SECOND, BEFORE_THE_SECOND_LEAVES)));
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("invalidCalls")
    void shouldRejectCallsThatAreNotATrip(String scenario, List<ScheduledCall> calls) {
        assertThatThrownBy(() -> new ScheduledTrip(EXTERNAL_ID, null, calls)).isInstanceOf(IllegalArgumentException.class);
    }

    static Stream<Executable> nullValues() {
        return Stream.of(
                () -> new ScheduledTrip(null, null, List.of(FIRST, SECOND)),
                () -> new ScheduledTrip(EXTERNAL_ID, null, null));
    }

    @ParameterizedTest(name = "null value {index}")
    @MethodSource("nullValues")
    void shouldRejectNullValues(Executable creation) {
        assertThatThrownBy(creation::execute).isInstanceOf(NullPointerException.class);
    }

    @Test
    void shouldRejectABlankExternalId() {
        assertThatThrownBy(() -> new ScheduledTrip(" ", null, List.of(FIRST, SECOND))).isInstanceOf(IllegalArgumentException.class);
    }
}
