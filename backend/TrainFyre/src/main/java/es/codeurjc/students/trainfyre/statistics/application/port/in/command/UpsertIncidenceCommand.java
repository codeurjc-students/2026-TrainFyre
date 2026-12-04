package es.codeurjc.students.trainfyre.statistics.application.port.in.command;

import es.codeurjc.students.trainfyre.statistics.domain.AffectedNetwork;
import es.codeurjc.students.trainfyre.statistics.domain.Classification;
import es.codeurjc.students.trainfyre.statistics.domain.Description;
import es.codeurjc.students.trainfyre.statistics.domain.Occurrence;
import org.jmolecules.architecture.cqrs.Command;

import java.util.Objects;

@Command
public record UpsertIncidenceCommand(String externalId, AffectedNetwork affectedNetwork, Occurrence occurrence, Description description, Classification classification) {


    public UpsertIncidenceCommand {

        Objects.requireNonNull(externalId, "external id should not be null");
        Objects.requireNonNull(affectedNetwork, "affected network should not be null");
        Objects.requireNonNull(occurrence, "occurrence should not be null");
        Objects.requireNonNull(description, "description should not be null");
        Objects.requireNonNull(classification, "classification should not be null");

        if(externalId.isBlank()) throw new IllegalArgumentException("external id should not be blank");

    }

}
