package es.codeurjc.students.trainfyre.trips.infrastructure.adapter.out.persistance.sql;

import es.codeurjc.students.trainfyre.trips.domain.PlannedCall;

import java.time.Instant;

/** A stop as it is written in the JSON column of a stored trip. */
public record PlannedCallJson(String stop, Instant arrival, Instant departure) {

    public static PlannedCallJson from(PlannedCall call) {
        return new PlannedCallJson(call.stopExternalId(), call.arrival(), call.departure());
    }

    public PlannedCall toDomain() {
        return new PlannedCall(stop, arrival, departure);
    }
}
