package es.codeurjc.students.trainfyre.statistics.domain;

import es.codeurjc.students.trainfyre.common.domain.Occurrence;
import org.jmolecules.ddd.annotation.ValueObject;

import java.util.Objects;

/**
 * What an incidence says about itself, without its own id. The lines it affects are referenced by external ids, not by
 * entities of the network module.
 *
 * @param externalId the id that its data provider gives it, or {@code null} if it does not come from one
 * @throws NullPointerException if any value but the external id is {@code null}
 * @throws IllegalArgumentException if the external id is blank
 */
@ValueObject
public record IncidenceDetails(AffectedNetwork affectedNetwork, Occurrence occurrence, Description description, Classification classification, String externalId) {

    public IncidenceDetails{
        Objects.requireNonNull(affectedNetwork, "affected network should not be null");
        Objects.requireNonNull(occurrence, "occurrence should not be null");
        Objects.requireNonNull(description, "description should not be null");
        Objects.requireNonNull(classification, "classification should not be null");
        if (externalId != null && externalId.isBlank()) throw new IllegalArgumentException("external id should not be blank");
    }

    /** Whether a rider would read the same in both: the end that this application calculates does not count. */
    public boolean saysTheSameToARiderAs(IncidenceDetails other) {
        return affectedNetwork.equals(other.affectedNetwork) && occurrence.forecastsTheSameAs(other.occurrence)
                && description.equals(other.description) && classification.equals(other.classification);
    }

    public IncidenceDetails withOccurrence(Occurrence otherOccurrence) {
        return new IncidenceDetails(affectedNetwork, otherOccurrence, description, classification, externalId);
    }

    public IncidenceDetails withExternalId(String otherExternalId) {
        return new IncidenceDetails(affectedNetwork, occurrence, description, classification, otherExternalId);
    }

    /** Whether it lasts and is not only a notice, which can apply to several days without affecting any train. */
    public boolean disturbsTheService() {
        return !occurrence.isInstantaneous() && classification.severity() != Severity.INFORMATIONAL;
    }
}
