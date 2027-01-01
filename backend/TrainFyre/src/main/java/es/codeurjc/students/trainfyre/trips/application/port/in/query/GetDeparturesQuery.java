package es.codeurjc.students.trainfyre.trips.application.port.in.query;

import es.codeurjc.students.trainfyre.common.domain.LineSource;
import org.jmolecules.architecture.cqrs.QueryModel;

import java.time.Instant;
import java.util.Objects;

/** A line, the external id of one of its stops, and the instant from which its trips have to leave. */
@QueryModel
public record GetDeparturesQuery(LineSource line, String stopExternalId, Instant now) {

    public GetDeparturesQuery {
        Objects.requireNonNull(line, "line should not be null");
        Objects.requireNonNull(stopExternalId, "stop external id should not be null");
        Objects.requireNonNull(now, "now should not be null");
    }
}
