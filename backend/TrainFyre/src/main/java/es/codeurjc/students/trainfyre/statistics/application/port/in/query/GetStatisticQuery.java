package es.codeurjc.students.trainfyre.statistics.application.port.in.query;

import es.codeurjc.students.trainfyre.statistics.domain.StatisticKey;
import org.jmolecules.architecture.cqrs.QueryModel;

import java.util.Objects;

/**
 * Asks for the statistic with a key.
 *
 * @param key the target, the granularity and the period of the statistic
 * @throws NullPointerException if the key is {@code null}
 */
@QueryModel
public record GetStatisticQuery(StatisticKey key) {

    public GetStatisticQuery {
        Objects.requireNonNull(key, "key should not be null");
    }
}
