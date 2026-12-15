package es.codeurjc.students.trainfyre.statistics.domain;

import org.jmolecules.ddd.annotation.ValueObject;

import java.util.Objects;
import java.util.UUID;

/**
 * What a statistic is about: a whole map or one line of a map.
 */
@ValueObject
sealed interface StatisticTarget permits MapTarget, LineTarget {
}

/**
 * A whole map.
 *
 * @throws NullPointerException if the map id is {@code null}
 */
@ValueObject
record MapTarget(UUID mapId) implements StatisticTarget {

    MapTarget {
        Objects.requireNonNull(mapId, "map id should not be null");
    }
}

/**
 * One line of a map. A line id is only unique inside its map.
 *
 * @throws NullPointerException if the map id or the line id is {@code null}
 */
@ValueObject
record LineTarget(UUID mapId, Long lineId) implements StatisticTarget {

    LineTarget {
        Objects.requireNonNull(mapId, "map id should not be null");
        Objects.requireNonNull(lineId, "line id should not be null");
    }
}
