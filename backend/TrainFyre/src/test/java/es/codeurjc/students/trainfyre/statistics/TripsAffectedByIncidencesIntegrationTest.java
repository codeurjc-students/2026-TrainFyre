package es.codeurjc.students.trainfyre.statistics;

import es.codeurjc.students.trainfyre.PostgresTestConfiguration;
import es.codeurjc.students.trainfyre.common.domain.Occurrence;
import es.codeurjc.students.trainfyre.ingest.application.port.in.ReportTimetableUseCase;
import es.codeurjc.students.trainfyre.ingest.domain.ScheduledCall;
import es.codeurjc.students.trainfyre.ingest.domain.ScheduledTrip;
import es.codeurjc.students.trainfyre.statistics.application.port.in.AssessServiceDaysUseCase;
import es.codeurjc.students.trainfyre.statistics.application.port.out.IncidencePort;
import es.codeurjc.students.trainfyre.statistics.application.port.out.LineServiceDayPort;
import es.codeurjc.students.trainfyre.statistics.domain.AffectedNetwork;
import es.codeurjc.students.trainfyre.statistics.domain.Cause;
import es.codeurjc.students.trainfyre.statistics.domain.Classification;
import es.codeurjc.students.trainfyre.statistics.domain.LineServiceDay;
import es.codeurjc.students.trainfyre.statistics.domain.ServedTrip;
import es.codeurjc.students.trainfyre.statistics.domain.ServiceHour;
import es.codeurjc.students.trainfyre.statistics.domain.Severity;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;

import java.time.Duration;
import java.time.Instant;
import java.time.ZonedDateTime;
import java.util.List;
import java.util.Map;

import static es.codeurjc.students.trainfyre.ingest.TimetableReportedTestBuilder.aTimetableReported;
import static es.codeurjc.students.trainfyre.statistics.IncidenceTestBuilder.anIncidence;
import static es.codeurjc.students.trainfyre.statistics.LineServiceDayTestBuilder.C5_ON_MONDAY;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;

/** From the timetable of a provider to the summary of the day, through the modules ingest, trips and statistics. */
@SpringBootTest(properties = "spring.jpa.hibernate.ddl-auto=create-drop")
@Import(PostgresTestConfiguration.class)
class TripsAffectedByIncidencesIntegrationTest {

    private static final Instant SEVEN = Instant.parse("2026-12-28T07:10:00Z");
    private static final Instant TEN = Instant.parse("2026-12-28T10:00:00Z");
    private static final Duration LENGTH = Duration.ofMinutes(50);

    @Autowired
    private ReportTimetableUseCase reportTimetableUseCase;
    @Autowired
    private AssessServiceDaysUseCase assessServiceDaysUseCase;
    @Autowired
    private IncidencePort incidencePort;
    @Autowired
    private LineServiceDayPort lineServiceDayPort;

    private static ScheduledTrip trip(String externalId, Instant departure) {
        return new ScheduledTrip(externalId, null, List.of(
                new ScheduledCall("35012", departure, departure), new ScheduledCall("35001", departure.plus(LENGTH), departure.plus(LENGTH))));
    }

    private LineServiceDay storedDay() {
        return lineServiceDayPort.findById(C5_ON_MONDAY).orElseThrow();
    }

    @Test
    void shouldKeepHowManyTripsOfEachHourWereAffectedOnceTheirDetailIsNotKept() {
        reportTimetableUseCase.execute(aTimetableReported().withTrips(List.of(trip("T1", SEVEN), trip("T2", TEN))).build());
        incidencePort.save(anIncidence()
                .withAffectedNetwork(new AffectedNetwork("renfe", "10", List.of("C5")))
                .withOccurrence(new Occurrence(ZonedDateTime.parse("2026-12-28T07:30:00Z"), Duration.ofMinutes(30)))
                .withClassification(new Classification(Severity.HIGH, Cause.OTHER)).build());

        assessServiceDaysUseCase.execute(Instant.parse("2026-12-28T12:00:00Z"));

        assertThat(storedDay().getTrips()).extracting(ServedTrip::tripExternalId, ServedTrip::affectedBy)
                .containsExactly(tuple("T1", Severity.HIGH), tuple("T2", null));

        assessServiceDaysUseCase.execute(Instant.parse("2027-01-05T01:00:00Z"));

        assertThat(storedDay().getTrips()).isEmpty();
        assertThat(storedDay().getHours()).extracting(ServiceHour::start, ServiceHour::planned, ServiceHour::affected).containsExactly(
                tuple(Instant.parse("2026-12-28T07:00:00Z"), 1, Map.of(Severity.HIGH, 1)),
                tuple(TEN, 1, Map.of()));
    }
}
