package es.codeurjc.students.trainfyre.statistics.infrastructure.adapter.in.event;

import es.codeurjc.students.trainfyre.statistics.application.port.in.SynchronizeLineServiceDayUseCase;
import es.codeurjc.students.trainfyre.statistics.application.port.in.command.SynchronizeLineServiceDayCommand;
import es.codeurjc.students.trainfyre.statistics.domain.LineServiceDayId;
import es.codeurjc.students.trainfyre.statistics.domain.FinalDelay;
import es.codeurjc.students.trainfyre.statistics.domain.ServedTrip;
import es.codeurjc.students.trainfyre.trips.domain.event.LineServiceDaySynchronized;
import es.codeurjc.students.trainfyre.trips.domain.event.TripSummary;
import lombok.AllArgsConstructor;
import org.jmolecules.architecture.hexagonal.PrimaryAdapter;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

/**
 * Stores the trips that the trips module publishes for each line and day. It runs in the thread of whoever publishes the event,
 * so a failure reaches the publisher.
 */
@Component
@PrimaryAdapter
@AllArgsConstructor
public class LineServiceDaySynchronizedListener {

    private final SynchronizeLineServiceDayUseCase synchronizeLineServiceDayUseCase;

    @EventListener
    public void onLineServiceDaySynchronized(LineServiceDaySynchronized event) {
        synchronizeLineServiceDayUseCase.execute(new SynchronizeLineServiceDayCommand(
                new LineServiceDayId(event.provider(), event.mapExternalId(), event.lineExternalId(), event.serviceDate()),
                event.trips().stream().map(LineServiceDaySynchronizedListener::toServedTrip).toList()));
    }

    private static ServedTrip toServedTrip(TripSummary trip) {
        FinalDelay finalDelay = trip.finalDelay() == null
                ? null : new FinalDelay(trip.finalDelay().delay(), trip.finalDelay().isForecast());

        return ServedTrip.of(
                trip.tripExternalId(), trip.departure(), trip.arrival(), trip.cancelled(), trip.skippedCalls(), finalDelay);
    }
}
