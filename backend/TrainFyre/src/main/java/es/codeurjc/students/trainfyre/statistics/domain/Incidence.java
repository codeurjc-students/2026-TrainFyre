package es.codeurjc.students.trainfyre.statistics.domain;

import es.codeurjc.students.trainfyre.common.domain.Occurrence;
import lombok.Getter;
import org.jmolecules.ddd.annotation.AggregateRoot;
import org.jmolecules.ddd.annotation.Identity;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

/**
 * An event that disturbs the service of some lines of a map. It has its own id and, when it comes from a
 * data provider, its {@link IncidenceDetails} also have the external id that provider gives it, which never changes.
 * The {@code version} lets the persistence detect that two transactions changed the same incidence: it is {@code null}
 * until the incidence has been saved. The {@code revision} counts its real changes, the ones worth telling to a rider: it
 * starts at 0 and does not grow when the only thing that moves is the end this application calculates for an incidence
 * without a known one.
 * <p>
 * An administrator can dismiss an incidence of a provider. It is kept, although nobody sees it any more, so the next
 * reports of its provider do not create it again.
 */
@AggregateRoot
@Getter
public class Incidence {

    @Identity
    private final UUID id;
    /** The optimistic locking token of the persistence: {@code null} until the incidence has been saved. */
    private final Long version;
    /** The number of real changes since it was created. */
    private long revision;
    private IncidenceDetails incidenceDetails;
    private boolean dismissed;

    private Incidence(UUID id, Long version, long revision, boolean dismissed, IncidenceDetails details) {
        this.id = id;
        this.version = version;
        this.revision = revision;
        this.dismissed = dismissed;
        this.incidenceDetails = Objects.requireNonNull(details, "details should not be null");
    }

    /**
     * @throws NullPointerException if the details are {@code null}
     */
    public static Incidence createIncidence(IncidenceDetails details) {
        return new Incidence(UUID.randomUUID(), null, 0L, false, details);
    }

    /**
     * Rebuilds an incidence from its stored state, keeping its id, version, revision and dismissal instead of generating them.
     *
     * @throws NullPointerException if any argument is {@code null}
     */
    public static Incidence reconstitute(UUID id, Long version, long revision, boolean dismissed, IncidenceDetails details) {
        Objects.requireNonNull(id, "id should not be null");
        Objects.requireNonNull(version, "version should not be null");

        return new Incidence(id, version, revision, dismissed, details);
    }

    public AffectedNetwork getAffectedNetwork() {
        return incidenceDetails.affectedNetwork();
    }

    public Occurrence getOccurrence() {
        return incidenceDetails.occurrence();
    }

    public Description getDescription() {
        return incidenceDetails.description();
    }

    public Classification getClassification() {
        return incidenceDetails.classification();
    }

    /** The id the data provider gives the incidence; {@code null} when it was not created from a provider. */
    public String getExternalId() {
        return incidenceDetails.externalId();
    }

    /**
     * Changes everything that it says at once. It is a single real change, or none if a rider would read the same.
     *
     * @throws NullPointerException if the details are {@code null}
     * @throws IllegalArgumentException if they have another external id, because they would be of another incidence
     */
    public void changeDetails(IncidenceDetails newDetails) {
        Objects.requireNonNull(newDetails, "details should not be null");
        if (!Objects.equals(newDetails.externalId(), getExternalId())) {
            throw new IllegalArgumentException("the external id of an incidence should not change");
        }

        if (!newDetails.saysTheSameToARiderAs(incidenceDetails)) revision++;
        this.incidenceDetails = newDetails;
    }

    public boolean hasDisturbedTheServiceBefore(Instant instant) {
        return incidenceDetails.disturbsTheService() && getOccurrence().timestamp().toInstant().isBefore(instant);
    }

    /**
     * Ends it at an instant, and forgets any later end.
     *
     * @return whether it had not ended before
     */
    public boolean endAt(Instant end) {
        if (!getOccurrence().endsAt().toInstant().isAfter(end)) return false;

        changeDetails(incidenceDetails.withOccurrence(getOccurrence().endingAt(end)));
        return true;
    }

    /**
     * Hides an incidence of a provider for good. It is not a change worth telling to a rider.
     *
     * @throws IllegalStateException if it has no external id: nobody reports it again, so it can just be deleted
     */
    public void dismiss() {
        if (getExternalId() == null) throw new IllegalStateException("only an incidence of a provider can be dismissed");
        this.dismissed = true;
    }

    /**
     * The version this incidence has once its creation or its last change is saved: the persistence starts at 0 and
     * adds one with each saved change.
     */
    public long versionOnceSaved() {
        return version == null ? 0L : version + 1;
    }
}
