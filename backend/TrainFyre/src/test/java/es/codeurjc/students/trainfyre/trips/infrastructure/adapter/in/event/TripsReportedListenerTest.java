package es.codeurjc.students.trainfyre.trips.infrastructure.adapter.in.event;

import es.codeurjc.students.trainfyre.common.domain.DataSource;
import es.codeurjc.students.trainfyre.ingest.domain.StopForecast;
import es.codeurjc.students.trainfyre.ingest.domain.TripCancelled;
import es.codeurjc.students.trainfyre.ingest.domain.TripForecast;
import es.codeurjc.students.trainfyre.ingest.domain.TripPosition;
import es.codeurjc.students.trainfyre.ingest.domain.TripReport;
import es.codeurjc.students.trainfyre.ingest.domain.TripsReported;
import es.codeurjc.students.trainfyre.trips.application.port.in.ReportedTrip;
import es.codeurjc.students.trainfyre.trips.application.port.in.TrackTripsCommand;
import es.codeurjc.students.trainfyre.trips.application.port.in.TrackTripsUseCase;
import es.codeurjc.students.trainfyre.trips.domain.Cancellation;
import es.codeurjc.students.trainfyre.trips.domain.Forecast;
import es.codeurjc.students.trainfyre.trips.domain.GeoPoint;
import es.codeurjc.students.trainfyre.trips.domain.Sighting;
import es.codeurjc.students.trainfyre.trips.domain.TripUpdate;
import es.codeurjc.students.trainfyre.trips.domain.VehicleStatus;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import java.time.Instant;
import java.util.List;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class TripsReportedListenerTest {

    private static final Instant NOW = Instant.parse("2026-12-28T07:30:00Z");

    private final TrackTripsUseCase useCase = mock(TrackTripsUseCase.class);
    private final TripsReportedListener listener = new TripsReportedListener(useCase);

    static Stream<Arguments> reports() {
        return Stream.of(
                Arguments.of(
                        new TripPosition("T1", es.codeurjc.students.trainfyre.ingest.domain.VehicleStatus.ARRIVING, "35001",
                                new es.codeurjc.students.trainfyre.ingest.domain.GeoPoint(40.25, -3.75), "8"),
                        new Sighting(NOW, VehicleStatus.ARRIVING, "35001", new GeoPoint(40.25, -3.75), "8")),
                Arguments.of(
                        new TripPosition("T1", es.codeurjc.students.trainfyre.ingest.domain.VehicleStatus.STOPPED, null, null, null),
                        new Sighting(NOW, VehicleStatus.STOPPED, null, null, null)),
                Arguments.of(
                        new TripForecast("T1", List.of(new StopForecast("35001", NOW, false), new StopForecast("35002", null, true))),
                        new Forecast(List.of(
                                new es.codeurjc.students.trainfyre.trips.domain.StopForecast("35001", NOW, false),
                                new es.codeurjc.students.trainfyre.trips.domain.StopForecast("35002", null, true)))),
                Arguments.of(new TripCancelled("T1"), new Cancellation()));
    }

    @ParameterizedTest
    @MethodSource("reports")
    void shouldTranslateWhatTheProviderSaysOfEachTrip(TripReport report, TripUpdate update) {
        listener.onTripsReported(new TripsReported("renfe", "10", NOW, List.of(report)));

        verify(useCase).execute(new TrackTripsCommand(new DataSource("renfe", "10"), NOW, List.of(new ReportedTrip("T1", update))));
    }

    @Test
    void shouldLetThePublisherKnowThatItFailed() {
        IllegalStateException failure = new IllegalStateException("the database is down");
        TripsReported report = new TripsReported("renfe", "10", NOW, List.of(new TripCancelled("T1")));
        when(useCase.execute(any())).thenThrow(failure);

        assertThatThrownBy(() -> listener.onTripsReported(report)).isSameAs(failure);
    }
}
