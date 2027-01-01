package es.codeurjc.students.trainfyre.statistics.infrastructure.out;

import es.codeurjc.students.trainfyre.common.domain.LineSource;
import es.codeurjc.students.trainfyre.common.domain.DataSource;
import es.codeurjc.students.trainfyre.PostgresTestConfiguration;
import es.codeurjc.students.trainfyre.statistics.domain.ConcurrentLineServiceDayUpdateException;
import es.codeurjc.students.trainfyre.statistics.domain.LineServiceDay;
import es.codeurjc.students.trainfyre.statistics.domain.LineServiceDayId;
import es.codeurjc.students.trainfyre.statistics.domain.FinalDelay;
import es.codeurjc.students.trainfyre.statistics.domain.ServedTrip;
import es.codeurjc.students.trainfyre.statistics.domain.Severity;
import es.codeurjc.students.trainfyre.statistics.infrastructure.adapter.out.persistance.sql.LineServiceDayJPARepository;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.context.annotation.Import;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.stream.Stream;

import static es.codeurjc.students.trainfyre.statistics.LineServiceDayTestBuilder.C5_ON_MONDAY;
import static es.codeurjc.students.trainfyre.statistics.LineServiceDayTestBuilder.MONDAY;
import static es.codeurjc.students.trainfyre.statistics.LineServiceDayTestBuilder.aLineServiceDay;
import static es.codeurjc.students.trainfyre.statistics.LineServiceDayTestBuilder.aTrip;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Import({LineServiceDayJPARepository.class, PostgresTestConfiguration.class})
class LineServiceDayPersistenceIntegrationTest {

    private static final Instant DEPARTURE = Instant.parse("2026-12-28T07:10:00Z");
    private static final Instant ARRIVAL = Instant.parse("2026-12-28T08:00:00Z");

    @Autowired
    private LineServiceDayJPARepository adapter;

    @Autowired
    private EntityManager entityManager;

    private void save(LineServiceDay day) {
        adapter.save(day);
        entityManager.flush();
        entityManager.clear();
    }

    private LineServiceDay stored() {
        return adapter.findById(C5_ON_MONDAY).orElseThrow();
    }

    @Test
    void shouldKeepADayWithEverythingThatIsKnownOfItsTrips() {
        List<ServedTrip> trips = List.of(
                new ServedTrip("T1", DEPARTURE, ARRIVAL, true, 2, new FinalDelay(Duration.ofSeconds(-90), true), Severity.HIGH), aTrip("T2", "2026-12-28T10:00:00Z"));

        save(LineServiceDay.of(C5_ON_MONDAY));
        save(LineServiceDay.reconstitute(C5_ON_MONDAY, 0L, false, trips, List.of()));

        assertThat(stored().getId()).isEqualTo(C5_ON_MONDAY);
        assertThat(stored().getTrips()).isEqualTo(trips);
        assertThat(stored().isCompacted()).isFalse();
        assertThat(stored().getVersion()).isEqualTo(1L);
    }

    @Test
    void shouldReadTheTripsThatWereStoredBeforeKnowingWhereTheirDelayComesFrom() {
        save(aLineServiceDay().withTrips(aTrip("T1", "2026-12-28T10:00:00Z")).build());
        entityManager.createNativeQuery("update line_service_day set trips = trips #- '{0,forecastDelay}'").executeUpdate();

        assertThat(stored().getTrips()).containsExactly(aTrip("T1", "2026-12-28T10:00:00Z"));
    }

    @Test
    void shouldKeepTheHoursOfACompactedDay() {
        LineServiceDay day = LineServiceDay.of(C5_ON_MONDAY);
        day.synchronizeWith(List.of(ServedTrip.of("T1", DEPARTURE, ARRIVAL, true, 2, new FinalDelay(Duration.ofSeconds(200), true))));
        day.compact();

        save(day);

        assertThat(stored().isCompacted()).isTrue();
        assertThat(stored().getTrips()).isEmpty();
        assertThat(stored().getHours()).hasSize(1).isEqualTo(day.getHours());
    }

