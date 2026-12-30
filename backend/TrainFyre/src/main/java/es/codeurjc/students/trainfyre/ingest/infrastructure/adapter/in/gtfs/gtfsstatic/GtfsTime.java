package es.codeurjc.students.trainfyre.ingest.infrastructure.adapter.in.gtfs.gtfsstatic;

import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * An hour of a GTFS timetable, which passes 24 in the trips that end after midnight ({@code 25:09:00}). GTFS counts it from
 * twelve hours before the noon of the service day, and not from midnight, because on the days that the clock changes both
 * differ in an hour.
 */
record GtfsTime(int seconds) {

    private static final Pattern TIME = Pattern.compile("(\\d{1,3}):([0-5]\\d):([0-5]\\d)");
    private static final int HOURS_FROM_THE_START_TO_NOON = 12;
    private static final int SECONDS_OF_A_MINUTE = 60;
    private static final int MINUTES_OF_AN_HOUR = 60;

    /**
     * @throws IllegalArgumentException if the text is {@code null} or not an hour with minutes and seconds
     */
    static GtfsTime parse(String text) {
        Matcher time = TIME.matcher(text == null ? "" : text);
        if (!time.matches()) throw new IllegalArgumentException("not a GTFS time: " + text);

        int minutes = Integer.parseInt(time.group(1)) * MINUTES_OF_AN_HOUR + Integer.parseInt(time.group(2));
        return new GtfsTime(minutes * SECONDS_OF_A_MINUTE + Integer.parseInt(time.group(3)));
    }

    /** The hour and the minute, which also pass 24. */
    @Override
    public String toString() {
        int minutes = seconds / SECONDS_OF_A_MINUTE;

        return "%02d:%02d".formatted(minutes / MINUTES_OF_AN_HOUR, minutes % MINUTES_OF_AN_HOUR);
    }

    Instant on(LocalDate serviceDate, ZoneId timezone) {
        return serviceDate.atTime(LocalTime.NOON).atZone(timezone)
                .minusHours(HOURS_FROM_THE_START_TO_NOON)
                .plusSeconds(seconds)
                .toInstant();
    }
}
