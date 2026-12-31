package es.codeurjc.students.trainfyre.statistics.domain;

import org.jmolecules.ddd.annotation.ValueObject;

import java.time.ZoneId;
import java.util.Collection;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * How the trips of a map or a line arrived in a period: all of them, and the ones that should leave in each part of the day. Every
 * part is there, although it has no trips.
 *
 * @param key what it is about and its period
 */
@ValueObject
public record PunctualityReport(StatisticKey key, Punctuality whole, Map<DayPart, Punctuality> byDayPart) {

    public PunctualityReport {
        Objects.requireNonNull(key, "key should not be null");
        byDayPart = Map.copyOf(byDayPart);
    }

    /**
     * @param zone the one of the map, which its hours follow
     * @throws NullPointerException if any argument is {@code null}
     */
    public static PunctualityReport of(StatisticKey key, Collection<LineServiceDay> days, ZoneId zone) {
        Objects.requireNonNull(zone, "zone should not be null");
        List<ServiceHour> hours = days.stream().flatMap(day -> day.hourlySummary().stream()).toList();
        Map<DayPart, Punctuality> byDayPart = new EnumMap<>(DayPart.class);

        for (DayPart part : DayPart.values()) {
            byDayPart.put(part, Punctuality.of(hours.stream().filter(hour -> DayPart.of(hour.start(), zone) == part).toList()));
        }

        return new PunctualityReport(key, Punctuality.of(hours), byDayPart);
    }
}
