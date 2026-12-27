package es.codeurjc.students.trainfyre.statistics.application.port.in.command;

import es.codeurjc.students.trainfyre.statistics.domain.LineServiceDayId;
import es.codeurjc.students.trainfyre.statistics.domain.ServedTrip;
import org.jmolecules.architecture.cqrs.Command;

import java.util.List;

/** Every trip that a line has on a service day. */
@Command
public record SynchronizeLineServiceDayCommand(LineServiceDayId id, List<ServedTrip> trips) {
}
