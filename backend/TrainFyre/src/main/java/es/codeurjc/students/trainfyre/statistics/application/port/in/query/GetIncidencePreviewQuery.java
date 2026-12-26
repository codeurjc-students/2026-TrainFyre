package es.codeurjc.students.trainfyre.statistics.application.port.in.query;

import org.jmolecules.architecture.cqrs.QueryModel;

import java.util.Objects;
import java.util.UUID;

@QueryModel
public record GetIncidencePreviewQuery(UUID id) {

    public GetIncidencePreviewQuery {
        Objects.requireNonNull(id, "id should not be null");
    }
}
