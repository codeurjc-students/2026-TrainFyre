package es.codeurjc.students.trainfyre.statistics.infrastructure.adapter.in.web.response;

import es.codeurjc.students.trainfyre.statistics.domain.DelayBand;
import es.codeurjc.students.trainfyre.statistics.domain.Punctuality;
import es.codeurjc.students.trainfyre.statistics.domain.Severity;

import java.time.Duration;
import java.util.EnumMap;
import java.util.Map;

/**
 * The figures of the punctuality as the API shows them.
 *
 * @param known the trips that count, which are the cancelled ones and the ones whose delay is known
 * @param onTimePercentage {@code null} if less than half of the trips are known
 * @param meanLateness the mean delay of the ones that were not on time, or {@code null} if there is none or it is not known
 * @param delays how many trips had each delay, with all of them
 * @param affected how many trips that were not cancelled met an incidence of each severity, with all of them
 * @param servicePercentage {@code null} without trips
 * @param reliability the score, which is {@code null} if the punctuality is
 */
public record PunctualityFiguresResponse(int trips, int known, int onTime, int cancelled, Integer onTimePercentage,
                                         Duration meanLateness, Map<DelayBand, Integer> delays,
                                         Map<Severity, Integer> affected, Integer servicePercentage, Integer reliability) {

    public static PunctualityFiguresResponse from(Punctuality punctuality) {
        Map<DelayBand, Integer> delays = new EnumMap<>(DelayBand.class);
        for (DelayBand band : DelayBand.values()) delays.put(band, punctuality.delays().getOrDefault(band, 0));
        Map<Severity, Integer> affected = new EnumMap<>(Severity.class);
        for (Severity severity : Severity.values()) affected.put(severity, punctuality.affected().getOrDefault(severity, 0));

        return new PunctualityFiguresResponse(punctuality.trips(), punctuality.known(), punctuality.onTime(), punctuality.cancelled(),
                punctuality.onTimePercentage().orElse(null), punctuality.meanLateness().orElse(null), delays,
                affected, punctuality.servicePercentage().orElse(null), punctuality.reliability().orElse(null));
    }
}
