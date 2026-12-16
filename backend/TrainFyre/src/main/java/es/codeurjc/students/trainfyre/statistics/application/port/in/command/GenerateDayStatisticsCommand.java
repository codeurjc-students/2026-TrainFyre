package es.codeurjc.students.trainfyre.statistics.application.port.in.command;

import org.jmolecules.architecture.cqrs.Command;

import java.time.LocalDate;
import java.util.Objects;
import java.util.UUID;

/**
 * Asks for the statistics of a day of a map to be computed from the incidences, for the map and for each of its lines.
 *
 * @param mapId the id that the network module gave the map
 * @param day   the day, in the time zone of the map
 * @throws NullPointerException if the map id or the day is {@code null}
 */
@Command
public record GenerateDayStatisticsCommand(UUID mapId, LocalDate day) {

    public GenerateDayStatisticsCommand {
        Objects.requireNonNull(mapId, "map id should not be null");
        Objects.requireNonNull(day, "day should not be null");
    }
}
