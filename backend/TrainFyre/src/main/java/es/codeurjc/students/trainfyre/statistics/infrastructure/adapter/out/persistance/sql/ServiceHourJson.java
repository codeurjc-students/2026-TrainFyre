package es.codeurjc.students.trainfyre.statistics.infrastructure.adapter.out.persistance.sql;

import es.codeurjc.students.trainfyre.statistics.domain.DelayBand;
import es.codeurjc.students.trainfyre.statistics.domain.DelayTotal;
import es.codeurjc.students.trainfyre.statistics.domain.ServiceHour;
import es.codeurjc.students.trainfyre.statistics.domain.Severity;

import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/** An hour as it is written in the JSON column of a stored service day. */
public record ServiceHourJson(Instant start, int planned, int cancelled, int withSkippedCalls,
                              Map<Severity, Integer> affected, Map<DelayBand, Integer> delays, int forecastDelays,
                              Map<DelayBand, Duration> totalDelays) {

    public static ServiceHourJson from(ServiceHour hour) {
        return new ServiceHourJson(hour.start(), hour.planned(), hour.cancelled(), hour.withSkippedCalls(),
                hour.affected(), each(hour.delays(), DelayTotal::trips), hour.forecastDelays(), each(hour.delays(), DelayTotal::total));
    }

    private static <T> Map<DelayBand, T> each(Map<DelayBand, DelayTotal> delays, Function<DelayTotal, T> value) {
        return delays.entrySet().stream().collect(Collectors.toMap(Map.Entry::getKey, delay -> value.apply(delay.getValue())));
    }

    public ServiceHour toDomain() {
        return new ServiceHour(start, planned, cancelled, withSkippedCalls, affected,
                delays.entrySet().stream().collect(Collectors.toMap(Map.Entry::getKey,
                        delay -> new DelayTotal(delay.getValue(), totalDelays.get(delay.getKey())))),
                forecastDelays);
    }
}
