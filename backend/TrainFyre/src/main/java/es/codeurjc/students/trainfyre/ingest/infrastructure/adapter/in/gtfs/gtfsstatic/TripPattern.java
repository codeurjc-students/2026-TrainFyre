package es.codeurjc.students.trainfyre.ingest.infrastructure.adapter.in.gtfs.gtfsstatic;

import java.util.List;
import java.util.function.UnaryOperator;

/**
 * What the trips of a route that stop at the same places have in common. The direction and the headsign are {@code null}
 * when the feed does not say them.
 */
record TripPattern(String direction, String headsign, List<String> stopIds) {

    /** The same pattern, with its headsign, if it has one, written by that rule. */
    TripPattern named(UnaryOperator<String> writing) {
        return headsign == null ? this : new TripPattern(direction, writing.apply(headsign), stopIds);
    }

    /** Whether it makes the stops that both share in the opposite order. A circular pattern repeats one, so most of them decide. */
    boolean isOppositeTo(TripPattern other) {
        List<Integer> positions = stopIds.stream().map(other.stopIds::indexOf).filter(position -> position >= 0).toList();
        int forward = 0;
        int backward = 0;

        for (int i = 1; i < positions.size(); i++) {
            if (positions.get(i) > positions.get(i - 1)) forward++;
            else backward++;
        }

        return backward > forward;
    }

    /** Whether it makes exactly the stops of the other one in the opposite order. */
    boolean isReverseOf(TripPattern other) {
        return stopIds.equals(other.stopIds.reversed());
    }
}
