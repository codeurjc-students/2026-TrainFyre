package es.codeurjc.students.trainfyre.statistics.domain;

import org.jmolecules.ddd.annotation.ValueObject;

import java.time.Instant;
import java.time.ZoneId;

/** A quarter of the day, in order: from 0 to 6, from 6 to 12, from 12 to 18 and from 18 to 24. */
@ValueObject
public enum DayPart {

    EARLY_MORNING,
    MORNING,
    AFTERNOON,
    NIGHT;

    private static final int HOURS = 6;

    public static DayPart of(Instant instant, ZoneId zone) {
        return values()[instant.atZone(zone).getHour() / HOURS];
    }
}
