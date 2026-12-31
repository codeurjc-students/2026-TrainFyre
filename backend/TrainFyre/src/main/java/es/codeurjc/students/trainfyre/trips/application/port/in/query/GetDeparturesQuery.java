package es.codeurjc.students.trainfyre.trips.application.port.in.query;

import org.jmolecules.architecture.cqrs.QueryModel;

import java.time.Instant;
import java.util.Objects;

/** A line and one of its stops by the external ids of their provider, and the instant from which its trips have to leave. */
@QueryModel
public record GetDeparturesQuery(String provider, String mapExternalId, String lineExternalId, String stopExternalId, Instant now) {

    public GetDeparturesQuery {
        Objects.requireNonNull(provider, "provider should not be null");
        Objects.requireNonNull(mapExternalId, "map external id should not be null");
        Objects.requireNonNull(lineExternalId, "line external id should not be null");
        Objects.requireNonNull(stopExternalId, "stop external id should not be null");
        Objects.requireNonNull(now, "now should not be null");
    }
}
