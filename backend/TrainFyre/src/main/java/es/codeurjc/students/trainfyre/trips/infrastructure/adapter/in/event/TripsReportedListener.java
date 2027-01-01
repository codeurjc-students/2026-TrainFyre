package es.codeurjc.students.trainfyre.trips.infrastructure.adapter.in.event;

import es.codeurjc.students.trainfyre.common.domain.DataSource;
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
import es.codeurjc.students.trainfyre.trips.domain.StopForecast;
import es.codeurjc.students.trainfyre.trips.domain.TripUpdate;
import es.codeurjc.students.trainfyre.trips.domain.VehicleStatus;
import lombok.AllArgsConstructor;
import org.jmolecules.architecture.hexagonal.PrimaryAdapter;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

import java.time.Instant;

/**
 * Turns what the ingest module reads of the running trips into the values of this one. It runs in the thread of whoever publishes
 * the event, so a failure reaches the publisher. The statuses are translated by name: both modules must keep the same constants.
 */
@Component
@PrimaryAdapter
@AllArgsConstructor
public class TripsReportedListener {

    private final TrackTripsUseCase trackTripsUseCase;

    @EventListener
    public void onTripsReported(TripsReported event) {
        trackTripsUseCase.execute(new TrackTripsCommand(
                new DataSource(event.provider(), event.mapExternalId()), event.observedAt(), event.reports().stream()
                .map(report -> new ReportedTrip(report.tripExternalId(), toUpdate(report, event.observedAt())))
                .toList()));
    }

    private static TripUpdate toUpdate(TripReport report, Instant observedAt) {
        return switch (report) {
            case TripPosition position -> new Sighting(
                    observedAt, VehicleStatus.valueOf(position.status().name()), position.stopExternalId(),
                    position.location() == null ? null : new GeoPoint(position.location().latitude(), position.location().longitude()),
                    position.platform());
            case TripForecast forecast -> new Forecast(forecast.stops().stream()
                    .map(stop -> new StopForecast(stop.stopExternalId(), stop.arrival(), stop.skipped()))
                    .toList());
            case TripCancelled _ -> new Cancellation();
        };
    }
}
