package es.codeurjc.students.trainfyre.trips.application.service;

import es.codeurjc.students.trainfyre.trips.application.port.in.CloseServiceDaysUseCase;
import es.codeurjc.students.trainfyre.trips.application.port.out.LineServiceDayPublisherPort;
import es.codeurjc.students.trainfyre.trips.application.port.out.TripPort;
import es.codeurjc.students.trainfyre.trips.domain.LineDay;
import es.codeurjc.students.trainfyre.trips.domain.ServiceDaySummary;
import es.codeurjc.students.trainfyre.trips.domain.Trip;
import es.codeurjc.students.trainfyre.trips.domain.TripRetention;
import es.codeurjc.students.trainfyre.trips.domain.event.LineServiceDaySynchronized;
import es.codeurjc.students.trainfyre.trips.domain.event.TripSummary;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.jmolecules.architecture.cqrs.CommandHandler;
import org.springframework.stereotype.Service;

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
        List<LineDay> onlyForItsDay = new ArrayList<>();
        int deleted = 0;
        boolean over = true;

        for (LineDay line : lines) {
            try {
                List<Trip> stored = tripPort.findAllOf(line);
                over &= stored.stream().allMatch(trip -> trip.isOver(now));
                LineServiceDaySynchronized event = LineServiceDaySynchronized.of(line, stored);
                publisher.publish(event);
                trips.addAll(event.trips());
                if (!kept) deleted += delete(line);
                else if (!stored.stream().allMatch(Trip::isDetailKept)) onlyForItsDay.add(line);
            } catch (RuntimeException failure) {
                over = false;
                log.error("The trips of the line {}/{} on {} could not be closed", day.map(), line.lineExternalId(), day.serviceDate(), failure);
            }
        }
        if (over) {
            logSummary(day, ServiceDaySummary.of(trips));
            deleted += onlyForItsDay.stream().mapToInt(this::delete).sum();
        }

        return deleted;
    }

    /** Returns how many trips were deleted; the next run tries again the ones that could not be. */
    private int delete(LineDay line) {
        try {
            return tripPort.deleteAllOf(line);
        } catch (RuntimeException failure) {
            log.error("The trips of the line {}/{}/{} on {} could not be deleted",
                    line.provider(), line.mapExternalId(), line.lineExternalId(), line.serviceDate(), failure);
            return 0;
        }
    }

    /** Only once, and only of the last day that is over. The days come from the newest to the oldest. */
    private void logSummary(MapDay day, ServiceDaySummary summary) {
        LocalDate last = summarisedDays.get(day.map());
        if (last != null && !day.serviceDate().isAfter(last)) return;

        summarisedDays.put(day.map(), day.serviceDate());
        if (summary.maxDelay() == null) {
            log.info("The day {} of the map {} is over: {} trips, {} cancelled, no delay is known",
                    day.serviceDate(), day.map(), summary.trips(), summary.cancelled());
        } else {
            log.info("The day {} of the map {} is over: {} trips, {} measured, {} forecast, {} cancelled, median delay {}, maximum delay {}",
                    day.serviceDate(), day.map(), summary.trips(), summary.measured(), summary.forecast(), summary.cancelled(),
                    summary.medianDelay(), summary.maxDelay());
        }
    }

    /** A day of a map, by the ids of its provider. */
    private record MapDay(String map, LocalDate serviceDate) {

        static MapDay of(LineDay line) {
            return new MapDay(line.provider() + "/" + line.mapExternalId(), line.serviceDate());
        }
    }
}