    @ParameterizedTest(name = "{0}")
    @CsvSource({
            "trips, 'affectedBy, arrival, cancelled, delay, departure, forecastDelay, skippedCalls, trip'",
            "hours, 'affected, cancelled, delays, forecastDelays, planned, start, totalDelays, withSkippedCalls'"
    })
    void shouldKeepTheNamesOfWhatIsAlreadyStored(String column, String names) {
        LineServiceDay day = LineServiceDay.of(C5_ON_MONDAY);
        day.synchronizeWith(List.of(ServedTrip.of("T1", DEPARTURE, ARRIVAL, false, 0, new FinalDelay(Duration.ofSeconds(200), true))));
        if (column.equals("hours")) day.compact();

        save(day);

        assertThat(entityManager.createNativeQuery("select string_agg(name, ', ' order by name) from line_service_day, jsonb_object_keys("
                + column + " -> 0) name").getSingleResult()).isEqualTo(names);
    }

    @Test
    void shouldFindNothingWhenTheDayIsNotStored() {
        assertThat(adapter.findById(C5_ON_MONDAY)).isEmpty();
    }

    @Test
    void shouldTellTheDaysThatAreNotCompacted() {
        LineServiceDayId onSunday = new LineServiceDayId(new LineSource(new DataSource("renfe", "10"), "C5"), MONDAY.minusDays(1));
        LineServiceDay compacted = aLineServiceDay().on(onSunday).build();
        compacted.compact();
        save(compacted);
        save(aLineServiceDay().build());

        assertThat(adapter.findAllOpenIds()).containsExactly(C5_ON_MONDAY);
    }

    @Test
    void shouldFindTheDaysOfSomeLinesOfAMapBetweenTwoDatesBothIncluded() {
        LineServiceDayId onSunday = new LineServiceDayId(new LineSource(new DataSource("renfe", "10"), "C5"), MONDAY.minusDays(1));
        LineServiceDayId ofC3 = new LineServiceDayId(new LineSource(new DataSource("renfe", "10"), "C3"), MONDAY);
        Stream.of(C5_ON_MONDAY, onSunday, ofC3, new LineServiceDayId(new LineSource(new DataSource("renfe", "10"), "C5"), MONDAY.minusDays(2)),
                        new LineServiceDayId(new LineSource(new DataSource("renfe", "10"), "C5"), MONDAY.plusDays(1)), new LineServiceDayId(new LineSource(new DataSource("renfe", "10"), "C1"), MONDAY),
                        new LineServiceDayId(new LineSource(new DataSource("renfe", "20"), "C5"), MONDAY), new LineServiceDayId(new LineSource(new DataSource("emt", "10"), "C5"), MONDAY))
                .forEach(id -> save(aLineServiceDay().on(id).build()));
        save(LineServiceDay.reconstitute(ofC3, 0L, false, List.of(ServedTrip.of("T1", DEPARTURE, ARRIVAL, false, 0, new FinalDelay(Duration.ZERO, false))), List.of()));

        assertThat(adapter.findAllBetween(new DataSource("renfe", "10"), List.of("C5", "C3"), MONDAY.minusDays(1), MONDAY))
                .extracting(LineServiceDay::getId).containsExactlyInAnyOrder(C5_ON_MONDAY, onSunday, ofC3);
    }

    @Test
    void shouldNotReadTheDaysWhenItIsNotKnownHowAnyOfTheirTripsWent() {
        save(aLineServiceDay().withTrips(aTrip("T1", "2026-12-28T10:00:00Z")).build());

        assertThat(adapter.findAllBetween(new DataSource("renfe", "10"), List.of("C5"), MONDAY, MONDAY)).isEmpty();
    }

    @Test
    void shouldRejectADayThatAnotherTransactionChanged() {
        save(aLineServiceDay().build());
        LineServiceDay first = stored();
        LineServiceDay second = stored();
        first.compact();
        save(first);
        second.synchronizeWith(List.of(aTrip("T1", "2026-12-28T10:00:00Z")));

        assertThatThrownBy(() -> save(second)).isInstanceOf(ConcurrentLineServiceDayUpdateException.class);
    }
}
