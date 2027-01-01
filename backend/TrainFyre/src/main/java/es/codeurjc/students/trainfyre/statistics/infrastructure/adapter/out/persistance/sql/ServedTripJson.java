package es.codeurjc.students.trainfyre.statistics.infrastructure.adapter.out.persistance.sql;

import es.codeurjc.students.trainfyre.statistics.domain.FinalDelay;
import es.codeurjc.students.trainfyre.statistics.domain.ServedTrip;
import es.codeurjc.students.trainfyre.statistics.domain.Severity;

import java.time.Duration;
import java.time.Instant;

/** A trip as it is written in the JSON column of a stored service day. */
public record ServedTripJson(String trip, Instant departure, Instant arrival, boolean cancelled, int skippedCalls, Duration delay,
                             boolean forecastDelay, Severity affectedBy) {

    public static ServedTripJson from(ServedTrip trip) {
        FinalDelay finalDelay = trip.finalDelay();

        return new ServedTripJson(trip.tripExternalId(), trip.departure(), trip.arrival(), trip.cancelled(), trip.skippedCalls(),
                finalDelay != null ? finalDelay.delay() : null, finalDelay != null && finalDelay.forecast(), trip.affectedBy());
    }

    public ServedTrip toDomain() {
        return new ServedTrip(trip, departure, arrival, cancelled, skippedCalls,
                delay != null ? new FinalDelay(delay, forecastDelay) : null, affectedBy);
    }
}
