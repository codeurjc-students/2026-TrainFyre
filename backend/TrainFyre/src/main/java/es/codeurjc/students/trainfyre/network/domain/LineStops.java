package es.codeurjc.students.trainfyre.network.domain;

import org.jmolecules.ddd.annotation.ValueObject;

import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;

/**
 * Where a line stops: its main sequences, one for each direction or destination, and all the stops of its trips, because
 * some of them leave the main ones, as in a branch or a short trip. The lists are copied.
 *
 * @throws NullPointerException if any list, or anything in them, is {@code null}
 * @throws IllegalArgumentException if there are no sequences, a stop is repeated in {@code stopExternalIds}, or a sequence has
 * a stop that is not there
 */
@ValueObject
public record LineStops(List<StopSequence> sequences, List<String> stopExternalIds) {

    public LineStops {
        sequences = List.copyOf(Objects.requireNonNull(sequences, "sequences should not be null"));
        stopExternalIds = List.copyOf(Objects.requireNonNull(stopExternalIds, "stop external ids should not be null"));
        if (sequences.isEmpty()) throw new IllegalArgumentException("sequences should not be empty");

        Set<String> stops = new HashSet<>(stopExternalIds);
        if (stops.size() < stopExternalIds.size()) throw new IllegalArgumentException("stop external ids should not be duplicated");
        if (!sequences.stream().allMatch(sequence -> stops.containsAll(sequence.stopExternalIds()))) {
            throw new IllegalArgumentException("the stops of a sequence should be stops of the line");
        }
    }
}
