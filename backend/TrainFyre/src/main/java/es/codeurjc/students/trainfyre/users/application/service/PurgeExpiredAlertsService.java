package es.codeurjc.students.trainfyre.users.application.service;

import es.codeurjc.students.trainfyre.users.application.port.in.PurgeExpiredAlertsUseCase;
import es.codeurjc.students.trainfyre.users.application.port.out.UserPort;
import lombok.AllArgsConstructor;
import org.jmolecules.architecture.cqrs.CommandHandler;
import org.springframework.stereotype.Service;

import java.time.Instant;

@Service
@AllArgsConstructor
public class PurgeExpiredAlertsService implements PurgeExpiredAlertsUseCase {

    private final UserPort userPort;

    @CommandHandler
    @Override
    public Integer execute(Instant now) {
        return userPort.deleteAlertsExpiredBefore(now);
    }
}
