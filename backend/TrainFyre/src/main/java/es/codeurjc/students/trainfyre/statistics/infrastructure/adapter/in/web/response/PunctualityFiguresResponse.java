package es.codeurjc.students.trainfyre.statistics.infrastructure.adapter.in.web.response;

import es.codeurjc.students.trainfyre.statistics.domain.DelayBand;
import es.codeurjc.students.trainfyre.statistics.domain.Punctuality;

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
 */
public record PunctualityFiguresResponse(int trips, int known, int onTime, int cancelled, Integer onTimePercentage,
                                         Duration meanLateness, Map<DelayBand, Integer> delays) {

    public static PunctualityFiguresResponse from(Punctuality punctuality) {
        Map<DelayBand, Integer> delays = new EnumMap<>(DelayBand.class);
        for (DelayBand band : DelayBand.values()) delays.put(band, punctuality.delays().getOrDefault(band, 0));

        return new PunctualityFiguresResponse(punctuality.trips(), punctuality.known(), punctuality.onTime(), punctuality.cancelled(),
                punctuality.onTimePercentage().orElse(null), punctuality.meanLateness().orElse(null), delays);
    }
}
