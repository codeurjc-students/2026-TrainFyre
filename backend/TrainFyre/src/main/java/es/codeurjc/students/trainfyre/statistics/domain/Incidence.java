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
 * data provider, also the {@code externalId} that provider gives it. The lines it affects are referenced
 * by external ids, not by entities of the network module. The {@code version} lets the persistence detect that two
 * transactions changed the same incidence: it is {@code null} until the incidence has been saved. The
 * {@code revision} counts its real changes, the ones worth telling to a rider: it starts at 0 and does not grow when
 * the only thing that moves is the end this application calculates for an incidence without a known one.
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
    private AffectedNetwork affectedNetwork;
    private Occurrence occurrence;
    private Description description;
    private Classification classification;
    /** The id the data provider gives the incidence; {@code null} when it was not created from a provider. */
    private final String externalId;
    private boolean dismissed;

    private Incidence(UUID id, Long version, long revision, boolean dismissed, IncidenceDetails details) {
        this.id = id;
        this.version = version;
        this.revision = revision;
        this.dismissed = dismissed;
        this.externalId = details.externalId();
        this.affectedNetwork = details.affectedNetwork();
        this.occurrence = details.occurrence();
        this.description = details.description();
        this.classification = details.classification();
    }

    public static Incidence createIncidence(AffectedNetwork affectedNetwork, Occurrence occurrence, Description description, Classification classification){
        return createIncidence(null, affectedNetwork, occurrence, description, classification);
    }

    /**
     * @param externalId the id of the incidence in the data provider of the affected network, or {@code null}
     * @throws IllegalArgumentException if {@code externalId} is blank or any other value is not valid
     */
    public static Incidence createIncidence(String externalId, AffectedNetwork affectedNetwork, Occurrence occurrence, Description description, Classification classification){

        requireTextIfPresent(externalId);
        if (affectedNetwork == null) throw new IllegalArgumentException("affected network should not be null");
        if (occurrence == null) throw new IllegalArgumentException("occurrence should not be null");
        if (description == null) throw new IllegalArgumentException("description should not be null");
        if (classification == null) throw new IllegalArgumentException("classification should not be null");

        UUID id = UUID.randomUUID();

        return new Incidence(id, null, 0L, false, new IncidenceDetails(affectedNetwork, occurrence, description, classification, externalId));

    }

    public static Incidence createIncidence(IncidenceDetails details) {
        throw new UnsupportedOperationException();
    }

    public void changeDetails(IncidenceDetails newDetails) {
        throw new UnsupportedOperationException();
    }

    /**
     * Rebuilds an incidence from its stored state, keeping its id, version, revision and dismissal instead of generating them.
     *
     * @throws NullPointerException if any argument is {@code null}
     * @throws IllegalArgumentException if the external id of the details is blank
     */
    public static Incidence reconstitute(UUID id, Long version, long revision, boolean dismissed, IncidenceDetails details) {
        Objects.requireNonNull(id, "id should not be null");
        Objects.requireNonNull(version, "version should not be null");
        Objects.requireNonNull(details, "details should not be null");
        requireTextIfPresent(details.externalId());

        return new Incidence(id, version, revision, dismissed, details);
    }

    public void changeAffectedNetwork(AffectedNetwork newAffectedNetwork) {
        if (newAffectedNetwork == null) throw new IllegalArgumentException("affected network should not be null");
        change(newAffectedNetwork, occurrence, description, classification);
    }

    /**
     * @throws IllegalArgumentException if the occurrence is {@code null}
     */
    public void changeOccurrence(Occurrence newOccurrence) {
        if (newOccurrence == null) throw new IllegalArgumentException("occurrence should not be null");
        change(affectedNetwork, newOccurrence, description, classification);
    }

    public void changeDescription(Description newDescription){
        if (newDescription == null) throw new IllegalArgumentException("description should not be null");
        change(affectedNetwork, occurrence, newDescription, classification);
    }

    /**
     * @throws IllegalArgumentException if the classification is {@code null}
     */
    public void changeClassification(Classification newClassification) {
        if (newClassification == null) throw new IllegalArgumentException("classification should not be null");
        change(affectedNetwork, occurrence, description, newClassification);
    }

    /**
     * Changes the four parts at once, which counts as a single change. If it throws, the incidence is left as it was.
     *
     * @throws NullPointerException if any part is {@code null}
     */
    public void changeDetails(AffectedNetwork newAffectedNetwork, Occurrence newOccurrence, Description newDescription, Classification newClassification) {
        Objects.requireNonNull(newAffectedNetwork, "affected network should not be null");
        Objects.requireNonNull(newOccurrence, "occurrence should not be null");
        Objects.requireNonNull(newDescription, "description should not be null");
        Objects.requireNonNull(newClassification, "classification should not be null");

        change(newAffectedNetwork, newOccurrence, newDescription, newClassification);
    }

    private void change(AffectedNetwork newAffectedNetwork, Occurrence newOccurrence, Description newDescription, Classification newClassification) {
        boolean sameForARider = newAffectedNetwork.equals(affectedNetwork) && newOccurrence.forecastsTheSameAs(occurrence)
                && newDescription.equals(description) && newClassification.equals(classification);
        if (!sameForARider) revision++;

        this.affectedNetwork = newAffectedNetwork;
        this.occurrence = newOccurrence;
        this.description = newDescription;
        this.classification = newClassification;
    }

    public boolean hasDisturbedTheServiceBefore(Instant instant) {
        return getIncidenceDetails().disturbsTheService() && occurrence.timestamp().toInstant().isBefore(instant);
    }

    /**
     * Ends it at an instant, and forgets any later end.
     *
     * @return whether it had not ended before
     */
    public boolean endAt(Instant end) {
        if (!occurrence.endsAt().toInstant().isAfter(end)) return false;
        changeOccurrence(occurrence.endingAt(end));
        return true;
    }

    /**
     * Hides an incidence of a provider for good. It is not a change worth telling to a rider.
     *
     * @throws IllegalStateException if it has no external id: nobody reports it again, so it can just be deleted
     */
    public void dismiss() {
        if (externalId == null) throw new IllegalStateException("only an incidence of a provider can be dismissed");
        this.dismissed = true;
    }

    /**
     * The version this incidence has once its creation or its last change is saved: the persistence starts at 0 and
     * adds one with each saved change.
     */
    public long versionOnceSaved() {
        return version == null ? 0L : version + 1;
    }

    public IncidenceDetails getIncidenceDetails(){
        return new IncidenceDetails(affectedNetwork, occurrence, description, classification, externalId);
    }

    private static void requireTextIfPresent(String externalId) {
        if (externalId != null && externalId.isBlank()) throw new IllegalArgumentException("external id should not be blank");
    }
}
