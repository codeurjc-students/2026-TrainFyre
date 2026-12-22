package es.codeurjc.students.trainfyre.users.application.service;

import es.codeurjc.students.trainfyre.users.application.port.in.NotifyIncidenceUseCase;
import es.codeurjc.students.trainfyre.users.application.port.in.command.NotifyIncidenceCommand;
import es.codeurjc.students.trainfyre.users.application.port.out.AlertLogPort;
import es.codeurjc.students.trainfyre.users.application.port.out.AlertMailPort;
import es.codeurjc.students.trainfyre.users.application.port.out.AlertMapPort;
import es.codeurjc.students.trainfyre.users.application.port.out.UserPort;
import lombok.AllArgsConstructor;
import org.jmolecules.architecture.cqrs.CommandHandler;
import org.springframework.stereotype.Service;

import java.time.Clock;

/**
 * A rider is told about a version of an incidence when the account is confirmed, one of its alerts shares a line
 * with the incidence and overlaps it in its window before it expires, that overlap has not finished, and the rider
 * was not already told about that version. The lines are looked up in the copy of the network maps this module keeps.
 */
@Service
@AllArgsConstructor
public class NotifyIncidenceService implements NotifyIncidenceUseCase {

    private final AlertMapPort alertMapPort;
    private final UserPort userPort;
    private final AlertLogPort alertLogPort;
    private final AlertMailPort alertMailPort;
    private final Clock clock;

    @CommandHandler
    @Override
    public Integer execute(NotifyIncidenceCommand input) {
        throw new UnsupportedOperationException("not implemented yet");
    }
}
