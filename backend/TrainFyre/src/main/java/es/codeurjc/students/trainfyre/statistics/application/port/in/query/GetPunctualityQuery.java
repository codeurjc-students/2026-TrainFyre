package es.codeurjc.students.trainfyre.statistics.application.port.in.query;

import es.codeurjc.students.trainfyre.statistics.domain.StatisticKey;
import org.jmolecules.architecture.cqrs.QueryModel;

import java.time.Instant;
import java.util.Objects;

/**
 * Asks how the trips of a map or of one of its lines arrived in a period.
 *
 * @param now the days that are not over at this instant do not count
 * @throws NullPointerException if any value is {@code null}
 */
@QueryModel
public record GetPunctualityQuery(StatisticKey key, Instant now) {

    public GetPunctualityQuery {
        Objects.requireNonNull(key, "key should not be null");
        Objects.requireNonNull(now, "now should not be null");
    }
}
