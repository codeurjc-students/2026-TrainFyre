package es.codeurjc.students.trainfyre.trips.application.port.in.query;

import org.jmolecules.architecture.cqrs.QueryModel;

import java.time.Instant;
import java.util.Objects;

/** A line by the external ids of its provider, and the instant in which its trips have to be running. */
@QueryModel
public record GetRunningTripsQuery(String provider, String mapExternalId, String lineExternalId, Instant now) {

    public GetRunningTripsQuery {
        Objects.requireNonNull(provider, "provider should not be null");
        Objects.requireNonNull(mapExternalId, "map external id should not be null");
        Objects.requireNonNull(lineExternalId, "line external id should not be null");
        Objects.requireNonNull(now, "now should not be null");
    }
}
