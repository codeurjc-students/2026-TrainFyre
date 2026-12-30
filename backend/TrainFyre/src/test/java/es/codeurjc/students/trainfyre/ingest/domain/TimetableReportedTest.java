package es.codeurjc.students.trainfyre.ingest.domain;

import es.codeurjc.students.trainfyre.ingest.TimetableReportedTestBuilder;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;

import static es.codeurjc.students.trainfyre.ingest.TimetableReportedTestBuilder.aTimetableReported;
import static es.codeurjc.students.trainfyre.ingest.TimetableReportedTestBuilder.aTrip;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class TimetableReportedTest {

    @Test
    void shouldKeepItsValuesWhenTheyAreValid() {
        LocalDate serviceDate = LocalDate.of(2026, 12, 28);
        ZoneId timezone = ZoneId.of("Europe/Madrid");
        Instant importedAt = Instant.parse("2026-12-27T20:00:00Z");

        TimetableReported report = new TimetableReported("renfe", "10", "C5", serviceDate, timezone, importedAt, List.of(aTrip("T1")), false);

        assertThat(report.provider()).isEqualTo("renfe");
        assertThat(report.mapExternalId()).isEqualTo("10");
        assertThat(report.lineExternalId()).isEqualTo("C5");
        assertThat(report.serviceDate()).isEqualTo(serviceDate);
        assertThat(report.timezone()).isEqualTo(timezone);
        assertThat(report.importedAt()).isEqualTo(importedAt);
        assertThat(report.trips()).containsExactly(aTrip("T1"));
        assertThat(report.detailKept()).isFalse();
    }

    @Test
    void shouldAcceptADayWithoutTripsBecauseItSaysThatThereIsNoService() {
        assertThat(aTimetableReported().withTrips(List.of()).build().trips()).isEmpty();
    }

    @Test
    void shouldNotChangeWhenTheGivenListChanges() {
        List<ScheduledTrip> trips = new ArrayList<>(List.of(aTrip("T1")));
        TimetableReported report = aTimetableReported().withTrips(trips).build();

        trips.clear();

        assertThat(report.trips()).containsExactly(aTrip("T1"));
    }

    @Test
    void shouldRejectTwoTripsWithTheSameExternalId() {
        TimetableReportedTestBuilder repeated = aTimetableReported().withTrips(List.of(aTrip("T1"), aTrip("T1")));

        assertThatThrownBy(repeated::build).isInstanceOf(IllegalArgumentException.class);
    }

    static Stream<Arguments> nullValues() {
        return Stream.of(
                Arguments.of("provider", aTimetableReported().withProvider(null)),
                Arguments.of("map external id", aTimetableReported().withMapExternalId(null)),
                Arguments.of("line external id", aTimetableReported().withLineExternalId(null)),
                Arguments.of("service date", aTimetableReported().withServiceDate(null)),
                Arguments.of("timezone", aTimetableReported().withTimezone(null)),
                Arguments.of("imported at", aTimetableReported().withImportedAt(null)),
                Arguments.of("trips", aTimetableReported().withTrips(null)));
    }

    @ParameterizedTest(name = "null {0}")
    @MethodSource("nullValues")
    void shouldRejectNullValues(String field, TimetableReportedTestBuilder report) {
        assertThatThrownBy(report::build).isInstanceOf(NullPointerException.class);
    }

    static Stream<Arguments> blankValues() {
        return Stream.of(
                Arguments.of("provider", aTimetableReported().withProvider(" ")),
                Arguments.of("map external id", aTimetableReported().withMapExternalId(" ")),
                Arguments.of("line external id", aTimetableReported().withLineExternalId(" ")));
    }

    @ParameterizedTest(name = "blank {0}")
    @MethodSource("blankValues")
    void shouldRejectBlankIds(String field, TimetableReportedTestBuilder report) {
        assertThatThrownBy(report::build).isInstanceOf(IllegalArgumentException.class);
    }
}
