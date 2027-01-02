package es.codeurjc.students.trainfyre.trips.application.service;

import es.codeurjc.students.trainfyre.common.domain.LineSource;
import es.codeurjc.students.trainfyre.common.domain.DataSource;
import es.codeurjc.students.trainfyre.trips.application.port.in.GetRunningTripsUseCase;
import es.codeurjc.students.trainfyre.trips.application.port.in.query.GetRunningTripsQuery;
import es.codeurjc.students.trainfyre.trips.application.port.out.TripPort;
import es.codeurjc.students.trainfyre.trips.domain.Sighting;
import es.codeurjc.students.trainfyre.trips.domain.Trip;
import es.codeurjc.students.trainfyre.trips.domain.VehicleStatus;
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

import static es.codeurjc.students.trainfyre.trips.TripTestBuilder.aTrip;
import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class GetRunningTripsServiceTest {

    private static final Instant NOW = Instant.parse("2026-12-28T07:30:00Z");
    private static final Instant FIVE_MINUTES_AGO = Instant.parse("2026-12-28T07:25:00Z");

    @Mock
    private TripPort tripPort;
    private GetRunningTripsUseCase getRunningTripsUseCase;

    @BeforeEach
    void setUp() {
        getRunningTripsUseCase = new GetRunningTripsService(tripPort);
    }

    /** A trip from 35012 to 35001 whose train was seen a minute ago. */
    private static Trip aTripSeen(String externalId, VehicleStatus status, String stop) {
        Trip trip = aTrip(externalId).build();
        trip.apply(new Sighting(NOW.minusSeconds(60), status, stop, null, null));
        return trip;
    }

    @Test
    void shouldReturnInOrderOnlyTheTripsSeenInTheLastFiveMinutesThatAreRunning() {
        Trip first = aTripSeen("T1", VehicleStatus.IN_TRANSIT, "35001");
        Trip arrived = aTripSeen("T2", VehicleStatus.STOPPED, "35001");
        Trip last = aTripSeen("T3", VehicleStatus.STOPPED, "35012");
        when(tripPort.findAllSeenSince(new LineSource(new DataSource("renfe", "10"), "C5"), FIVE_MINUTES_AGO)).thenReturn(List.of(first, arrived, last));

        assertThat(getRunningTripsUseCase.execute(new GetRunningTripsQuery(new LineSource(new DataSource("renfe", "10"), "C5"), NOW))).containsExactly(first, last);
    }

    @Test
    void shouldReadTheTrainsOfALineOnceInTenSecondsAndStopShowingTheOneThatIsNotRunningAnyMore() {
        LineSource line = new LineSource(new DataSource("renfe", "10"), "C5");
        Trip trip = aTripSeen("T1", VehicleStatus.IN_TRANSIT, "35001");
        when(tripPort.findAllSeenSince(eq(line), any())).thenReturn(List.of(trip));
        Instant almostLost = NOW.plusSeconds(235);

        assertThat(getRunningTripsUseCase.execute(new GetRunningTripsQuery(line, almostLost))).containsExactly(trip);
        assertThat(getRunningTripsUseCase.execute(new GetRunningTripsQuery(line, almostLost.plusSeconds(9)))).isEmpty();
        verify(tripPort, times(1)).findAllSeenSince(any(), any());

        getRunningTripsUseCase.execute(new GetRunningTripsQuery(line, almostLost.plusSeconds(10)));
        verify(tripPort, times(2)).findAllSeenSince(any(), any());
    }

    static Stream<Executable> queriesWithoutAValue() {
        return Stream.of(
                () -> new GetRunningTripsQuery(null, NOW),
                () -> new GetRunningTripsQuery(new LineSource(new DataSource("renfe", "10"), "C5"), null));
    }

    @ParameterizedTest
    @MethodSource("queriesWithoutAValue")
    void shouldRejectAQueryWithoutAnyOfItsValues(Executable query) {
        assertThrows(NullPointerException.class, query);
    }
}
