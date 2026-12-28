package es.codeurjc.students.trainfyre.trips.application.service;

import es.codeurjc.students.trainfyre.trips.application.port.in.CloseServiceDaysUseCase;
import es.codeurjc.students.trainfyre.trips.application.port.out.LineServiceDayPublisherPort;
import es.codeurjc.students.trainfyre.trips.application.port.out.TripPort;
import es.codeurjc.students.trainfyre.trips.domain.LineDay;
import es.codeurjc.students.trainfyre.trips.domain.ServiceDaySummary;
import es.codeurjc.students.trainfyre.trips.domain.TripRetention;
import es.codeurjc.students.trainfyre.trips.domain.event.LineServiceDaySynchronized;
import es.codeurjc.students.trainfyre.trips.domain.event.TripSummary;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.jmolecules.architecture.cqrs.CommandHandler;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;

/**
 * Every stored day is published again, not only the last one, so what a stop of the application left behind is told later. The
 * trips of a day are only deleted once they have been published. A line that fails is logged and does not stop the others; the
 * next run tries again.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class CloseServiceDaysService implements CloseServiceDaysUseCase {

    /** How long after its last planned arrival a day is over, so the late trains have arrived. */
    private static final Duration MARGIN = Duration.ofHours(3);

    private final TripPort tripPort;
    private final LineServiceDayPublisherPort publisher;
    private final TripRetention retention;
    /** The last day of each map whose summary has been written in the log. */
    private final Map<String, LocalDate> summarisedDays = new ConcurrentHashMap<>();

    @CommandHandler
    @Override
    public Integer execute(Instant now) {
        return tripPort.findLineDays().stream()
                .collect(Collectors.groupingBy(
                        MapDay::of, () -> new TreeMap<>(Comparator.comparing(MapDay::serviceDate).reversed().thenComparing(MapDay::map)),
                        Collectors.toList()))
                .entrySet().stream()
                .mapToInt(day -> close(day.getKey(), day.getValue(), now))
                .sum();
    }

    /** Returns how many trips were deleted. */
    private int close(MapDay day, List<LineDay> lines, Instant now) {
        boolean kept = !day.serviceDate().isBefore(retention.firstDayKept(now));
        List<TripSummary> trips = new ArrayList<>();
        int deleted = 0;
        boolean complete = true;

        for (LineDay line : lines) {
            try {
                LineServiceDaySynchronized event = LineServiceDaySynchronized.of(line, tripPort.findAllOf(line));
                publisher.publish(event);
                trips.addAll(event.trips());
                if (!kept) deleted += tripPort.deleteAllOf(line);
            } catch (RuntimeException failure) {
                complete = false;
                log.error("The trips of the line {}/{} on {} could not be closed", day.map(), line.lineExternalId(), day.serviceDate(), failure);
            }
        }
        if (complete && isOver(trips, now)) logSummary(day, ServiceDaySummary.of(trips));

        return deleted;
    }

    private static boolean isOver(List<TripSummary> trips, Instant now) {
        return trips.stream().map(TripSummary::arrival).max(Comparator.naturalOrder())
                .filter(lastArrival -> lastArrival.plus(MARGIN).isBefore(now))
                .isPresent();
    }

    /** Only once, and only of the last day that is over. The days come from the newest to the oldest. */
    private void logSummary(MapDay day, ServiceDaySummary summary) {
        LocalDate last = summarisedDays.get(day.map());
        if (last != null && !day.serviceDate().isAfter(last)) return;

        summarisedDays.put(day.map(), day.serviceDate());
        log.info("The day {} of the map {} is over: {} trips, {} measured, {} forecast, {} cancelled, median delay {}, maximum delay {}",
                day.serviceDate(), day.map(), summary.trips(), summary.measured(), summary.forecast(), summary.cancelled(),
                summary.medianDelay(), summary.maxDelay());
    }

    /** A day of a map, by the ids of its provider. */
    private record MapDay(String map, LocalDate serviceDate) {

        static MapDay of(LineDay line) {
            return new MapDay(line.provider() + "/" + line.mapExternalId(), line.serviceDate());
        }
    }
}
