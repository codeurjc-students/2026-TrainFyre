package es.codeurjc.students.trainfyre.trips.infrastructure.adapter.in.event;

import es.codeurjc.students.trainfyre.common.domain.LineSource;
import es.codeurjc.students.trainfyre.common.domain.DataSource;
import es.codeurjc.students.trainfyre.ingest.domain.ScheduledTrip;
import es.codeurjc.students.trainfyre.ingest.domain.TimetableReported;
import es.codeurjc.students.trainfyre.trips.application.port.in.SynchronizeTripsCommand;
import es.codeurjc.students.trainfyre.trips.application.port.in.SynchronizeTripsUseCase;
import es.codeurjc.students.trainfyre.trips.domain.LineDay;
import es.codeurjc.students.trainfyre.trips.domain.PlannedCall;
import es.codeurjc.students.trainfyre.trips.domain.Trip;
import lombok.AllArgsConstructor;
import org.jmolecules.architecture.hexagonal.PrimaryAdapter;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

/**
 * Turns every timetable reported by the ingest module into the trips of this one. It runs in the thread of whoever publishes
 * the event, so a failure reaches the publisher.
 */
@Component
@PrimaryAdapter
@AllArgsConstructor
public class TimetableReportedListener {

    private final SynchronizeTripsUseCase synchronizeTripsUseCase;

    @EventListener
    public void onTimetableReported(TimetableReported event) {
        LineDay lineDay = new LineDay(new LineSource(new DataSource(event.provider(), event.mapExternalId()), event.lineExternalId()), event.serviceDate());

        synchronizeTripsUseCase.execute(new SynchronizeTripsCommand(
                lineDay, event.timezone(), event.importedAt(),
                event.trips().stream().map(trip -> toTrip(lineDay, trip, event.detailKept())).toList()));
    }

    private static Trip toTrip(LineDay lineDay, ScheduledTrip trip, boolean detailKept) {
        return Trip.plan(lineDay, trip.externalId(), trip.headsign(), trip.calls().stream()
                .map(call -> new PlannedCall(call.stopExternalId(), call.arrival(), call.departure()))
                .toList(), detailKept);
    }
}
