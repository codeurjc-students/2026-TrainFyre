package es.codeurjc.students.trainfyre.statistics.domain;

import org.jmolecules.ddd.annotation.ValueObject;

import java.util.Objects;
import java.util.UUID;

/**
 * A whole map.
 *
 * @throws NullPointerException if the map id is {@code null}
 */
@ValueObject
public record MapTarget(UUID mapId) implements StatisticTarget {

    public MapTarget {
        Objects.requireNonNull(mapId, "map id should not be null");
    }
}
