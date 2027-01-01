package es.codeurjc.students.trainfyre.statistics.domain;

import es.codeurjc.students.trainfyre.common.domain.LineSource;
import es.codeurjc.students.trainfyre.common.domain.DataSource;
import es.codeurjc.students.trainfyre.common.domain.Occurrence;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.time.Duration;
import java.time.Instant;
import java.time.ZonedDateTime;
import java.util.List;

import static es.codeurjc.students.trainfyre.statistics.LineServiceDayTestBuilder.C5_ON_MONDAY;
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
                new AffectedNetwork(new DataSource("renfe", "10"), List.of("C4", "C5")), new Occurrence(startsAt, duration, openEnded),
                new Description("Avería", "Avería en Atocha"), new Classification(severity, Cause.OTHER), "ext"), lastSeenAt);
    }

    @ParameterizedTest(name = "from {0} to {1}: {2}")
    @CsvSource({
            "07:20, 07:30, true", "06:00, 12:00, true", "06:00, 07:11, true", "07:59, 09:00, true",
            "06:00, 07:10, false", "08:00, 09:00, false"
    })
    void shouldCoincideWithATripWhenItLastsAtSomeInstantOfItsPlannedHours(String start, String end, boolean coincides) {
        ReportedIncidence incidence = incidence(Severity.HIGH, start, end, false, null);

        assertThat(incidence.coincidesWith(TRIP, AFTER_THE_TRIP)).isEqualTo(coincides);
    }

    @ParameterizedTest(name = "{0}/{1}, line {2}: {3}")
    @CsvSource({"renfe, 10, C5, true", "renfe, 10, C4, true", "renfe, 10, C3, false", "renfe, 20, C5, false", "metro, 10, C5, false"})
    void shouldOnlyDisturbItsLines(String provider, String map, String line, boolean disturbs) {
        ReportedIncidence incidence = incidence(Severity.HIGH, "07:20", "07:30", false, null);

        assertThat(incidence.disturbs(new LineSource(new DataSource(provider, map), line))).isEqualTo(disturbs);
    }

    @ParameterizedTest(name = "{0} from {1} to {2}")
    @CsvSource({"INFORMATIONAL, 06:00, 12:00", "HIGH, 07:30, 07:30"})
    void shouldNotDisturbAnyLineWhenItIsOnlyANoticeOrDoesNotLast(Severity severity, String start, String end) {
        ReportedIncidence incidence = incidence(severity, start, end, false, null);

        assertThat(incidence.disturbs(C5_ON_MONDAY.line())).isFalse();
    }

    @ParameterizedTest(name = "last seen at {0}: {1}")
    @CsvSource({"07:09, false", "07:10, false", "07:11, true", ", true"})
    void shouldEndWhenItWasLastSeenForATripThatHasLeftIfNobodyHasSaidItsEnd(String lastSeen, boolean coincides) {
        Instant lastSeenAt = lastSeen == null ? null : Instant.parse("2026-12-28T" + lastSeen + ":00Z");
        ReportedIncidence incidence = incidence(Severity.HIGH, "06:00", "09:00", true, lastSeenAt);

        assertThat(incidence.coincidesWith(TRIP, AFTER_THE_TRIP)).isEqualTo(coincides);
    }

    @Test
    void shouldUseItsCalculatedEndForATripThatHasNotLeft() {
        ReportedIncidence incidence = incidence(Severity.HIGH, "06:00", "09:00", true, BEFORE_THE_TRIP);

        assertThat(incidence.coincidesWith(TRIP, BEFORE_THE_TRIP)).isTrue();
    }

    @Test
    void shouldIgnoreWhenItWasLastSeenIfItsEndIsKnown() {
        ReportedIncidence incidence = incidence(Severity.HIGH, "06:00", "09:00", false, BEFORE_THE_TRIP);

        assertThat(incidence.coincidesWith(TRIP, AFTER_THE_TRIP)).isTrue();
    }

    @Test
    void shouldCoincideWithTheTripInProgressWhenItWasOnlySeenAsItStartedOrBefore() {
        ReportedIncidence incidence = incidence(Severity.HIGH, "07:30", "09:00", true, BEFORE_THE_TRIP);

        assertThat(incidence.coincidesWith(TRIP, AFTER_THE_TRIP)).isTrue();
    }

    @Test
    void shouldNeedItsDetails() {
        assertThatThrownBy(() -> new ReportedIncidence(null, AFTER_THE_TRIP)).isInstanceOf(NullPointerException.class);
    }
}
