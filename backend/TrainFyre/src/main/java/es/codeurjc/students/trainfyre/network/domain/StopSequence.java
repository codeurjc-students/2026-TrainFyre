package es.codeurjc.students.trainfyre.network.domain;

import org.jmolecules.ddd.annotation.ValueObject;

import java.util.List;
import java.util.Objects;

/**
 * The stops of a line in one of its directions, in the order in which its vehicles make them. A stop may be repeated, as in
 * a circular line. The headsign is optional: a {@code null} or blank one means that the provider does not say it. It is
 * stripped, and the list is copied.
 *
 * @throws NullPointerException if {@code stopExternalIds} or any of them is {@code null}
 * @throws IllegalArgumentException if there are less than two stops
 */
@ValueObject
public record StopSequence(String headsign, List<String> stopExternalIds) {

    private static final int MIN_STOPS = 2;

    public StopSequence {
        headsign = headsign == null || headsign.isBlank() ? null : headsign.strip();
        stopExternalIds = List.copyOf(Objects.requireNonNull(stopExternalIds, "stop external ids should not be null"));
        if (stopExternalIds.size() < MIN_STOPS) throw new IllegalArgumentException("a sequence should have two stops or more");
    }
}
