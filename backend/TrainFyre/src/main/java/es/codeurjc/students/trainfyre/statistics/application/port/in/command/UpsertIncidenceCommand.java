package es.codeurjc.students.trainfyre.statistics.application.port.in.command;

import es.codeurjc.students.trainfyre.common.domain.Occurrence;
import es.codeurjc.students.trainfyre.statistics.domain.AffectedNetwork;
import es.codeurjc.students.trainfyre.statistics.domain.Classification;
import es.codeurjc.students.trainfyre.statistics.domain.Description;
import org.jmolecules.architecture.cqrs.Command;

import java.util.Objects;

/**
 * The whole state of an incidence that a data provider reports. Together with the provider of the affected
 * network, the external id says which incidence it is: if it already exists it takes this state, otherwise it
 * is created. Unlike {@link CreateIncidenceCommand}, the external id is required.
 *
 * @throws NullPointerException if any argument is {@code null}
 * @throws IllegalArgumentException if {@code externalId} is blank
 */
@Command
public record UpsertIncidenceCommand(String externalId, AffectedNetwork affectedNetwork, Occurrence occurrence, Description description, Classification classification) {

    public UpsertIncidenceCommand {
        Objects.requireNonNull(externalId, "external id should not be null");
        Objects.requireNonNull(affectedNetwork, "affected network should not be null");
        Objects.requireNonNull(occurrence, "occurrence should not be null");
        Objects.requireNonNull(description, "description should not be null");
        Objects.requireNonNull(classification, "classification should not be null");
        if (externalId.isBlank()) throw new IllegalArgumentException("external id should not be blank");
    }

    public UpsertIncidenceCommand withExternalId(String otherExternalId) {
        return new UpsertIncidenceCommand(otherExternalId, affectedNetwork, occurrence, description, classification);
    }
}
