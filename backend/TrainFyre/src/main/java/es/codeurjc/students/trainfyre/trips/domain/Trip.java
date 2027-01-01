package es.codeurjc.students.trainfyre.trips.domain;

import es.codeurjc.students.trainfyre.trips.domain.event.DelaySource;
import es.codeurjc.students.trainfyre.trips.domain.event.FinalDelay;
import es.codeurjc.students.trainfyre.trips.domain.event.TripSummary;
import lombok.Getter;
import org.jmolecules.ddd.annotation.AggregateRoot;
import org.jmolecules.ddd.annotation.Identity;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.function.UnaryOperator;
import java.util.stream.IntStream;

/**
 * A trip of a line on a service day, with all its stops in the order in which the vehicle makes them. The {@code headsign} is
 * {@code null} when the provider does not say it. The real hours come from what changes between two readings of its vehicle, so
 * the ones that nobody saw are missing. {@code detailKept} tells whether it is worth keeping with its stops once its day is over.
 */
@AggregateRoot
@Getter
public class Trip {

    private static final int MIN_CALLS = 2;
    /** How long a reading, or the hour of a forecast, can be old and still say something of now. */
    private static final Duration EXPIRY = Duration.ofMinutes(5);
    /** How long after its planned arrival a trip is over, so a late vehicle has arrived. */
    private static final Duration MARGIN = Duration.ofHours(3);
    /** Part of the stops, from the last one back, whose delay is the one of the whole trip. */
    private static final double END_OF_THE_TRIP = 0.2;

    @Identity
    private final TripId id;
    /** The optimistic locking token of the persistence: {@code null} until the trip has been saved. */
    private final Long version;
    private final String lineExternalId;
    private String headsign;
    private List<Call> calls;
    private Progress progress;
    private final boolean detailKept;

    private Trip(TripId id, Long version, String lineExternalId, String headsign, List<Call> calls, Progress progress,
                 boolean detailKept) {
        this.id = id;
        this.version = version;
        this.lineExternalId = Objects.requireNonNull(lineExternalId, "line external id should not be null");
        this.headsign = headsign;
        this.calls = calls;
        this.progress = progress;
        this.detailKept = detailKept;
    }

    /**
     * @throws NullPointerException if any argument but the headsign is {@code null}
     * @throws IllegalArgumentException if the external id is blank, there are less than two stops or they are not in order
     */
    public static Trip plan(LineDay lineDay, String externalId, String headsign, List<PlannedCall> calls, boolean detailKept) {
        Objects.requireNonNull(lineDay, "line day should not be null");
        TripId id = new TripId(lineDay.provider(), lineDay.mapExternalId(), externalId, lineDay.serviceDate());

        return new Trip(id, null, lineDay.lineExternalId(), headsign, unmeasured(calls), Progress.NONE, detailKept);
    }

