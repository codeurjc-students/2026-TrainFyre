package es.codeurjc.students.trainfyre.users.application.service;

import es.codeurjc.students.trainfyre.users.application.port.in.NotifyIncidenceUseCase;
import es.codeurjc.students.trainfyre.users.application.port.in.command.NotifyIncidenceCommand;
import es.codeurjc.students.trainfyre.users.application.port.out.AlertLogPort;
import es.codeurjc.students.trainfyre.users.application.port.out.AlertMailPort;
import es.codeurjc.students.trainfyre.users.application.port.out.AlertMapPort;
import es.codeurjc.students.trainfyre.users.application.port.out.UserPort;
import es.codeurjc.students.trainfyre.users.domain.AlertLine;
import es.codeurjc.students.trainfyre.users.domain.AlertMap;
import es.codeurjc.students.trainfyre.users.domain.AlertedLines;
import es.codeurjc.students.trainfyre.users.domain.IncidenceAlert;
import es.codeurjc.students.trainfyre.users.domain.User;
import lombok.AllArgsConstructor;
import org.jmolecules.architecture.cqrs.CommandHandler;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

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
        var lines = input.lines();
        Optional<AlertMap> map = alertMapPort.findBySource(lines.provider(), lines.mapExternalId());
        List<AlertLine> affected = map.map(found -> found.linesWithExternalIds(lines.lineExternalIds())).orElse(List.of());
        if (affected.isEmpty()) return 0;

        Set<Long> lineIds = affected.stream().map(AlertLine::lineId).collect(Collectors.toSet());
        List<User> concerned = concernedUsers(input, lineIds);
        if (concerned.isEmpty()) return 0;

        Set<UUID> userIds = concerned.stream().map(User::getId).collect(Collectors.toSet());
        alertLogPort.note(input.incidenceId(), input.version(), userIds);
        alertMailPort.sendIncidenceAlert(concerned.stream().map(User::getEmail).collect(Collectors.toSet()),
                alertOf(input, map.orElseThrow(), affected));
        return concerned.size();
    }

    /** The confirmed riders that one of their alerts makes care about the incidence and that were not told yet. */
    private List<User> concernedUsers(NotifyIncidenceCommand input, Set<Long> lineIds) {
        Instant now = clock.instant();
        List<User> candidates = userPort.findWithAlertsOnAnyLine(lineIds).stream()
                .filter(User::canReceiveAlerts)
                .filter(user -> user.getAlertSubscriptions().stream()
                        .anyMatch(alert -> alert.isAffectedBy(lineIds, input.start(), input.end(), now)))
                .toList();
        if (candidates.isEmpty()) return candidates;

        Set<UUID> told = alertLogPort.alreadyAlerted(input.incidenceId(), input.version(),
                candidates.stream().map(User::getId).collect(Collectors.toSet()));
        return candidates.stream().filter(user -> !told.contains(user.getId())).toList();
    }

    private static IncidenceAlert alertOf(NotifyIncidenceCommand input, AlertMap map, List<AlertLine> affected) {
        AlertedLines lines = new AlertedLines(map.name(), map.timezone(), affected.stream().map(AlertLine::code).toList());
        return new IncidenceAlert(input.incidenceId(), input.version(), lines, input.start(), input.end(), input.openEnded(),
                input.summary());
    }
}
