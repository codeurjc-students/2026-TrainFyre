package es.codeurjc.students.trainfyre.trips.domain;

import org.jmolecules.ddd.annotation.ValueObject;

import java.time.Duration;
import java.time.Instant;
import java.util.Objects;

/**
 * Where a vehicle was seen. The stop, the coordinates and the platform are {@code null} when the provider does not know them.
 *
 * @param stopExternalId the stop where the vehicle is, the one that it goes to or, if it has departed, the one that it has left
 * @throws NullPointerException if the instant or the status is {@code null}
 */
@ValueObject
public record Sighting(Instant seenAt, VehicleStatus status, String stopExternalId, GeoPoint location, String platform)
        implements TripUpdate {

    private static final Duration MAX_GAP = Duration.ofSeconds(60);

    public Sighting {
        Objects.requireNonNull(seenAt, "seenAt should not be null");
        Objects.requireNonNull(status, "status should not be null");
    }

    public boolean isStopped() {
        return status == VehicleStatus.STOPPED;
    }

    boolean hasDeparted() {
        return status == VehicleStatus.DEPARTED;
    }

    /** Whether it is between two stops, whichever of them the provider names. */
    boolean isInTransit() {
        return status == VehicleStatus.IN_TRANSIT || hasDeparted();
    }

    /** The same one, of a vehicle that is known to be stopped. */
    Sighting stopped() {
        return new Sighting(seenAt, VehicleStatus.STOPPED, stopExternalId, location, platform);
    }

    /** Whether both are of a vehicle in the same place, going to the same stop or there. It is not known without coordinates. */
    boolean isStillAsIn(Sighting other) {
        return location != null && location.equals(other.location) && Objects.equals(stopExternalId, other.stopExternalId)
                && isInTransit() == other.isInTransit();
    }

    /** Whether the vehicle is known to be in another place. */
    boolean hasMovedFrom(Sighting other) {
        return location != null && other.location != null && !location.equals(other.location);
    }

    /** Whether it comes so soon after another that what changed between them happened now. */
    public boolean isRightAfter(Sighting other) {
        return Duration.between(other.seenAt, seenAt).compareTo(MAX_GAP) <= 0;
    }
}
