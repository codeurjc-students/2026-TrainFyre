package es.codeurjc.students.trainfyre.trips.application.port.in;

import es.codeurjc.students.trainfyre.common.domain.DataSource;
import org.jmolecules.architecture.cqrs.Command;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Set;

/**
 * The lines that a new timetable of a map has.
 *
 * @param timezone the one of the map
 * @param importedAt when the timetable was read
 * @param serviceDates the days that the timetable reaches
 */
@Command
public record WithdrawLinesCommand(
        DataSource map, Set<String> lineExternalIds, ZoneId timezone, Instant importedAt, Set<LocalDate> serviceDates) {
}
