package es.codeurjc.students.trainfyre.statistics.application.port.in.query;

import es.codeurjc.students.trainfyre.statistics.domain.Granularity;
import org.jmolecules.architecture.cqrs.QueryModel;

import java.time.Instant;
import java.time.LocalDate;
import java.util.Objects;
import java.util.UUID;

/**
 * Asks how the trips of every line of a map arrived in a period.
 *
 * @param mapId the id that the network module gave the map
 * @param date any day of the period
 * @param now the days that are not over at this instant do not count
 * @throws NullPointerException if any value is {@code null}
 */
@QueryModel
public record GetLinePunctualityQuery(UUID mapId, Granularity granularity, LocalDate date, Instant now) {

    public GetLinePunctualityQuery {
        Objects.requireNonNull(mapId, "map id should not be null");
        Objects.requireNonNull(granularity, "granularity should not be null");
        Objects.requireNonNull(date, "date should not be null");
        Objects.requireNonNull(now, "now should not be null");
    }
}
