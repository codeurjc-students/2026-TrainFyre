package es.codeurjc.students.trainfyre.trips.application.service;

import es.codeurjc.students.trainfyre.common.domain.LineSource;
import es.codeurjc.students.trainfyre.common.domain.DataSource;
import es.codeurjc.students.trainfyre.trips.application.port.in.GetDeparturesUseCase;
import es.codeurjc.students.trainfyre.trips.application.port.in.query.GetDeparturesQuery;
import es.codeurjc.students.trainfyre.trips.application.port.out.TripPort;
import es.codeurjc.students.trainfyre.trips.domain.LineDay;
import es.codeurjc.students.trainfyre.trips.domain.Trip;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.api.function.Executable;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;
import java.util.List;
import java.util.stream.Stream;

import static es.codeurjc.students.trainfyre.trips.TripTestBuilder.MONDAY;
import static es.codeurjc.students.trainfyre.trips.TripTestBuilder.aTrip;
import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class GetDeparturesServiceTest {

    private static final Instant NOW = Instant.parse("2026-12-28T07:00:00Z");
    private static final Instant A_DAY_AGO = Instant.parse("2026-12-27T07:00:00Z");
    private static final LineDay TOMORROW = new LineDay(new LineSource(new DataSource("renfe", "10"), "C5"), MONDAY.plusDays(1));

    @Mock
    private TripPort tripPort;
    private GetDeparturesUseCase getDeparturesUseCase;

    private final Trip today = aTrip("today").departingAt("2026-12-28T07:10:00Z").build();
    private final Trip tomorrow = aTrip("tomorrow").on(TOMORROW).departingAt("2026-12-29T07:10:00Z").build();

    @BeforeEach
    void setUp() {
        getDeparturesUseCase = new GetDeparturesService(tripPort);
    }

    private List<String> departures() {
        return departuresAt("35012", NOW);
    }

    private List<String> departuresAt(String stop, Instant now) {
        return getDeparturesUseCase.execute(new GetDeparturesQuery(new LineSource(new DataSource("renfe", "10"), "C5"), stop, now)).stream()
                .map(departure -> departure.trip().tripExternalId())
                .toList();
    }

    @Test
    void shouldReturnTheNextDeparturesOfTheTripsThatMayBeOnTheirWayAndTheLaterOnes() {
        when(tripPort.findAllDepartingSince(new LineSource(new DataSource("renfe", "10"), "C5"), A_DAY_AGO)).thenReturn(List.of(today, tomorrow));
        when(tripPort.hasServiceBegun(new DataSource("renfe", "10"), MONDAY, NOW)).thenReturn(true);
        when(tripPort.hasServiceBegun(new DataSource("renfe", "10"), MONDAY.plusDays(1), NOW)).thenReturn(true);

        assertThat(departures()).containsExactly("today", "tomorrow");
    }

    @Test
    void shouldNotReturnTheOnesOfADayWhenTheTimetableOfNowIsNotKnown() {
        when(tripPort.findAllDepartingSince(new LineSource(new DataSource("renfe", "10"), "C5"), A_DAY_AGO)).thenReturn(List.of(tomorrow));
        when(tripPort.hasServiceBegun(new DataSource("renfe", "10"), MONDAY.plusDays(1), NOW)).thenReturn(false);

        assertThat(departures()).isEmpty();
    }

    @Test
    void shouldReadTheTripsOfALineOnceForTheRidersOfAllItsStopsDuringTenSeconds() {
        LineSource line = new LineSource(new DataSource("renfe", "10"), "C5");
        when(tripPort.findAllDepartingSince(eq(line), any())).thenReturn(List.of(today));
        when(tripPort.hasServiceBegun(eq(line.map()), eq(MONDAY), any())).thenReturn(true);

        assertThat(departuresAt("35012", NOW)).containsExactly("today");
        assertThat(departuresAt("another stop", NOW.plusSeconds(5))).isEmpty();
        assertThat(departuresAt("35012", NOW.plusSeconds(9))).containsExactly("today");
        verify(tripPort, times(1)).findAllDepartingSince(any(), any());
        verify(tripPort, times(1)).hasServiceBegun(any(), any(), any());

        departuresAt("35012", NOW.plusSeconds(10));
        verify(tripPort, times(2)).findAllDepartingSince(any(), any());
    }

    @Test
    void shouldNotShowADepartureThatLeftWhileTheTripsWereRemembered() {
        Trip leaving = aTrip("leaving").departingAt("2026-12-28T07:00:05Z").build();
        when(tripPort.findAllDepartingSince(any(), any())).thenReturn(List.of(leaving));
        when(tripPort.hasServiceBegun(any(), any(), any())).thenReturn(true);

        assertThat(departuresAt("35012", NOW)).containsExactly("leaving");
        assertThat(departuresAt("35012", NOW.plusSeconds(9))).isEmpty();
    }

    static Stream<Executable> queriesWithoutAValue() {
        return Stream.of(
                () -> new GetDeparturesQuery(null, "35012", NOW),
                () -> new GetDeparturesQuery(new LineSource(new DataSource("renfe", "10"), "C5"), null, NOW),
                () -> new GetDeparturesQuery(new LineSource(new DataSource("renfe", "10"), "C5"), "35012", null));
    }

    @ParameterizedTest
    @MethodSource("queriesWithoutAValue")
    void shouldRejectAQueryWithoutAnyOfItsValues(Executable query) {
        assertThrows(NullPointerException.class, query);
    }
}
