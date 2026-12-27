package es.codeurjc.students.trainfyre.ingest.domain;

import org.jmolecules.ddd.annotation.ValueObject;

import java.util.List;
import java.util.Objects;

/**
 * A planned trip with all its stops, in the order in which the vehicle makes them. A stop may be repeated, as in a circular
 * line. The headsign is optional: a {@code null} or blank one means that the provider does not say it. The external id and
 * the headsign are stripped, and the list is copied.
 *
 * @throws NullPointerException if {@code externalId}, {@code calls} or any of them is {@code null}
 * @throws IllegalArgumentException if {@code externalId} is empty or blank, there are less than two stops, because the trip
 * would have no departure or no arrival, or the vehicle arrives at one before leaving the previous one
 */
@ValueObject
public record ScheduledTrip(String externalId, String headsign, List<ScheduledCall> calls) {

    private static final int MIN_CALLS = 2;

    public ScheduledTrip {
        Objects.requireNonNull(externalId, "external id should not be null");
        externalId = externalId.strip();
        if (externalId.isEmpty()) throw new IllegalArgumentException("external id should not be empty or blank");
        headsign = headsign == null || headsign.isBlank() ? null : headsign.strip();
        Objects.requireNonNull(calls, "calls should not be null");
        calls = List.copyOf(calls);
        if (calls.size() < MIN_CALLS) throw new IllegalArgumentException("a trip should have two stops at least");
        ensureCallsAreInOrder(calls);
    }

    private static void ensureCallsAreInOrder(List<ScheduledCall> calls) {
        for (int i = 1; i < calls.size(); i++) {
            if (calls.get(i).arrival().isBefore(calls.get(i - 1).departure())) {
                throw new IllegalArgumentException("a trip should not arrive at a stop before leaving the previous one");
            }
        }
    }
}