    /**
     * Rebuilds a trip from its stored state, keeping its version.
     *
     * @throws NullPointerException if any argument but the headsign is {@code null}
     */
    public static Trip reconstitute(
            TripId id, Long version, String lineExternalId, String headsign, List<Call> calls, Progress progress,
            boolean detailKept) {
        Objects.requireNonNull(id, "id should not be null");
        Objects.requireNonNull(version, "version should not be null");

        Objects.requireNonNull(progress, "progress should not be null");
        requireATrip(calls.stream().map(Call::planned).toList());

        return new Trip(id, version, lineExternalId, headsign, List.copyOf(calls), progress, detailKept);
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

    /** Whether it arrived so long ago, by its plan, that what is said of it now says nothing. */
    public boolean isOver(Instant now) {
        return arrival().plus(MARGIN).isBefore(now);
    }

    /** The first instant whose readings still say something of now. */
    public static Instant liveSince(Instant now) {
        return now.minus(EXPIRY);
    }

    public List<PlannedCall> plannedCalls() {
        return calls.stream().map(Call::planned).toList();
    }

    /** How far an instant is from the hours of its plan: zero while it should be running. */
    public Duration timeTo(Instant instant) {
        if (instant.isBefore(departure())) return Duration.between(instant, departure());

        return instant.isAfter(arrival()) ? Duration.between(arrival(), instant) : Duration.ZERO;
    }

    /**
     * Takes what a new timetable says of the trip, unless it has already left. If its stops change, what was expected at them is
     * forgotten.
     *
     * @return whether it is different from what it had
     * @throws IllegalArgumentException if there are less than two stops or they are not in order
     */
    public boolean reschedule(String newHeadsign, List<PlannedCall> newCalls) {
        List<Call> validCalls = unmeasured(newCalls);
        boolean sameCalls = plannedCalls().equals(newCalls);
        if (hasLeft() || sameCalls && Objects.equals(headsign, newHeadsign)) return false;

        headsign = newHeadsign;
        if (!sameCalls) {
            calls = validCalls;
            progress = Progress.NONE.withCancelled(progress.cancelled());
        }
        return true;
    }

    /**
     * Takes something new that the provider says of the trip.
     *
     * @return whether it changes anything
     */
    public boolean apply(TripUpdate update) {
        return switch (update) {
            case Sighting sighting -> observe(sighting);
            case Forecast forecast -> expect(forecast);
            case Cancellation _ -> cancel();
        };
    }

    /** Whether its vehicle has been seen going from one stop to another, and not at the first one again. */
    public boolean hasLeft() {
        return progress.left();
    }

    /**
     * The position of the stop where its vehicle is, or that it goes to. A provider can go on naming the stop that the vehicle has
     * just left: if it was measured there and now it moves, it goes to the next one. It is empty if the last reading does not name
     * a stop of the trip, although it is known where the vehicle was before.
     */
    public Optional<Integer> currentStop() {
        Sighting last = progress.lastSighting();
        if (last == null || !isAtCurrentCall(last)) return Optional.empty();

        return hasLeftCurrentCall() ? nextStopAfter(progress.currentCall()) : Optional.of(progress.currentCall());
    }

    /**
     * The next time that it leaves a stop. A vehicle that is being seen leaves when the provider says or, if it does not say it,
     * as late as it is now, but never before its hour. If nobody knows how late it is, only the stop where it is waits for it,
     * until it is seen leaving. The rest leave at their hour, and once it has gone there is no departure. Nor is there any from
     * its last stop or from one that it skips.
     */
    public Optional<Departure> nextDeparture(String stopExternalId, Instant now) {
        int firstAhead = hasLeftCurrentCall() ? progress.currentCall() + 1 : Math.max(progress.currentCall(), 0);

        return IntStream.range(firstAhead, calls.size() - 1)
                .filter(call -> calls.get(call).isAt(stopExternalId) && !calls.get(call).skipped() && calls.get(call).leftAt() == null)
                .mapToObj(call -> departureFrom(call, now))
                .filter(departure -> !departure.expectedAt().isBefore(now))
                .findFirst();
    }

    public boolean hasBeenSeen() {
        return progress.lastSighting() != null;
    }

    /** Whether it should have left more than five minutes ago and nobody has seen it. */
    public boolean isMissing(Instant now) {
        return !hasBeenSeen() && departure().isBefore(liveSince(now));
    }

    /**
     * Whether its vehicle is on its way now: it has been seen in the last five minutes, it is not cancelled, it is not stopped at
     * its last stop, and it has left or should have done it.
     */
    public boolean isRunning(Instant now) {
        if (!isLive(now)) return false;

        return !isStoppedAtTheEnd() && (hasLeft() || !leavesAfter(now));
    }

    /**
     * How late it is now: what is expected at its next stop or, if nothing is, what was measured at the last one. It is empty if
     * it is not known, if the trip is cancelled or if its vehicle has not been seen for five minutes.
     */
    public Optional<LiveDelay> liveDelay(Instant now) {
        if (!isLive(now)) return Optional.empty();

        Sighting last = progress.lastSighting();
        Optional<Call> next = nextExpectedCall(last);
        return next.isPresent()
                ? expectedDelay(next.get(), last).map(delay -> new LiveDelay(delay, DelaySource.FORECAST, last.seenAt()))
                : measuredDelay().map(delay -> new LiveDelay(delay, DelaySource.MEASURED, last.seenAt()));
    }

    /**
     * How late it was at the end. It is measured at the last stop or, if nobody saw the arrival, it is the last thing that the
     * provider expected there. Without a forecast it is the delay of the last measured stop. It is empty if the vehicle was not
     * seen going to the last 20% of the stops, because it could have been there for hours, or if it was lost without moving.
     */
    public Optional<FinalDelay> finalDelay() {
        int firstCallAtTheEnd = calls.size() - Math.max(1, (int) Math.ceil(calls.size() * END_OF_THE_TRIP));
        if (!hasLeft() || progress.currentCall() < firstCallAtTheEnd) return Optional.empty();

        Optional<FinalDelay> arrival = calls.getLast().arrivalDelay().map(FinalDelay::measured);
        if (arrival.isPresent() || wasLostWithoutMoving()) return arrival;

        return lastForecast().map(FinalDelay::forecast)
                .or(() -> lastMeasuredDelay(firstCallAtTheEnd).map(FinalDelay::measured));
    }

    public TripSummary summary() {
        int skippedCalls = (int) calls.stream().filter(Call::skipped).count();

        return new TripSummary(
                id.tripExternalId(), departure(), arrival(), progress.cancelled(), skippedCalls, finalDelay().orElse(null));
    }

    private boolean isStoppedAtTheEnd() {
        return hasBeenSeen() && progress.lastSighting().isStopped() && isLastCall(progress.currentCall());
    }

    /** Whether its vehicle had not moved for five minutes on its way: it broke down or its signal was lost, and nobody knows which. */
    private boolean wasLostWithoutMoving() {
        Sighting last = progress.lastSighting();

        return last.isInTransit() && !progress.stillSince().isAfter(liveSince(last.seenAt()));
    }

    /** Whether its vehicle has been seen so recently that where it was is where it is now. In a cancelled trip it says nothing. */
    private boolean isLive(Instant now) {
        Sighting last = progress.lastSighting();

        return !progress.cancelled() && last != null && !last.seenAt().isBefore(liveSince(now));
    }

    /** Whether it moves after being measured at the stop that its last reading names. */
    private boolean hasLeftCurrentCall() {
        Sighting last = progress.lastSighting();

        return last != null && last.isInTransit() && isAtCurrentCall(last) && calls.get(progress.currentCall()).isMeasured();
    }

    private Departure departureFrom(int position, Instant now) {
        Instant planned = calls.get(position).planned().departure();
        Optional<Duration> delay = liveDelay(now).map(LiveDelay::delay);
        boolean isThere = isLive(now) && currentStop().equals(Optional.of(position));
        Instant earliest = delay.isPresent() || isThere ? now : planned;
        Instant expected = latest(earliest, delay.map(late -> expectedDeparture(calls.get(position), late)).orElse(planned));

        return new Departure(id, plannedCalls().stream().map(PlannedCall::stopExternalId).toList(), position, planned,
                expected, departureStatus(delay.isPresent() || expected.isAfter(planned)));
    }

    private static Instant expectedDeparture(Call call, Duration delay) {
        Instant planned = call.planned().departure();
        boolean isForecast = call.arrivedAt() == null && call.expectedAt() != null;

        return latest(planned, isForecast ? call.expectedAt() : planned.plus(delay));
    }

    private DepartureStatus departureStatus(boolean isDelayKnown) {
        if (progress.cancelled()) return DepartureStatus.CANCELLED;

        return isDelayKnown ? DepartureStatus.EXPECTED : DepartureStatus.SCHEDULED;
    }

    private Optional<Integer> nextStopAfter(int position) {
        return IntStream.range(position + 1, calls.size()).filter(call -> !calls.get(call).skipped()).boxed().findFirst();
    }

    private boolean isLastCall(int position) {
        return position == calls.size() - 1;
    }

    /** A sighting that is not after the last one is ignored. */
    private boolean observe(Sighting sighting) {
        Sighting last = progress.lastSighting();
        if (last != null && !sighting.seenAt().isAfter(last.seenAt())) return false;

        int position = locate(sighting.stopExternalId());
        Instant stillSince = last != null && sighting.isStillAsIn(last) ? progress.stillSince() : sighting.seenAt();
        if (position == Progress.UNSEEN) {
            progress = new Progress(progress.cancelled(), progress.left(), progress.currentCall(), sighting, stillSince);
        } else {
            observeAt(position, sighting, stillSince);
        }
        return true;
    }

    private void observeAt(int to, Sighting sighting, Instant stillSince) {
        Sighting last = progress.lastSighting();
        int from = progress.currentCall();
        Sighting seen = isStoppedAt(to, last, sighting) ? sighting.stopped() : sighting;
        if (isAtCurrentCall(last) && seen.isRightAfter(last) && isSameOrNext(from, to)) measure(last, from, seen, to, stillSince);
        if (to <= from && seen.isStopped()) change(to, call -> call.withDeparture(null));
        if (isLastCall(to) && isMovingAgain(last, sighting)) change(to, call -> call.withArrival(null));

        boolean left = to > 0 && (progress.left() || from != Progress.UNSEEN && to > from);
        progress = new Progress(progress.cancelled() && !left, left, to, seen, stillSince);
    }

    /** Whether a vehicle that seemed to have arrived was only held before the stop. */
    private static boolean isMovingAgain(Sighting last, Sighting sighting) {
        return last != null && !sighting.isStopped() && sighting.hasMovedFrom(last);
    }

    /**
     * Whether a vehicle that is said to be arriving at a stop is already there. If it was stopped at it, it has not left. At the
     * last one, where nothing else tells it, it is there if it does not move or if nobody saw it coming.
     */
    private boolean isStoppedAt(int position, Sighting last, Sighting sighting) {
        if (sighting.status() != VehicleStatus.ARRIVING) return false;
        if (isLastCall(position) && sighting.location() != null) {
            return last == null || !sighting.isRightAfter(last) || sighting.isStillAsIn(last);
        }
        return position == progress.currentCall() && isAtCurrentCall(last) && last.isStopped();
    }

    /**
     * A vehicle can be placed by mistake at a stop that is further on, so it can go back, but not beyond the last stop where it
     * was measured.
     */
    private int locate(String stopExternalId) {
        int ahead = findCall(stopExternalId, progress.currentCall());

        return ahead == Progress.UNSEEN ? findCall(stopExternalId, lastMeasuredCall()) : ahead;
    }

    private int lastMeasuredCall() {
        return IntStream.range(0, calls.size()).filter(call -> calls.get(call).isMeasured()).max().orElse(0);
    }

    /** The first time that the trip passes by a stop, from a position on: a circular line passes twice by the same one. */
    private int findCall(String stopExternalId, int from) {
        return IntStream.range(Math.max(from, 0), calls.size())
                .filter(call -> calls.get(call).isAt(stopExternalId))
                .findFirst().orElse(Progress.UNSEEN);
    }

    private boolean isAtCurrentCall(Sighting last) {
        return progress.currentCall() != Progress.UNSEEN && calls.get(progress.currentCall()).isAt(last.stopExternalId());
    }

    /** The next stop is the one where the vehicle stops, so the skipped ones do not count. */
    private boolean isSameOrNext(int from, int to) {
        return to >= from && (to <= from + 1 || calls.subList(from + 1, to).stream().allMatch(Call::skipped));
    }

    /**
     * Notes what changes between two readings of the same stop or of two in a row. The first stop has no arrival, because the
     * vehicle waits there before its hour, and the last one has no departure, because the trip is over. It arrives at the last one
     * when it stops moving, although it is not said until later.
     */
    private void measure(Sighting before, int from, Sighting now, int to, Instant stillSince) {
        boolean stays = from == to && now.isStopped();
        if (before.isStopped() && !stays && !isLastCall(from)) change(from, call -> call.withDeparture(before.seenAt()));

        boolean wasThere = from == to && (before.isStopped() || calls.get(to).leftAt() != null);
        if (now.isStopped() && !wasThere && to > 0 && calls.get(to).arrivedAt() == null) {
            change(to, call -> call.withArrival(isLastCall(to) ? stillSince : now.seenAt()));
        }
    }

    private void change(int position, UnaryOperator<Call> change) {
        List<Call> changed = new ArrayList<>(calls);
        changed.set(position, change.apply(calls.get(position)));
        calls = List.copyOf(changed);
    }

    /** What the provider expects of a trip tells also that it is not cancelled. */
    private boolean expect(Forecast forecast) {
        List<Call> before = calls;
        boolean wasCancelled = progress.cancelled();

        progress = progress.withCancelled(false);
        forecast.stops().stream().filter(stop -> !stop.skipped())
                .mapToInt(stop -> findCall(stop.stopExternalId(), progress.currentCall()))
                .filter(call -> call != Progress.UNSEEN)
                .min().ifPresent(this::startAgainFrom);
        forecast.stops().forEach(this::expect);

        return wasCancelled || !calls.equals(before);
    }

    /**
     * The list of skipped stops gets shorter as the vehicle goes past them, so only the ones after its next stop can be taken as
     * not skipped any more. What was expected at the ones before says nothing now.
     */
    private void startAgainFrom(int nextCall) {
        for (int position = 0; position < nextCall; position++) change(position, Call::withoutForecast);
        for (int position = nextCall; position < calls.size(); position++) change(position, call -> call.withSkipped(false));
    }

    /** A vehicle that is already at its last stop is not expected there, whatever the provider goes on saying. */
    private void expect(StopForecast stop) {
        int position = findCall(stop.stopExternalId(), progress.currentCall());
        if (position == Progress.UNSEEN) return;

        Instant arrival = isLastCall(position) && isStoppedAtTheEnd() ? null : stop.arrival();
        change(position, call -> stop.skipped() ? call.withSkipped(true) : call.withForecast(arrival));
    }

    /** A trip that has already left cannot be cancelled. */
    private boolean cancel() {
        if (progress.cancelled() || hasLeft()) return false;

        progress = progress.withCancelled(true);
        return true;
    }

    private Optional<Call> nextExpectedCall(Sighting last) {
        int next = Math.max(1, last.isStopped() ? progress.currentCall() + 1 : progress.currentCall());

        return calls.stream().skip(next)
                .filter(call -> !call.skipped() && call.arrivedAt() == null && call.expectedAt() != null)
                .findFirst();
    }

    /**
     * A vehicle that has not arrived when it is seen is at least as late as that hour, whatever was expected. If the hour expected
     * is long gone, the provider has forgotten the trip and nobody knows how late it is.
     */
    private static Optional<Duration> expectedDelay(Call next, Sighting last) {
        if (isForgotten(next, last.seenAt())) return Optional.empty();

        return Optional.of(Duration.between(next.planned().arrival(), latest(next.expectedAt(), last.seenAt())));
    }

    private static boolean isForgotten(Call call, Instant seenAt) {
        return call.expectedAt().isBefore(liveSince(seenAt));
    }

    /** What the provider expected at the last stop, if the vehicle stops there and the provider has not forgotten the trip. */
    private Optional<Duration> lastForecast() {
        Call end = calls.getLast();
        if (end.skipped() || end.expectedAt() == null || isForgotten(end, progress.stillSince())) return Optional.empty();

        return Optional.of(Duration.between(end.planned().arrival(), end.expectedAt()));
    }

    private Optional<Duration> lastMeasuredDelay(int firstCall) {
        return calls.subList(firstCall, calls.size()).reversed().stream()
                .filter(Call::isMeasured)
                .findFirst()
                .flatMap(call -> call.arrivalDelay().or(call::departureDelay));
    }

    private static Instant latest(Instant first, Instant second) {
        return first.isAfter(second) ? first : second;
    }

    private Optional<Duration> measuredDelay() {
        return calls.reversed().stream()
                .filter(Call::isMeasured)
                .findFirst()
                .flatMap(call -> call.departureDelay().or(call::arrivalDelay));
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
