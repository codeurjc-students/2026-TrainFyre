package es.codeurjc.students.trainfyre.ingest.infrastructure.adapter.in.gtfs.gtfsstatic;

import java.io.IOException;
import java.time.DateTimeException;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * The days that each service of a GTFS feed runs: the days of the week between two dates of {@code calendar.txt}, with the
 * days that {@code calendar_dates.txt} adds or removes. A feed may have only one of the two files.
 */
final class ServiceCalendar {

    private static final String CALENDAR_FILE = "calendar.txt";
    private static final String EXCEPTIONS_FILE = "calendar_dates.txt";
    private static final String SERVICE_ID = "service_id";
    private static final String START_DATE = "start_date";
    private static final String END_DATE = "end_date";
    private static final String DATE = "date";
    private static final String EXCEPTION_TYPE = "exception_type";
    private static final String RUNS = "1";
    private static final String ADDED = "1";
    private static final String REMOVED = "2";

    private final Map<String, WeeklyService> weekly = new HashMap<>();
    private final Set<ServiceDay> added = new HashSet<>();
    private final Set<ServiceDay> removed = new HashSet<>();

    private record WeeklyService(Set<DayOfWeek> daysOfWeek, LocalDate start, LocalDate end) {

        private boolean runsOn(LocalDate day) {
            return daysOfWeek.contains(day.getDayOfWeek()) && !day.isBefore(start) && !day.isAfter(end);
        }
    }

    private record ServiceDay(String serviceId, LocalDate day) {
    }

    private ServiceCalendar() {
    }

    /**
     * @throws IOException if the feed has none of the two files, or one of them has no dates or one that cannot be read:
     * without them it would seem that nothing runs
     */
    static ServiceCalendar read(byte[] zip) throws IOException {
        ServiceCalendar calendar = new ServiceCalendar();
        boolean hasWeeks = GtfsZip.read(zip, CALENDAR_FILE, calendar::readWeeks);
        boolean hasExceptions = GtfsZip.read(zip, EXCEPTIONS_FILE, calendar::readExceptions);
        if (!hasWeeks && !hasExceptions) throw new IOException("the GTFS feed has no " + CALENDAR_FILE + " nor " + EXCEPTIONS_FILE);

        return calendar;
    }

    boolean runsOn(String serviceId, LocalDate day) {
        ServiceDay serviceDay = new ServiceDay(serviceId, day);
        if (added.contains(serviceDay)) return true;
        if (removed.contains(serviceDay)) return false;

        WeeklyService service = weekly.get(serviceId);
        return service != null && service.runsOn(day);
    }

    private void readWeeks(CsvTable file) throws IOException {
        file.requireColumn(SERVICE_ID, CALENDAR_FILE);
        file.requireColumn(START_DATE, CALENDAR_FILE);
        file.requireColumn(END_DATE, CALENDAR_FILE);

        while (file.next()) {
            if (file.value(SERVICE_ID) == null) continue;

            weekly.put(file.value(SERVICE_ID), new WeeklyService(daysOfWeekOf(file), dateOf(file, START_DATE), dateOf(file, END_DATE)));
        }
    }

    private void readExceptions(CsvTable file) throws IOException {
        file.requireColumn(SERVICE_ID, EXCEPTIONS_FILE);
        file.requireColumn(DATE, EXCEPTIONS_FILE);
        file.requireColumn(EXCEPTION_TYPE, EXCEPTIONS_FILE);

        while (file.next()) {
            if (file.value(SERVICE_ID) == null) continue;

            ServiceDay serviceDay = new ServiceDay(file.value(SERVICE_ID), dateOf(file, DATE));
            if (ADDED.equals(file.value(EXCEPTION_TYPE))) added.add(serviceDay);
            if (REMOVED.equals(file.value(EXCEPTION_TYPE))) removed.add(serviceDay);
        }
    }

    private static Set<DayOfWeek> daysOfWeekOf(CsvTable file) {
        Set<DayOfWeek> days = EnumSet.noneOf(DayOfWeek.class);
        for (DayOfWeek day : DayOfWeek.values()) {
            if (RUNS.equals(file.value(day.name().toLowerCase(Locale.ROOT)))) days.add(day);
        }
        return days;
    }

    private static LocalDate dateOf(CsvTable file, String column) throws IOException {
        String date = file.value(column);
        try {
            return LocalDate.parse(date == null ? "" : date, DateTimeFormatter.BASIC_ISO_DATE);
        } catch (DateTimeException e) {
            throw new IOException("the GTFS calendar has a date that cannot be read: " + date, e);
        }
    }
}
