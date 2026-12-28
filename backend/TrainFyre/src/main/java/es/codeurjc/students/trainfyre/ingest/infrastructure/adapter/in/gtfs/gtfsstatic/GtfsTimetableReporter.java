package es.codeurjc.students.trainfyre.ingest.infrastructure.adapter.in.gtfs.gtfsstatic;

import es.codeurjc.students.trainfyre.ingest.application.port.in.ReportMapTimetableUseCase;
import es.codeurjc.students.trainfyre.ingest.application.port.in.ReportTimetableUseCase;
import es.codeurjc.students.trainfyre.ingest.domain.NetworkMapReported;
import es.codeurjc.students.trainfyre.ingest.domain.TimetableReported;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.Map;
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
        try {
            new GtfsTimetableReader(mappings.get(provider), maps, importedAt).read(zip).forEach(this::report);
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
}
