package es.codeurjc.students.trainfyre.trips.domain;

import org.jmolecules.ddd.annotation.ValueObject;

import java.time.Duration;
import java.time.Instant;
import java.util.Objects;
import java.util.Optional;

/**
 * A stop of a trip: what was planned and what is known of how it went.
 *
 * @param arrivedAt when the vehicle was seen arriving, or {@code null} if nobody saw it
 * @param leftAt when the vehicle was seen leaving, or {@code null} if nobody saw it
 * @param expectedAt when the provider expected it to arrive the last time that it said it, or {@code null} if it
 *                   does not expect it any more
 * @param skipped whether the vehicle does not stop there
 * @throws NullPointerException if {@code planned} is {@code null}
 */
@ValueObject
public record Call(PlannedCall planned, Instant arrivedAt, Instant leftAt, Instant expectedAt, boolean skipped) {

    public Call {
        Objects.requireNonNull(planned, "planned should not be null");
    }

    public static Call of(PlannedCall planned) {
        return new Call(planned, null, null, null, false);
    }

    public boolean isAt(String stopExternalId) {
        return planned.stopExternalId().equals(stopExternalId);
    }

    public boolean isMeasured() {
        return arrivedAt != null || leftAt != null;
    }

    Call withArrival(Instant instant) {
        return new Call(planned, instant, leftAt, expectedAt, skipped);
    }

    Call withDeparture(Instant instant) {
        return new Call(planned, arrivedAt, instant, expectedAt, skipped);
    }

    /** The vehicle stops there. The hour is ignored if it has already arrived, or if the provider does not say any. */
    Call withForecast(Instant instant) {
        return new Call(planned, arrivedAt, leftAt, arrivedAt == null && instant != null ? instant : expectedAt, false);
    }

    Call withoutForecast() {
        return new Call(planned, arrivedAt, leftAt, null, skipped);
    }

    Call withSkipped(boolean isSkipped) {
        return new Call(planned, arrivedAt, leftAt, expectedAt, isSkipped);
    }

    Optional<Duration> arrivalDelay() {
        return Optional.ofNullable(arrivedAt).map(instant -> Duration.between(planned.arrival(), instant));
    }

    Optional<Duration> departureDelay() {
        return Optional.ofNullable(leftAt).map(instant -> Duration.between(planned.departure(), instant));
    }
}
