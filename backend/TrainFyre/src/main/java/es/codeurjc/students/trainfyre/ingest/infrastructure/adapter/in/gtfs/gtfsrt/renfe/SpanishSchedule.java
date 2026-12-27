package es.codeurjc.students.trainfyre.ingest.infrastructure.adapter.in.gtfs.gtfsrt.renfe;

import java.time.DateTimeException;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.Month;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Reads when a Spanish notice says something applies, because Renfe publishes the dates only in the text of the
 * alert and gives the feed an active period that merely starts when the alert was published.
 * <ul>
 *   <li>Days: a range ({@code del 5 al 8 de diciembre}, {@code del 12 de noviembre al 14 de diciembre}), a list
 *   ({@code los días 5, 6, 7 y 8 de diciembre}, {@code el 5 de diciembre}), an opening
 *   ({@code a partir del 30 de noviembre}, {@code desde el día 3 de febrero}) or a closing
 *   ({@code hasta el 14 de diciembre}, also if the text says since when).</li>
 *   <li>Hours of those days: {@code desde inicio de servicio}, {@code desde las 22:00}, {@code hasta las 08:00},
 *   {@code de 22:00 a 05:00}. Without hours, each day lasts all day.</li>
 * </ul>
 * Each day is a window; days that touch each other are joined. Times are only read when the text has days, so
 * the departure time of a delayed train is not taken for a schedule. A text with no days has no windows.
 */
final class SpanishSchedule {

    /** The first Cercanías trains of Madrid leave about this time. */
    private static final LocalTime SERVICE_START = LocalTime.of(5, 0);
    private static final int MAX_DAYS = 366;
    private static final int MONTHS_BACK_BEFORE_NEXT_YEAR = 3;

    private static final String DAY = "(\\d{1,2})";
    private static final String MONTH = "(enero|febrero|marzo|abril|mayo|junio|julio|agosto|septiembre|setiembre|octubre|noviembre|diciembre)";
    private static final String OF = "\\s+de\\s+";
    private static final String YEAR = "(?:" + OF + "(\\d{4}))?";
    private static final String TIME = "(\\d{1,2})[:.](\\d{2})";

    private static final Pattern RANGE = Pattern.compile(
            "\\bdel\\s+" + DAY + "(?:" + OF + MONTH + ")?\\s+al\\s+" + DAY + OF + MONTH + YEAR);
    private static final Pattern LIST = Pattern.compile(
            "\\b(?:los\\s++d[ií]as|el(?:\\s++d[ií]a)?+)\\s++(\\d{1,2}(?:\\s*+[,ye]\\s*+\\d{1,2})*+)" + OF + MONTH + YEAR);
    private static final Pattern OPENING = Pattern.compile(
            "\\ba\\s+partir\\s+del?\\s+(?:d[ií]a\\s+)?" + DAY + OF + MONTH + YEAR);
    private static final Pattern SINCE = Pattern.compile(
            "\\bdesde\\s+el\\s+(?:d[ií]a\\s+)?" + DAY + OF + MONTH + YEAR);
    private static final Pattern CLOSING = Pattern.compile(
            "\\bhasta\\s+el\\s+(?:d[ií]a\\s+)?" + DAY + OF + MONTH + YEAR);

    private static final Pattern FROM_SERVICE_START = Pattern.compile("\\bdesde\\s+(?:el\\s+)?(?:inicio|comienzo)\\s+(?:del?\\s+)?servicio");
    private static final Pattern BETWEEN_TIMES = Pattern.compile("\\bde\\s+" + TIME + "(?:\\s*+h)?+\\s++a\\s+(?:las\\s+)?" + TIME);
    private static final Pattern FROM_TIME = Pattern.compile("\\b(?:desde|a\\s+partir\\s+de)\\s+las\\s+" + TIME);
    private static final Pattern UNTIL_TIME = Pattern.compile("\\bhasta\\s+las\\s+" + TIME);

    private static final Map<String, Month> MONTHS = months();

    private SpanishSchedule() {
    }

    /**
     * The windows the text announces, in order, or none if it has no days. The year of a day that does not say it
     * is the one of {@code publishedAt}, or the next one if that would put it more than a few months before.
     */
    static List<TimeWindow> windowsIn(String text, ZonedDateTime publishedAt, ZoneId zone) {
        String lowerCase = text.toLowerCase(Locale.ROOT);
        LocalDate reference = publishedAt.toLocalDate();

        try {
            return windows(lowerCase, publishedAt, reference, zone);
        } catch (DateTimeException | NumberFormatException e) {
            return List.of();
        }
    }

    private static List<TimeWindow> windows(String text, ZonedDateTime publishedAt, LocalDate reference, ZoneId zone) {
        Hours hours = hoursIn(text);

        Matcher range = RANGE.matcher(text);
        if (range.find()) return days(rangeOf(range, reference), hours, zone);

        Matcher opening = OPENING.matcher(text);
        if (opening.find()) return List.of(windowFrom(opening, hours, reference, zone));

        Matcher closing = CLOSING.matcher(text);
        if (closing.find()) {
            LocalDate day = date(closing.group(1), closing.group(2), closing.group(3), reference);
            return List.of(new TimeWindow(publishedAt, endOf(day, hours, hours.from(), zone)));
        }

        Matcher since = SINCE.matcher(text);
        if (since.find()) return List.of(windowFrom(since, hours, reference, zone));

        Matcher list = LIST.matcher(text);
        if (list.find()) return days(listOf(list, reference), hours, zone);

        return List.of();
    }

