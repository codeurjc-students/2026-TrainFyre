package es.codeurjc.students.trainfyre.trips.domain;

import org.jmolecules.ddd.annotation.ValueObject;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;

/**
 * How many days the trips are kept with all their stops, besides the current one.
 *
 * @throws IllegalArgumentException if {@code detailDays} is not positive
 */
@ValueObject
public record TripRetention(int detailDays) {

    public TripRetention {
        if (detailDays <= 0) throw new IllegalArgumentException("detailDays should be positive");
    }

    /** The oldest service day whose trips are still kept at an instant. */
    public LocalDate firstDayKept(Instant now) {
        return LocalDate.ofInstant(now, ZoneOffset.UTC).minusDays(detailDays);
    }
}
