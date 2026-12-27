package es.codeurjc.students.trainfyre.statistics.domain;

import es.codeurjc.students.trainfyre.common.domain.Occurrence;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.time.Duration;
import java.time.Instant;
import java.time.ZonedDateTime;
import java.util.List;

import static es.codeurjc.students.trainfyre.statistics.LineServiceDayTestBuilder.C5_ON_MONDAY;
import static es.codeurjc.students.trainfyre.statistics.LineServiceDayTestBuilder.MONDAY;
import static es.codeurjc.students.trainfyre.statistics.LineServiceDayTestBuilder.aTrip;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** The trip leaves at 07:10 and arrives at 08:00. */
class ReportedIncidenceTest {

    private static final ServedTrip TRIP = aTrip("T1", "2026-12-28T07:10:00Z");
    private static final Instant BEFORE_THE_TRIP = Instant.parse("2026-12-28T07:00:00Z");
    private static final Instant AFTER_THE_TRIP = Instant.parse("2026-12-28T12:00:00Z");

    private static ReportedIncidence incidence(Severity severity, String start, String end, boolean openEnded, Instant lastSeenAt) {
        ZonedDateTime startsAt = ZonedDateTime.parse("2026-12-28T" + start + ":00Z");
        Duration duration = Duration.between(startsAt, ZonedDateTime.parse("2026-12-28T" + end + ":00Z"));
        return new ReportedIncidence(new IncidenceDetails(
                new AffectedNetwork("renfe", "10", List.of("C4", "C5")), new Occurrence(startsAt, duration, openEnded),
                new Description("Avería", "Avería en Atocha"), new Classification(severity, Cause.OTHER), "ext"), lastSeenAt);
    }

    @ParameterizedTest(name = "from {0} to {1}: {2}")
    @CsvSource({
            "07:20, 07:30, true", "06:00, 12:00, true", "06:00, 07:11, true", "07:59, 09:00, true",
            "06:00, 07:10, false", "08:00, 09:00, false", "07:30, 07:30, false"
    })
    void shouldAffectATripOfItsLinesWhenTheyCoincide(String start, String end, boolean affects) {
        ReportedIncidence incidence = incidence(Severity.HIGH, start, end, false, null);

        assertThat(incidence.affects(C5_ON_MONDAY, TRIP, AFTER_THE_TRIP)).isEqualTo(affects);
    }

    @ParameterizedTest(name = "{0}/{1}, line {2}: {3}")
    @CsvSource({"renfe, 10, C5, true", "renfe, 10, C4, true", "renfe, 10, C3, false", "renfe, 20, C5, false", "metro, 10, C5, false"})
    void shouldOnlyAffectTheTripsOfItsLines(String provider, String map, String line, boolean affects) {
        ReportedIncidence incidence = incidence(Severity.HIGH, "07:20", "07:30", false, null);

        assertThat(incidence.affects(new LineServiceDayId(provider, map, line, MONDAY), TRIP, AFTER_THE_TRIP)).isEqualTo(affects);
    }

    @Test
    void shouldNotAffectAnyTripWhenItIsOnlyANotice() {
        ReportedIncidence notice = incidence(Severity.INFORMATIONAL, "06:00", "12:00", false, null);

        assertThat(notice.affects(C5_ON_MONDAY, TRIP, AFTER_THE_TRIP)).isFalse();
    }

    @ParameterizedTest(name = "last seen at {0}: {1}")
    @CsvSource({"07:09, false", "07:10, false", "07:11, true", ", true"})
    void shouldEndWhenItWasLastSeenForATripThatHasLeftIfNobodyHasSaidItsEnd(String lastSeen, boolean affects) {
        Instant lastSeenAt = lastSeen == null ? null : Instant.parse("2026-12-28T" + lastSeen + ":00Z");
        ReportedIncidence incidence = incidence(Severity.HIGH, "06:00", "09:00", true, lastSeenAt);

        assertThat(incidence.affects(C5_ON_MONDAY, TRIP, AFTER_THE_TRIP)).isEqualTo(affects);
    }

    @Test
    void shouldUseItsCalculatedEndForATripThatHasNotLeft() {
        ReportedIncidence incidence = incidence(Severity.HIGH, "06:00", "09:00", true, BEFORE_THE_TRIP);

        assertThat(incidence.affects(C5_ON_MONDAY, TRIP, BEFORE_THE_TRIP)).isTrue();
    }

    @Test
    void shouldIgnoreWhenItWasLastSeenIfItsEndIsKnown() {
        ReportedIncidence incidence = incidence(Severity.HIGH, "06:00", "09:00", false, BEFORE_THE_TRIP);

        assertThat(incidence.affects(C5_ON_MONDAY, TRIP, AFTER_THE_TRIP)).isTrue();
    }

    @Test
    void shouldAffectTheTripInProgressWhenItWasOnlySeenAsItStartedOrBefore() {
        ReportedIncidence incidence = incidence(Severity.HIGH, "07:30", "09:00", true, BEFORE_THE_TRIP);

        assertThat(incidence.affects(C5_ON_MONDAY, TRIP, AFTER_THE_TRIP)).isTrue();
    }

    @Test
    void shouldNeedItsDetails() {
        assertThatThrownBy(() -> new ReportedIncidence(null, AFTER_THE_TRIP)).isInstanceOf(NullPointerException.class);
    }
}
