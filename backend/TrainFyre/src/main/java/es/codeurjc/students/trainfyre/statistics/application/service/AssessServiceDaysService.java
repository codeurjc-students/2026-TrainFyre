package es.codeurjc.students.trainfyre.statistics.application.service;

import es.codeurjc.students.trainfyre.statistics.application.port.in.AssessServiceDaysUseCase;
import es.codeurjc.students.trainfyre.statistics.application.port.out.IncidencePort;
import es.codeurjc.students.trainfyre.statistics.application.port.out.LineServiceDayPort;
import es.codeurjc.students.trainfyre.statistics.domain.ConcurrentLineServiceDayUpdateException;
import es.codeurjc.students.trainfyre.statistics.domain.LineServiceDay;
import es.codeurjc.students.trainfyre.statistics.domain.LineServiceDayId;
import es.codeurjc.students.trainfyre.statistics.domain.ReportedIncidence;
import es.codeurjc.students.trainfyre.statistics.domain.ServiceDetailRetention;
import lombok.AllArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.jmolecules.architecture.cqrs.CommandHandler;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Reviews every day that is not compacted, also the ones of a map that does not exist any more and the older ones that a long
 * stop left behind. A day is always assessed before it is compacted, because later nothing can mark its trips. A map or a day
 * that fails is logged and does not stop the others; the day can still change, so the next run tries again.
 */
@Slf4j
@Service
@AllArgsConstructor
public class AssessServiceDaysService implements AssessServiceDaysUseCase {

    private final LineServiceDayPort lineServiceDayPort;
    private final IncidencePort incidencePort;
    private final ServiceDetailRetention retention;

    @CommandHandler
    @Override
    public Optional<LocalDate> execute(Instant now) {
        Map<SourceMap, List<LineServiceDayId>> openDays = lineServiceDayPort.findAllOpenIds().stream()
                .collect(Collectors.groupingBy(id -> new SourceMap(id.provider(), id.mapExternalId())));
        Set<LocalDate> stillOpen = new HashSet<>();
        openDays.forEach((map, ids) -> stillOpen.addAll(assess(map, ids, now)));

        return stillOpen.stream().min(Comparator.naturalOrder());
    }

    /** Returns the days that can still change. */
    private Set<LocalDate> assess(SourceMap map, List<LineServiceDayId> ids, Instant now) {
        try {
            List<ReportedIncidence> incidences = incidencesOf(map, ids);

            return ids.stream()
                    .filter(id -> !assessOrLog(id, incidences, now))
                    .map(LineServiceDayId::serviceDate)
                    .collect(Collectors.toSet());
        } catch (RuntimeException failure) {
            log.error("The incidences of the map {}/{} could not be read to assess its trips", map.provider(), map.externalId(), failure);
            return ids.stream().map(LineServiceDayId::serviceDate).collect(Collectors.toSet());
        }
    }

    /** The incidences that can touch the days. The last trips of a service day arrive the day after. */
    private List<ReportedIncidence> incidencesOf(SourceMap map, List<LineServiceDayId> ids) {
        LocalDate lastDay = ids.stream().map(LineServiceDayId::serviceDate).max(Comparator.naturalOrder()).orElseThrow();

        return incidencePort.findAllByMapStartingBefore(
                map.provider(), map.externalId(), lastDay.plusDays(2).atStartOfDay(ZoneOffset.UTC));
    }

    /** Returns whether the day is closed, so it does not need its incidences any more. */
    private boolean assessOrLog(LineServiceDayId id, Collection<ReportedIncidence> incidences, Instant now) {
        try {
            assessWithRetry(id, incidences, now);
            return retention.isOver(id.serviceDate(), now);
        } catch (RuntimeException failure) {
            log.error("The trips of the line {}/{}/{} on {} could not be assessed",
                    id.provider(), id.mapExternalId(), id.lineExternalId(), id.serviceDate(), failure);
            return false;
        }
    }

    private void assessWithRetry(LineServiceDayId id, Collection<ReportedIncidence> incidences, Instant now) {
        try {
            assess(id, incidences, now);
        } catch (ConcurrentLineServiceDayUpdateException conflict) {
            // A new timetable changed the day at the same time: read it again, once.
            assess(id, incidences, now);
        }
    }

    private void assess(LineServiceDayId id, Collection<ReportedIncidence> incidences, Instant now) {
        Optional<LineServiceDay> stored = lineServiceDayPort.findById(id);
        if (stored.isEmpty()) return;

        LineServiceDay day = stored.get();
        boolean changed = day.assess(incidences, now);
        boolean over = retention.isOver(id.serviceDate(), now);
        if (over) day.compact();
        if (changed || over) lineServiceDayPort.save(day);
    }

    /** A map, by the ids of its provider. */
    private record SourceMap(String provider, String externalId) {
    }
}
