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

    public Severity severity() {
        return details.classification().severity();
    }

    /** Whether it disturbs the service of a line. A notice, or an incidence that does not last, disturbs none. */
    public boolean disturbs(LineServiceDayId line) {
        AffectedNetwork network = details.affectedNetwork();

        return details.disturbsTheService()
                && network.provider().equals(line.provider())
                && network.mapExternalId().equals(line.mapExternalId())
                && network.lineExternalIds().contains(line.lineExternalId());
    }

    /** Whether it goes on at some instant of the planned hours of a trip, whatever its line is. */
    public boolean coincidesWith(ServedTrip trip, Instant now) {
        return start().isBefore(trip.arrival()) && endFor(trip, now).isAfter(trip.departure());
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
