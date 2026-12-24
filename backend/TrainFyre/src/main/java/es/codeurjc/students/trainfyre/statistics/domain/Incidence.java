package es.codeurjc.students.trainfyre.statistics.domain;

import es.codeurjc.students.trainfyre.common.domain.Occurrence;

import lombok.Getter;
import org.jmolecules.ddd.annotation.AggregateRoot;
import org.jmolecules.ddd.annotation.Identity;

import java.util.Objects;
import java.util.UUID;

/**
 * An event that disturbs the service of some lines of a map. It has its own id and, when it comes from a
 * data provider, also the {@code externalId} that provider gives it. The lines it affects are referenced
 * by external ids, not by entities of the network module. An {@code INFORMATIONAL} incidence is
 * instantaneous: its duration must be zero. The {@code version} lets the persistence detect that two
 * transactions changed the same incidence: it is {@code null} until the incidence has been saved. The
 * {@code revision} counts its real changes, the ones worth telling to a rider: it starts at 0 and does not grow when
 * the only thing that moves is the end this application calculates for an incidence without a known one.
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

    private Incidence(UUID id, Long version, long revision, IncidenceDetails details) {
        this.id = id;
        this.version = version;
        this.revision = revision;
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
        ensureInformationalIncidenceIsInstantaneous(classification, occurrence);

        UUID id = UUID.randomUUID();

        return new Incidence(id, null, 0L, new IncidenceDetails(affectedNetwork, occurrence, description, classification, externalId));

    }

    /**
     * Rebuilds an incidence from its stored state, keeping its id, version and revision instead of generating them.
     *
     * @throws NullPointerException if any argument is {@code null}
     * @throws IllegalArgumentException if the external id of the details is blank or an informational incidence has a duration
     */
    public static Incidence reconstitute(UUID id, Long version, long revision, IncidenceDetails details) {
        Objects.requireNonNull(id, "id should not be null");
        Objects.requireNonNull(version, "version should not be null");
        Objects.requireNonNull(details, "details should not be null");
        requireTextIfPresent(details.externalId());
        ensureInformationalIncidenceIsInstantaneous(details.classification(), details.occurrence());

        return new Incidence(id, version, revision, details);
    }

    public void changeAffectedNetwork(AffectedNetwork newAffectedNetwork) {
        if (newAffectedNetwork == null) throw new IllegalArgumentException("affected network should not be null");
        change(newAffectedNetwork, occurrence, description, classification);
    }

    /**
     * @throws IllegalArgumentException if the occurrence is {@code null} or gives a duration to an informational incidence
     */
    public void changeOccurrence(Occurrence newOccurrence) {
        if (newOccurrence == null) throw new IllegalArgumentException("occurrence should not be null");
        ensureInformationalIncidenceIsInstantaneous(classification, newOccurrence);
        change(affectedNetwork, newOccurrence, description, classification);
    }

    public void changeDescription(Description newDescription){
        if (newDescription == null) throw new IllegalArgumentException("description should not be null");
        change(affectedNetwork, occurrence, newDescription, classification);
    }

    /**
     * @throws IllegalArgumentException if the classification is {@code null} or makes informational an incidence that has a duration
     */
    public void changeClassification(Classification newClassification) {
        if (newClassification == null) throw new IllegalArgumentException("classification should not be null");
        ensureInformationalIncidenceIsInstantaneous(newClassification, this.occurrence);
        change(affectedNetwork, occurrence, description, newClassification);
    }

    /**
     * Changes the four parts at once and checks the informational rule against the new occurrence and
     * classification together, so it can switch an incidence between informational and lasting, which the
     * separate change methods cannot do. If it throws, the incidence is left as it was.
     *
     * @throws NullPointerException if any part is {@code null}
     * @throws IllegalArgumentException if the classification is informational and the occurrence has a duration
     */
    public void changeDetails(AffectedNetwork newAffectedNetwork, Occurrence newOccurrence, Description newDescription, Classification newClassification) {
        Objects.requireNonNull(newAffectedNetwork, "affected network should not be null");
        Objects.requireNonNull(newOccurrence, "occurrence should not be null");
        Objects.requireNonNull(newDescription, "description should not be null");
        Objects.requireNonNull(newClassification, "classification should not be null");
        ensureInformationalIncidenceIsInstantaneous(newClassification, newOccurrence);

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

    private static void ensureInformationalIncidenceIsInstantaneous(Classification classification, Occurrence occurrence){
        if(classification.severity().equals(Severity.INFORMATIONAL) && !occurrence.isInstantaneous()) throw new IllegalArgumentException("an informational incidence must have Duration.ZERO");
    }
}
