package es.codeurjc.students.trainfyre.trips.domain;

import org.jmolecules.ddd.annotation.ValueObject;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.function.UnaryOperator;
import java.util.stream.IntStream;

/**
 * The stops of a trip, in the order in which the vehicle makes them. Each one is known by its position, from zero, because a
 * circular line passes twice by the same stop.
 *
 * @throws NullPointerException if the stops or any of them are {@code null}
 * @throws IllegalArgumentException if there are less than two or they are not in order
 */
@ValueObject
public record Calls(List<Call> inOrder) {

    private static final int MIN_CALLS = 2;

    public Calls {
        inOrder = List.copyOf(inOrder);
        if (inOrder.size() < MIN_CALLS) throw new IllegalArgumentException("a trip should have two stops at least");
        for (int i = 1; i < inOrder.size(); i++) {
            if (inOrder.get(i).planned().arrival().isBefore(inOrder.get(i - 1).planned().departure())) {
                throw new IllegalArgumentException("a trip should not arrive at a stop before leaving the previous one");
            }
        }
    }

    /** The ones of a timetable, about which nothing else is known. */
    public static Calls planned(List<PlannedCall> planned) {
        Objects.requireNonNull(planned, "calls should not be null");

        return new Calls(planned.stream().map(Call::of).toList());
    }

    public Call get(int position) {
        return inOrder.get(position);
    }

    public int size() {
        return inOrder.size();
    }

    public boolean isLast(int position) {
        return position == size() - 1;
    }

    /** The first time that the trip passes by a stop, from a position on. */
    Optional<Integer> find(String stopExternalId, int from) {
        return IntStream.range(from, size()).filter(position -> get(position).isAt(stopExternalId)).boxed().findFirst();
    }

    /** The next one where the vehicle stops, because it can skip some. */
    Optional<Integer> nextStopAfter(int position) {
        return IntStream.range(position + 1, size()).filter(next -> !get(next).skipped()).boxed().findFirst();
    }

    /** Whether the vehicle stops at none between them, so going from one to the other is going to the next one. */
    boolean isSameOrNext(int from, int to) {
        return to >= from && IntStream.range(from + 1, to).allMatch(between -> get(between).skipped());
    }

    /** The last one where the vehicle was seen arriving or leaving. */
    Optional<Integer> lastMeasured() {
        return IntStream.range(0, size()).filter(position -> get(position).isMeasured()).boxed().max(Comparator.naturalOrder());
    }

    Calls with(int position, UnaryOperator<Call> change) {
        List<Call> changed = new ArrayList<>(inOrder);
        changed.set(position, change.apply(get(position)));

        return new Calls(changed);
    }
}
