package es.codeurjc.students.trainfyre.ingest.infrastructure.adapter.in.gtfs.gtfsstatic;

import java.io.IOException;
import java.time.DateTimeException;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Stream;

/**
 * The days that each service of a GTFS feed runs: the days of the week between two dates of {@code calendar.txt}, with the
 * days that {@code calendar_dates.txt} adds or removes. A feed may have only one of the two files.
 */
final class ServiceCalendar {

    private static final String CALENDAR_FILE = "calendar.txt";
    private static final String EXCEPTIONS_FILE = "calendar_dates.txt";
    private static final String TRIPS_FILE = "trips.txt";
    private static final String SERVICE_ID = "service_id";
    private static final String START_DATE = "start_date";
    private static final String END_DATE = "end_date";
    private static final String DATE = "date";
    private static final String EXCEPTION_TYPE = "exception_type";
    private static final String RUNS = "1";
    private static final String ADDED = "1";
    private static final String REMOVED = "2";

    private final Map<String, WeeklyService> weekly = new HashMap<>();
    private final Set<ServiceDay> addedDays = new HashSet<>();
    private final Set<ServiceDay> removedDays = new HashSet<>();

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
        boolean hasWeeks = GtfsZip.readRows(zip, CALENDAR_FILE, List.of(SERVICE_ID, START_DATE, END_DATE), calendar::readWeek);
        boolean hasExceptions = GtfsZip.readRows(zip, EXCEPTIONS_FILE, List.of(SERVICE_ID, DATE, EXCEPTION_TYPE), calendar::readException);
        if (!hasWeeks && !hasExceptions) throw new IOException("the GTFS feed has no " + CALENDAR_FILE + " nor " + EXCEPTIONS_FILE);

        return calendar;
    }

    /**
     * The last day of the feed that has trips, or empty if none has.
     *
     * @throws IOException as {@link #read}
     */
    static Optional<LocalDate> lastDayWithTrips(byte[] zip) throws IOException {
        Set<String> services = new HashSet<>();
        GtfsZip.readRows(zip, TRIPS_FILE, List.of(SERVICE_ID), trip -> services.add(trip.value(SERVICE_ID)));

        return read(zip).lastDayOf(services);
    }

    boolean runsOn(String serviceId, LocalDate day) {
        ServiceDay serviceDay = new ServiceDay(serviceId, day);
        if (addedDays.contains(serviceDay)) return true;
        if (removedDays.contains(serviceDay)) return false;

        WeeklyService service = weekly.get(serviceId);
        return service != null && service.runsOn(day);
    }

    /** The last day on which one of the services runs, or empty if none does. */
    Optional<LocalDate> lastDayOf(Set<String> serviceIds) {
        Stream<LocalDate> weeklyEnds = weekly.entrySet().stream()
                .filter(service -> serviceIds.contains(service.getKey()))
                .flatMap(service -> lastDayOf(service.getKey(), service.getValue()).stream());
        Stream<LocalDate> added = addedDays.stream().filter(day -> serviceIds.contains(day.serviceId())).map(ServiceDay::day);

        return Stream.concat(weeklyEnds, added).max(Comparator.naturalOrder());
    }

    private Optional<LocalDate> lastDayOf(String serviceId, WeeklyService service) {
        return Stream.iterate(service.end(), day -> !day.isBefore(service.start()), day -> day.minusDays(1))
                .filter(day -> runsOn(serviceId, day))
                .findFirst();
    }

    private void readWeek(CsvTable row) throws IOException {
        if (row.value(SERVICE_ID) == null) return;

        weekly.put(row.value(SERVICE_ID), new WeeklyService(daysOfWeekOf(row), dateOf(row, START_DATE), dateOf(row, END_DATE)));
    }

    private void readException(CsvTable row) throws IOException {
        if (row.value(SERVICE_ID) == null) return;

        ServiceDay serviceDay = new ServiceDay(row.value(SERVICE_ID), dateOf(row, DATE));
        if (ADDED.equals(row.value(EXCEPTION_TYPE))) addedDays.add(serviceDay);
        if (REMOVED.equals(row.value(EXCEPTION_TYPE))) removedDays.add(serviceDay);
    }

    private static Set<DayOfWeek> daysOfWeekOf(CsvTable row) {
        Set<DayOfWeek> days = EnumSet.noneOf(DayOfWeek.class);
        for (DayOfWeek day : DayOfWeek.values()) {
            if (RUNS.equals(row.value(day.name().toLowerCase(Locale.ROOT)))) days.add(day);
        }
        return days;
    }

    private static LocalDate dateOf(CsvTable row, String column) throws IOException {
        String date = row.value(column);
        try {
            return LocalDate.parse(date == null ? "" : date, DateTimeFormatter.BASIC_ISO_DATE);
        } catch (DateTimeException e) {
            throw new IOException("the GTFS calendar has a date that cannot be read: " + date, e);
        }
    }
}
