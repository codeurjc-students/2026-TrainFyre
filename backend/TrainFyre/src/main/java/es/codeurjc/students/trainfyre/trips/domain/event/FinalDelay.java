package es.codeurjc.students.trainfyre.trips.domain.event;

import org.jmolecules.ddd.annotation.ValueObject;

import java.time.Duration;
import java.util.Objects;

/**
 * How late a trip was at the end.
 *
 * @param delay negative if it was early
 * @throws NullPointerException if any value is {@code null}
 */
@ValueObject
public record FinalDelay(Duration delay, DelaySource source) {

    public FinalDelay {
        Objects.requireNonNull(delay, "delay should not be null");
        Objects.requireNonNull(source, "source should not be null");
    }

    public boolean isForecast() {
        return source == DelaySource.FORECAST;
    }

    public static FinalDelay measured(Duration delay) {
        return new FinalDelay(delay, DelaySource.MEASURED);
    }

    public static FinalDelay forecast(Duration delay) {
        return new FinalDelay(delay, DelaySource.FORECAST);
    }
}
