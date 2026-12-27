package es.codeurjc.students.trainfyre.trips.application.port.in;

import es.codeurjc.students.trainfyre.trips.domain.LineDay;
import es.codeurjc.students.trainfyre.trips.domain.Trip;
import org.jmolecules.architecture.cqrs.Command;

import java.time.Instant;
import java.time.ZoneId;
import java.util.List;

/**
 * The trips that a timetable plans for a line on a day.
 *
 * @param timezone the one of the map, which decides the day that is today
 * @param importedAt when the timetable was read
 */
@Command
public record SynchronizeTripsCommand(LineDay lineDay, ZoneId timezone, Instant importedAt, List<Trip> trips) {
}
