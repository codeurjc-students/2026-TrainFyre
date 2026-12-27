package es.codeurjc.students.trainfyre.statistics.domain;

import org.jmolecules.ddd.annotation.ValueObject;

import java.time.Duration;
import java.util.Arrays;

/**
 * How late a trip arrived, in the minutes that the punctuality can be measured with. Each band includes its limit, and the
 * first one also has the trips that were early.
 */
@ValueObject
public enum DelayBand {

    UP_TO_3(Duration.ofMinutes(3)),
    UP_TO_5(Duration.ofMinutes(5)),
    UP_TO_10(Duration.ofMinutes(10)),
    UP_TO_15(Duration.ofMinutes(15)),
    OVER_15(Duration.ofSeconds(Long.MAX_VALUE));

    private final Duration limit;

    DelayBand(Duration limit) {
        this.limit = limit;
    }

    public static DelayBand of(Duration delay) {
        return Arrays.stream(values())
                .filter(band -> delay.compareTo(band.limit) <= 0)
                .findFirst()
                .orElse(OVER_15);
    }
}
