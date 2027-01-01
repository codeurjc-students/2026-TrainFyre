package es.codeurjc.students.trainfyre.statistics.domain;

import org.jmolecules.ddd.annotation.ValueObject;

import java.time.Instant;
import java.util.Objects;

/**
 * An incidence and when its provider last reported it, which is only known, and only matters, while nobody has said when it ends.
 *
 * @param lastSeenAt {@code null} if it is not known
 */
@ValueObject
public record ReportedIncidence(IncidenceDetails details, Instant lastSeenAt) {

    public ReportedIncidence {
        Objects.requireNonNull(details, "details should not be null");
    }

    public boolean disturbs(LineServiceDayId line) {
        throw new UnsupportedOperationException();
    }

    public boolean coincidesWith(ServedTrip trip, Instant now) {
        throw new UnsupportedOperationException();
    }

    public Severity severity() {
        return details.classification().severity();
    }

    /**
     * Whether it disturbs a trip: the trip is of one of its lines and they coincide at some instant of the planned hours. A
     * notice does not disturb any trip.
     */
    public boolean affects(LineServiceDayId line, ServedTrip trip, Instant now) {
        return details.disturbsTheService()
                && isIn(line)
                && start().isBefore(trip.arrival())
                && endFor(trip, now).isAfter(trip.departure());
    }

    private boolean isIn(LineServiceDayId line) {
        AffectedNetwork network = details.affectedNetwork();

        return network.provider().equals(line.provider())
                && network.mapExternalId().equals(line.mapExternalId())
                && network.lineExternalIds().contains(line.lineExternalId());
    }

    /**
     * The calculated end of an incidence goes some hours beyond its last report. It is used for the trips that have not left, but
     * for the others it is known that the incidence was not seen any more.
     */
    private Instant endFor(ServedTrip trip, Instant now) {
        Instant end = details.occurrence().endsAt().toInstant();
        boolean hasLeft = !trip.departure().isAfter(now);
        if (!details.occurrence().openEnded() || lastSeenAt == null || !hasLeft || lastSeenAt.isAfter(end)) return end;

        return lastSeenAt.isAfter(start()) ? lastSeenAt : start();
    }

    private Instant start() {
        return details.occurrence().timestamp().toInstant();
    }
}
