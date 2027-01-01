package es.codeurjc.students.trainfyre.statistics.domain;

import es.codeurjc.students.trainfyre.common.domain.Occurrence;

import org.jmolecules.ddd.annotation.ValueObject;

import java.util.Objects;

/**
 * What an incidence says about itself without its id, as the lookup by id returns it.
 */
@ValueObject
public record IncidenceDetails(AffectedNetwork affectedNetwork, Occurrence occurrence, Description description, Classification classification, String externalId) {

    public IncidenceDetails{
        Objects.requireNonNull(affectedNetwork, "affected network should not be null");
        Objects.requireNonNull(occurrence, "occurrence should not be null");
        Objects.requireNonNull(description, "description should not be null");
        Objects.requireNonNull(classification, "classification should not be null");
    }

    /** Whether a rider would read the same in both: the end that this application calculates does not count. */
    public boolean saysTheSameToARiderAs(IncidenceDetails other) {
        throw new UnsupportedOperationException();
    }

    public IncidenceDetails withOccurrence(Occurrence otherOccurrence) {
        throw new UnsupportedOperationException();
    }

    public IncidenceDetails withExternalId(String otherExternalId) {
        throw new UnsupportedOperationException();
    }

    /** Whether it lasts and is not only a notice, which can apply to several days without affecting any train. */
    public boolean disturbsTheService() {
        return !occurrence.isInstantaneous() && classification.severity() != Severity.INFORMATIONAL;
    }
}
