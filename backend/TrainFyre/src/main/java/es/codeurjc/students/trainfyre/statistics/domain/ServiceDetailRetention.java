package es.codeurjc.students.trainfyre.statistics.domain;

import org.jmolecules.ddd.annotation.ValueObject;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;

/**
 * How many days the trips of a service day are kept one by one, besides the current day, before they are summed up.
 *
 * @throws IllegalArgumentException if they are less than the days that the statistics review, because the incidences of those
 * days can still change
 */
@ValueObject
public record ServiceDetailRetention(int days) {

    private static final int MIN_DAYS = 7;

    public ServiceDetailRetention {
        if (days < MIN_DAYS) throw new IllegalArgumentException("the detail of the service should be kept 7 days at least: " + days);
    }

    public boolean isOver(LocalDate serviceDate, Instant now) {
        return serviceDate.isBefore(LocalDate.ofInstant(now, ZoneOffset.UTC).minusDays(days));
    }
}
