package es.codeurjc.students.trainfyre.statistics.application.port.in.query;

import es.codeurjc.students.trainfyre.statistics.domain.Granularity;
import org.jmolecules.architecture.cqrs.QueryModel;

import java.time.LocalDate;
import java.util.Objects;
import java.util.UUID;

/**
 * Asks for the statistics of every line of a map for one period.
 *
 * @param mapId       the id that the network module gave the map
 * @param granularity the size of the period
 * @param date        any day of the period
 * @throws NullPointerException if the map id, the granularity or the date is {@code null}
 */
@QueryModel
public record GetLineStatisticsQuery(UUID mapId, Granularity granularity, LocalDate date) {

    public GetLineStatisticsQuery {
        Objects.requireNonNull(mapId, "map id should not be null");
        Objects.requireNonNull(granularity, "granularity should not be null");
        Objects.requireNonNull(date, "date should not be null");
    }
}