    /** From the day of the opening, with no known end. */
    private static TimeWindow windowFrom(Matcher opening, Hours hours, LocalDate reference, ZoneId zone) {
        LocalDate day = date(opening.group(1), opening.group(2), opening.group(3), reference);
        return new TimeWindow(day.atTime(hours.from()).atZone(zone), null);
    }

    private static List<LocalDate> rangeOf(Matcher range, LocalDate reference) {
        LocalDate last = date(range.group(3), range.group(4), range.group(5), reference);
        LocalDate first = range.group(2) == null
                ? last.withDayOfMonth(Integer.parseInt(range.group(1)))
                : date(range.group(1), range.group(2), range.group(5), reference);
        if (first.isAfter(last)) {
            first = range.group(2) == null ? first.minusMonths(1) : first.minusYears(1);
        }

        List<LocalDate> days = new ArrayList<>();
        for (LocalDate day = first; !day.isAfter(last) && days.size() < MAX_DAYS; day = day.plusDays(1)) {
            days.add(day);
        }
        return days;
    }

    private static List<LocalDate> listOf(Matcher list, LocalDate reference) {
        Set<LocalDate> days = new LinkedHashSet<>();
        Matcher number = Pattern.compile("\\d{1,2}").matcher(list.group(1));
        while (number.find()) {
            days.add(date(number.group(), list.group(2), list.group(3), reference));
        }
        return List.copyOf(days);
    }

    private static LocalDate date(String day, String month, String year, LocalDate reference) {
        Month monthOfYear = MONTHS.get(month);
        if (year != null) return LocalDate.of(Integer.parseInt(year), monthOfYear, Integer.parseInt(day));

        LocalDate candidate = LocalDate.of(reference.getYear(), monthOfYear, Integer.parseInt(day));

        return candidate.isBefore(reference.minusMonths(MONTHS_BACK_BEFORE_NEXT_YEAR)) ? candidate.plusYears(1) : candidate;
    }

    private static List<TimeWindow> days(List<LocalDate> days, Hours hours, ZoneId zone) {
        List<TimeWindow> windows = new ArrayList<>();

        for (LocalDate day : days) {
            ZonedDateTime start = day.atTime(hours.from()).atZone(zone);
            ZonedDateTime end = endOf(day, hours, hours.from(), zone);
            TimeWindow previous = windows.isEmpty() ? null : windows.getLast();
            if (previous != null && previous.end().equals(start)) {
                windows.set(windows.size() - 1, new TimeWindow(previous.start(), end));
            } else {
                windows.add(new TimeWindow(start, end));
            }
        }

        return windows;
    }

    private static ZonedDateTime endOf(LocalDate day, Hours hours, LocalTime from, ZoneId zone) {
        if (hours.until() == null) return day.plusDays(1).atStartOfDay(zone);

        ZonedDateTime end = day.atTime(hours.until()).atZone(zone);

        return end.isAfter(day.atTime(from).atZone(zone)) ? end : end.plusDays(1);
    }

    private static Hours hoursIn(String text) {
        LocalTime from = LocalTime.MIDNIGHT;
        LocalTime until = null;

        Matcher between = BETWEEN_TIMES.matcher(text);
        if (between.find()) {
            return new Hours(time(between, 1), time(between, 3));
        }
        if (FROM_SERVICE_START.matcher(text).find()) from = SERVICE_START;
        Matcher fromTime = FROM_TIME.matcher(text);
        if (fromTime.find()) from = time(fromTime, 1);
        Matcher untilTime = UNTIL_TIME.matcher(text);
        if (untilTime.find()) until = time(untilTime, 1);

        return new Hours(from, until);
    }

    private static LocalTime time(Matcher matcher, int firstGroup) {
        return LocalTime.of(Integer.parseInt(matcher.group(firstGroup)), Integer.parseInt(matcher.group(firstGroup + 1)));
    }

    private static Map<String, Month> months() {
        return Map.ofEntries(
                Map.entry("enero", Month.JANUARY), Map.entry("febrero", Month.FEBRUARY), Map.entry("marzo", Month.MARCH),
                Map.entry("abril", Month.APRIL), Map.entry("mayo", Month.MAY), Map.entry("junio", Month.JUNE),
                Map.entry("julio", Month.JULY), Map.entry("agosto", Month.AUGUST), Map.entry("septiembre", Month.SEPTEMBER),
                Map.entry("setiembre", Month.SEPTEMBER), Map.entry("octubre", Month.OCTOBER),
                Map.entry("noviembre", Month.NOVEMBER), Map.entry("diciembre", Month.DECEMBER));
    }

    /** The time of the day each day starts and ends; {@code until} is {@code null} when it lasts to the end of the day. */
    private record Hours(LocalTime from, LocalTime until) {
    }
}
