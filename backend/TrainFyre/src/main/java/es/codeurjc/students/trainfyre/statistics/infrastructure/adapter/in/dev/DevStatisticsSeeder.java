package es.codeurjc.students.trainfyre.statistics.infrastructure.adapter.in.dev;

import es.codeurjc.students.trainfyre.network.domain.event.SynchronizedLine;
import es.codeurjc.students.trainfyre.network.domain.event.TransportMapSynchronized;
import es.codeurjc.students.trainfyre.statistics.application.port.in.CreateStatisticUseCase;
import es.codeurjc.students.trainfyre.statistics.application.port.in.command.CreateStatisticCommand;
import es.codeurjc.students.trainfyre.statistics.application.port.out.StatisticPort;
import es.codeurjc.students.trainfyre.statistics.domain.Granularity;
import es.codeurjc.students.trainfyre.statistics.domain.LineTarget;
import es.codeurjc.students.trainfyre.statistics.domain.MapTarget;
import es.codeurjc.students.trainfyre.statistics.domain.StatisticKey;
import es.codeurjc.students.trainfyre.statistics.domain.StatisticTarget;
import lombok.AllArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Profile;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

import java.time.Clock;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * Development data only. Statistics need history to be worth looking at, and a fresh development database has none,
 * because the system only generates the last days. The first time it learns of a map, this fills the days since the last
 * month that is over, the last months, weeks and the last year of the map and each of its lines with made-up metrics
 * ({@link DemoMetrics}). The last days are left to the real cycle, which computes them from the real incidences.
 * <p>
 * It is a development tool and not an adapter of the system, so it carries no hexagonal annotation: it reads the
 * statistics port directly, which a primary adapter must not do.
 */
@Slf4j
@Component
@Profile("dev")
@AllArgsConstructor
public class DevStatisticsSeeder {

    static final int MONTHS = 12;
    static final int WEEKS = 8;
    static final int YEARS = 1;
    /** The ones that the cycle reviews. */
    private static final int REAL_DAYS = 7;

    private final CreateStatisticUseCase createStatisticUseCase;
    private final StatisticPort statisticPort;
    private final Clock clock;

    @EventListener
    public void onTransportMapSynchronized(TransportMapSynchronized event) {
        LocalDate today = clock.instant().atZone(event.timezone()).toLocalDate();
        List<StatisticKey> mapKeys = keysOf(new MapTarget(event.mapId()), today);

        if (statisticPort.existsByKey(mapKeys.getFirst())) return;

        List<StatisticKey> keys = new ArrayList<>(mapKeys);
        for (SynchronizedLine line : event.lines()) {
            keys.addAll(keysOf(new LineTarget(event.mapId(), line.lineId()), today));
        }

        keys.stream()
                .filter(key -> !statisticPort.existsByKey(key))
                .forEach(key -> createStatisticUseCase.execute(new CreateStatisticCommand(key, DemoMetrics.of(key))));
        log.info("Demo statistics created for the map {}/{}: {} periods", event.provider(), event.externalId(), keys.size());
    }

    /** The days go first, from the oldest: if the first one is stored, the map already has its demo statistics. */
    private static List<StatisticKey> keysOf(StatisticTarget target, LocalDate today) {
        List<StatisticKey> keys = new ArrayList<>();

        LocalDate month = Granularity.MONTH.lastPeriodOver(today);
        month.datesUntil(today.minusDays(REAL_DAYS)).forEach(day -> keys.add(new StatisticKey(target, Granularity.DAY, day)));
        for (int back = 0; back < MONTHS; back++) {
            keys.add(new StatisticKey(target, Granularity.MONTH, month.minusMonths(back)));
        }
        LocalDate week = Granularity.WEEK.lastPeriodOver(today);
        for (int back = 0; back < WEEKS; back++) {
            keys.add(new StatisticKey(target, Granularity.WEEK, week.minusWeeks(back)));
        }
        LocalDate year = Granularity.YEAR.lastPeriodOver(today);
        for (int back = 0; back < YEARS; back++) {
            keys.add(new StatisticKey(target, Granularity.YEAR, year.minusYears(back)));
        }

        return keys;
    }
}
