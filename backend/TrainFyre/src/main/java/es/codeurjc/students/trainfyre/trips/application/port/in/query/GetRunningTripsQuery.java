package es.codeurjc.students.trainfyre.trips.application.port.in.query;

import es.codeurjc.students.trainfyre.common.domain.LineSource;
import org.jmolecules.architecture.cqrs.QueryModel;

import java.time.Instant;
import java.util.Objects;

/** A line and the instant in which its trips have to be running. */
@QueryModel
public record GetRunningTripsQuery(LineSource line, Instant now) {

    public GetRunningTripsQuery {
        Objects.requireNonNull(line, "line should not be null");
        Objects.requireNonNull(now, "now should not be null");
    }
}
