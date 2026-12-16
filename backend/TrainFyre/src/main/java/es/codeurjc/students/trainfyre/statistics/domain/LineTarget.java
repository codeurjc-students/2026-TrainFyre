package es.codeurjc.students.trainfyre.statistics.domain;

import org.jmolecules.ddd.annotation.ValueObject;

import java.util.Objects;
import java.util.UUID;

/**
 * One line of a map. A line id is only unique inside its map.
 *
 * @throws NullPointerException if the map id or the line id is {@code null}
 */
@ValueObject
public record LineTarget(UUID mapId, Long lineId) implements StatisticTarget {

    public LineTarget {
        Objects.requireNonNull(mapId, "map id should not be null");
        Objects.requireNonNull(lineId, "line id should not be null");
    }
}
