package es.codeurjc.students.trainfyre.statistics.application.port.in.command;

import org.jmolecules.architecture.cqrs.Command;

import java.time.Instant;
import java.time.LocalDate;
import java.util.Set;

/**
 * The lines that a new timetable of a map has.
 *
 * @param importedAt when the timetable was read
 * @param serviceDates the days that the timetable reaches
 */
@Command
public record WithdrawServiceDaysCommand(
        String provider, String mapExternalId, Set<String> lineExternalIds, Instant importedAt, Set<LocalDate> serviceDates) {
}
