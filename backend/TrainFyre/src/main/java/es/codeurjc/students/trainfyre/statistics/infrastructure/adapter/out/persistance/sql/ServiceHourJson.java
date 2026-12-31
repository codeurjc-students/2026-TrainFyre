package es.codeurjc.students.trainfyre.statistics.infrastructure.adapter.out.persistance.sql;

import es.codeurjc.students.trainfyre.statistics.domain.DelayBand;
import es.codeurjc.students.trainfyre.statistics.domain.ServiceHour;
import es.codeurjc.students.trainfyre.statistics.domain.Severity;

import java.time.Duration;
import java.time.Instant;
import java.util.Map;

/** An hour as it is written in the JSON column of a stored service day. */
public record ServiceHourJson(Instant start, int planned, int cancelled, int cancelledUnaffected, int withSkippedCalls,
                              Map<Severity, Integer> affected, Map<DelayBand, Integer> delays, int forecastDelays,
                              Map<DelayBand, Duration> totalDelays) {

    public static ServiceHourJson from(ServiceHour hour) {
        return new ServiceHourJson(hour.start(), hour.planned(), hour.cancelled(), hour.cancelledUnaffected(), hour.withSkippedCalls(),
                hour.affected(), hour.delays(), hour.forecastDelays(), hour.totalDelays());
    }

    public ServiceHour toDomain() {
        return new ServiceHour(
                start, planned, cancelled, cancelledUnaffected, withSkippedCalls, affected, delays, forecastDelays, totalDelays);
    }
}
