package es.codeurjc.students.trainfyre.trips.infrastructure.adapter.in.web.response;

import es.codeurjc.students.trainfyre.trips.domain.GeoPoint;
import es.codeurjc.students.trainfyre.trips.domain.PlannedCall;
import es.codeurjc.students.trainfyre.trips.domain.Sighting;
import es.codeurjc.students.trainfyre.trips.domain.Trip;
import es.codeurjc.students.trainfyre.trips.domain.VehicleStatus;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

/**
 * A trip that is running and where its vehicle was seen. What is not known is {@code null}.
 *
 * @param stopExternalIds all its stops, in order
 * @param currentStop the position in {@code stopExternalIds} of the stop where the vehicle is, or that it goes to
 * @param delaySeconds negative if it is early
 */
public record RunningTripResponse(
        String tripExternalId, List<String> stopExternalIds, Integer currentStop, Status status,
        Double latitude, Double longitude, String platform, Long delaySeconds, Instant seenAt) {

    /** What the vehicle does with its current stop, so a vehicle that has left one is in transit to the next one. */
    public enum Status {
        ARRIVING, STOPPED, IN_TRANSIT;

        private static Status from(VehicleStatus status) {
            return switch (status) {
                case ARRIVING -> ARRIVING;
                case STOPPED -> STOPPED;
                case DEPARTED, IN_TRANSIT -> IN_TRANSIT;
            };
        }
    }

    public static RunningTripResponse from(Trip trip, Instant now) {
        Sighting last = trip.getProgress().lastSighting();
        Optional<GeoPoint> location = Optional.ofNullable(last.location());

        return new RunningTripResponse(
                trip.getId().tripExternalId(), trip.plannedCalls().stream().map(PlannedCall::stopExternalId).toList(),
                trip.currentStop().orElse(null), Status.from(last.status()),
                location.map(GeoPoint::latitude).orElse(null), location.map(GeoPoint::longitude).orElse(null), last.platform(),
                trip.liveDelay(now).map(live -> live.delay().toSeconds()).orElse(null), last.seenAt());
    }
}
