package es.codeurjc.students.trainfyre.trips.domain;

import es.codeurjc.students.trainfyre.trips.domain.event.TripSummary;
import lombok.Getter;
import org.jmolecules.ddd.annotation.AggregateRoot;
import org.jmolecules.ddd.annotation.Identity;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * A trip of a line on a service day, with all its stops in the order in which the vehicle makes them. The {@code headsign} is
 * {@code null} when the provider does not say it. The real hours come from what changes between two readings of its vehicle, so
 * the ones that nobody saw are missing.
 */
@AggregateRoot
@Getter
public class Trip {

    private static final int MIN_CALLS = 2;

    @Identity
    private final TripId id;
    /** The optimistic locking token of the persistence: {@code null} until the trip has been saved. */
    private final Long version;
    private final String lineExternalId;
    private String headsign;
    private List<Call> calls;
    private Progress progress;

    private Trip(TripId id, Long version, String lineExternalId, String headsign, List<Call> calls, Progress progress) {
        this.id = id;
        this.version = version;
        this.lineExternalId = Objects.requireNonNull(lineExternalId, "line external id should not be null");
        this.headsign = headsign;
        this.calls = calls;
        this.progress = progress;
    }

    /**
     * @throws NullPointerException if any argument but the headsign is {@code null}
     * @throws IllegalArgumentException if the external id is blank, there are less than two stops or they are not in order
     */
    public static Trip plan(LineDay lineDay, String externalId, String headsign, List<PlannedCall> calls) {
        Objects.requireNonNull(lineDay, "line day should not be null");
        TripId id = new TripId(lineDay.provider(), lineDay.mapExternalId(), externalId, lineDay.serviceDate());

        return new Trip(id, null, lineDay.lineExternalId(), headsign, unmeasured(calls), Progress.NONE);
    }

    /**
     * Rebuilds a trip from its stored state, keeping its version.
     *
     * @throws NullPointerException if any argument but the headsign is {@code null}
     */
    public static Trip reconstitute(
            TripId id, Long version, String lineExternalId, String headsign, List<Call> calls, Progress progress) {
        Objects.requireNonNull(id, "id should not be null");
        Objects.requireNonNull(version, "version should not be null");

        Objects.requireNonNull(progress, "progress should not be null");
        requireATrip(calls.stream().map(Call::planned).toList());

        return new Trip(id, version, lineExternalId, headsign, List.copyOf(calls), progress);
    }

    /** When it should leave its first stop. */
    public Instant departure() {
        return calls.getFirst().planned().departure();
    }

    /** When it should arrive at its last stop. */
    public Instant arrival() {
        return calls.getLast().planned().arrival();
    }

    public boolean leavesAfter(Instant instant) {
        return departure().isAfter(instant);
    }

    public List<PlannedCall> plannedCalls() {
        return calls.stream().map(Call::planned).toList();
    }

    /**
     * Takes what a new timetable says of the trip.
     *
     * @return whether it is different from what it had
     * @throws IllegalArgumentException if there are less than two stops or they are not in order
     */
    public boolean reschedule(String newHeadsign, List<PlannedCall> newCalls) {
        List<Call> validCalls = unmeasured(newCalls);
        if (Objects.equals(headsign, newHeadsign) && plannedCalls().equals(newCalls)) return false;

        headsign = newHeadsign;
        calls = validCalls;
        return true;
    }

    public boolean apply(TripUpdate update) {
        return false;
    }

    public boolean hasLeft() {
        return false;
    }

    public Optional<LiveDelay> liveDelay(Instant now) {
        return Optional.empty();
    }

    public Optional<Duration> finalDelay() {
        return Optional.empty();
    }

    public TripSummary summary() {
        return new TripSummary(id.tripExternalId(), departure(), arrival(), false, 0, null);
    }

    private static List<Call> unmeasured(List<PlannedCall> planned) {
        requireATrip(planned);

        return planned.stream().map(Call::of).toList();
    }

    private static void requireATrip(List<PlannedCall> calls) {
        Objects.requireNonNull(calls, "calls should not be null");
        if (calls.size() < MIN_CALLS) throw new IllegalArgumentException("a trip should have two stops at least");
        for (int i = 1; i < calls.size(); i++) {
            if (calls.get(i).arrival().isBefore(calls.get(i - 1).departure())) {
                throw new IllegalArgumentException("a trip should not arrive at a stop before leaving the previous one");
            }
        }
    }
}
