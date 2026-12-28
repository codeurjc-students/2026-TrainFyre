package es.codeurjc.students.trainfyre.ingest.infrastructure.adapter.in.gtfs.gtfsstatic;

import es.codeurjc.students.trainfyre.ingest.application.port.in.ReportMapTimetableUseCase;
import es.codeurjc.students.trainfyre.ingest.application.port.in.ReportTimetableUseCase;
import es.codeurjc.students.trainfyre.ingest.domain.MapTimetableReported;
import es.codeurjc.students.trainfyre.ingest.domain.NetworkMapReported;
import es.codeurjc.students.trainfyre.ingest.domain.ReportedLine;
import es.codeurjc.students.trainfyre.ingest.domain.TimetableReported;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

/** Reports the timetable of the providers that have a {@link GtfsTimetableMapping}. */
@Slf4j
@Component
@Profile({"dev", "prod"})
public class GtfsTimetableReporter {

    private final ReportTimetableUseCase reportTimetableUseCase;
    private final ReportMapTimetableUseCase reportMapTimetableUseCase;
    private final Map<String, GtfsTimetableMapping> mappings;
    private final Clock clock;

    public GtfsTimetableReporter(
            ReportTimetableUseCase reportTimetableUseCase, ReportMapTimetableUseCase reportMapTimetableUseCase,
            List<GtfsTimetableMapping> mappings, Clock clock) {
        this.reportTimetableUseCase = reportTimetableUseCase;
        this.reportMapTimetableUseCase = reportMapTimetableUseCase;
        this.mappings = mappings.stream().collect(Collectors.toMap(GtfsTimetableMapping::provider, Function.identity()));
        this.clock = clock;
    }

    public boolean hasTimetable(String provider) {
        return mappings.containsKey(provider);
    }

    /** Returns whether the timetable could be read; a provider that has none has nothing to read. */
    public boolean report(String provider, List<NetworkMapReported> maps, byte[] zip) {
        if (!hasTimetable(provider)) return true;

        Instant importedAt = clock.instant();
        Map<String, Set<LocalDate>> daysByMap = new HashMap<>();
        try {
            new GtfsTimetableReader(mappings.get(provider), maps, importedAt).read(zip).forEach(report -> {
                report(report);
                daysByMap.computeIfAbsent(report.mapExternalId(), _ -> new HashSet<>()).add(report.serviceDate());
            });
            maps.stream()
                    .filter(map -> daysByMap.containsKey(map.externalId()))
                    .forEach(map -> reportLines(map, importedAt, daysByMap.get(map.externalId())));
            return true;
        } catch (IOException | RuntimeException e) {
            log.warn("The {} timetable could not be translated", provider, e);
            return false;
        }
    }

    private void report(TimetableReported report) {
        try {
            reportTimetableUseCase.execute(report);
        } catch (RuntimeException e) {
            log.warn("The {} timetable of the line {}/{} on {} could not be reported",
                    report.provider(), report.mapExternalId(), report.lineExternalId(), report.serviceDate(), e);
        }
    }

    /** Tells which lines the timetable has, so the ones that it has lost are withdrawn. */
    private void reportLines(NetworkMapReported map, Instant importedAt, Set<LocalDate> days) {
        try {
            Set<String> lines = map.lines().stream().map(ReportedLine::externalId).collect(Collectors.toSet());
            reportMapTimetableUseCase.execute(new MapTimetableReported(
                    map.provider(), map.externalId(), lines, map.description().timezone(), importedAt, days));
        } catch (RuntimeException e) {
            log.warn("The lines of the {} timetable of the map {} could not be reported", map.provider(), map.externalId(), e);
        }
    }
}
