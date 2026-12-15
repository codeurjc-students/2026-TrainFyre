package es.codeurjc.students.trainfyre.statistics.domain;

import org.jmolecules.ddd.annotation.ValueObject;

import java.util.Objects;
import java.util.UUID;

@ValueObject
sealed interface StatisticTarget permits MapTarget, LineTarget {}
record MapTarget(UUID mapId) implements StatisticTarget {
    public MapTarget {
        Objects.requireNonNull(mapId, "map id should not be null");
    }
}
record LineTarget(UUID mapId, Long lineId) implements StatisticTarget {
    public LineTarget {
        Objects.requireNonNull(mapId, "map id should not be null");
        Objects.requireNonNull(lineId, "line id should not be null");
    }
}
