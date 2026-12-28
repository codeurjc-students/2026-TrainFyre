package es.codeurjc.students.trainfyre.trips.infrastructure.adapter.out.persistance.sql;

import com.fasterxml.jackson.annotation.JsonInclude;
import es.codeurjc.students.trainfyre.trips.domain.Call;
import es.codeurjc.students.trainfyre.trips.domain.PlannedCall;

import java.time.Instant;

/** A stop as it is written in the JSON column of a stored trip. What is not known, and that it is not skipped, are not written. */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record CallJson(String stop, Instant arrival, Instant departure, Instant arrivedAt, Instant leftAt, Instant expectedAt, Boolean skipped) {

    public static CallJson from(Call call) {
        PlannedCall planned = call.planned();

        return new CallJson(planned.stopExternalId(), planned.arrival(), planned.departure(),
                call.arrivedAt(), call.leftAt(), call.expectedAt(), call.skipped() ? Boolean.TRUE : null);
    }

    public Call toDomain() {
        return new Call(new PlannedCall(stop, arrival, departure), arrivedAt, leftAt, expectedAt, Boolean.TRUE.equals(skipped));
    }
}
