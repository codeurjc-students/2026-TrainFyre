package es.codeurjc.students.trainfyre.ingest.domain;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.function.Executable;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;

class TripsReportedTest {

    private static final Instant NOW = Instant.parse("2026-12-28T10:00:00Z");
    private static final StopForecast NEXT_STOP = new StopForecast("51009", NOW, false);

    @Test
    void shouldNotChangeWhenTheGivenListsChange() {
        List<StopForecast> stops = new ArrayList<>(List.of(NEXT_STOP));
        List<TripReport> reports = new ArrayList<>(List.of(new TripForecast("T1", stops)));
        TripsReported report = new TripsReported("renfe", "10", NOW, reports);

        stops.clear();
        reports.clear();

        assertThat(report.reports()).containsExactly(new TripForecast("T1", List.of(NEXT_STOP)));
    }

    @Test
    void shouldStripTheIds() {
        assertThat(new TripCancelled(" T1 ").tripExternalId()).isEqualTo("T1");
        assertThat(new StopForecast(" 51009 ", null, true).stopExternalId()).isEqualTo("51009");
    }

    @Test
    void shouldAcceptAPositionOfWhichOnlyTheTripAndTheStatusAreKnown() {
        TripPosition position = new TripPosition("T1", VehicleStatus.IN_TRANSIT, null, null, null);

        assertThat(position.stopExternalId()).isNull();
        assertThat(position.location()).isNull();
        assertThat(position.platform()).isNull();
    }

    static Stream<Arguments> valuesThatAreMissing() {
        return Stream.of(
                missing("provider", () -> new TripsReported(null, "10", NOW, List.of())),
                missing("map", () -> new TripsReported("renfe", null, NOW, List.of())),
                missing("instant", () -> new TripsReported("renfe", "10", null, List.of())),
                missing("reports", () -> new TripsReported("renfe", "10", NOW, null)),
                missing("trip of a position", () -> new TripPosition(null, VehicleStatus.STOPPED, null, null, null)),
                missing("status of a position", () -> new TripPosition("T1", null, null, null, null)),
                missing("trip of a forecast", () -> new TripForecast(null, List.of())),
                missing("stops of a forecast", () -> new TripForecast("T1", null)),
                missing("stop", () -> new StopForecast(null, NOW, false)),
                missing("cancelled trip", () -> new TripCancelled(null)),
                missing("provider of a source", () -> new SourceRead(null, SourceKind.TRIPS, NOW)),
                missing("kind of a source", () -> new SourceRead("renfe", null, NOW)),
                missing("instant of a source", () -> new SourceRead("renfe", SourceKind.TRIPS, null)));
    }

    private static Arguments missing(String value, Executable creation) {
        return Arguments.of(value, creation);
    }

    @ParameterizedTest(name = "without the {0}")
    @MethodSource("valuesThatAreMissing")
    void shouldRejectAReportWithoutWhatItIsAbout(String value, Executable creation) {
        assertThrows(NullPointerException.class, creation);
    }

    static Stream<Arguments> blankIds() {
        return Stream.of(
                missing("provider", () -> new TripsReported(" ", "10", NOW, List.of())),
                missing("map", () -> new TripsReported("renfe", "", NOW, List.of())),
                missing("trip", () -> new TripCancelled(" ")),
                missing("stop", () -> new StopForecast("", NOW, false)));
    }

    @ParameterizedTest(name = "with a blank {0}")
    @MethodSource("blankIds")
    void shouldRejectBlankIds(String value, Executable creation) {
        assertThrows(IllegalArgumentException.class, creation);
    }
}
