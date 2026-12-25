package es.codeurjc.students.trainfyre.statistics.domain;

import es.codeurjc.students.trainfyre.common.domain.Occurrence;

import java.time.Duration;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

/**
 * Computes what happened in a day from the incidences that touched it, following these rules:
 * <ul>
 *   <li>The day is the one of the zone of the map: from its midnight to the next one, so a day can last 23 or 25
 *   hours when the clocks change.</li>
 *   <li>An incidence is counted, by severity and cause, on every day it occupies: the day it starts, and each later
 *   day it is still going on. One without duration is counted only on the day it starts.</li>
 *   <li>Only an incidence that disturbs the service for a while has the rest of the figures: one with a duration that
 *   is not {@link Severity#INFORMATIONAL}. A notice can apply to several days without affecting any train.</li>
 *   <li>The hour and the weekday it starts are counted only on the day it starts, because they say when it began.</li>
 *   <li>Durations only count the time that falls inside the day, whatever the incidence lasts or when it started, so a
 *   day never holds more time than it has and only what already happened is kept. The affected time counts the time
 *   of several incidences at once only once.</li>
 * </ul>
 */
public final class IncidenceMetricsCalculator {

    private IncidenceMetricsCalculator() {
    }

    /**
     * @param incidences the incidences that may touch the day; those that do not are ignored
     * @throws NullPointerException if an argument, or an incidence, is {@code null}
     */
    public static IncidenceMetrics calculate(Collection<IncidenceDetails> incidences, LocalDate day, ZoneId zone) {
        Objects.requireNonNull(incidences, "incidences should not be null");
        Objects.requireNonNull(day, "day should not be null");
        Objects.requireNonNull(zone, "zone should not be null");
        List<IncidenceDetails> checked = List.copyOf(incidences);

        ZonedDateTime dayStart = day.atStartOfDay(zone);
        ZonedDateTime dayEnd = day.plusDays(1).atStartOfDay(zone);
        Tally tally = new Tally(zone);
        List<Span> spans = new ArrayList<>();

        for (IncidenceDetails incidence : checked) {
            boolean startsToday = startsInside(incidence, dayStart, dayEnd);
            Optional<Span> span = clip(incidence.occurrence(), dayStart, dayEnd);

            if (span.isPresent() || startsToday) tally.addOccupying(incidence);
            if (!disturbsTheService(incidence)) continue;
            if (startsToday) tally.addStart(incidence);
            span.ifPresent(spans::add);
        }

        return tally.toMetrics(spans);
    }

    private static boolean disturbsTheService(IncidenceDetails incidence) {
        return !incidence.occurrence().isInstantaneous() && incidence.classification().severity() != Severity.INFORMATIONAL;
    }

    private static boolean startsInside(IncidenceDetails incidence, ZonedDateTime dayStart, ZonedDateTime dayEnd) {
        ZonedDateTime start = incidence.occurrence().timestamp();

        return !start.isBefore(dayStart) && start.isBefore(dayEnd);
    }

    private static Optional<Span> clip(Occurrence occurrence, ZonedDateTime dayStart, ZonedDateTime dayEnd) {
        ZonedDateTime from = latest(occurrence.timestamp(), dayStart);
        ZonedDateTime to = earliest(occurrence.endsAt(), dayEnd);

        return from.isBefore(to) ? Optional.of(new Span(from, to)) : Optional.empty();
    }

    private static ZonedDateTime latest(ZonedDateTime first, ZonedDateTime second) {
        return first.isAfter(second) ? first : second;
    }

    private static ZonedDateTime earliest(ZonedDateTime first, ZonedDateTime second) {
        return first.isBefore(second) ? first : second;
    }

    /** A stretch of time inside the day. */
    private record Span(ZonedDateTime from, ZonedDateTime to) {

        Duration length() {
            return Duration.between(from, to);
        }
    }

    /** The counters of the incidences that occupy the day. */
    private static final class Tally {

        private final ZoneId zone;
        private final Map<Severity, Integer> bySeverity = new EnumMap<>(Severity.class);
        private final Map<Cause, Integer> byCause = new EnumMap<>(Cause.class);
        private final int[] byStartHour = new int[IncidenceMetrics.HOURS_PER_DAY];
        private final int[] byWeekday = new int[IncidenceMetrics.DAYS_PER_WEEK];
        private int incidenceCount;
        private int lastingCount;

        Tally(ZoneId zone) {
            this.zone = zone;
            for (Severity severity : Severity.values()) bySeverity.put(severity, 0);
            for (Cause cause : Cause.values()) byCause.put(cause, 0);
        }

        void addOccupying(IncidenceDetails incidence) {
            incidenceCount++;
            bySeverity.merge(incidence.classification().severity(), 1, Integer::sum);
            byCause.merge(incidence.classification().cause(), 1, Integer::sum);
            if (disturbsTheService(incidence)) lastingCount++;
        }

        void addStart(IncidenceDetails incidence) {
            ZonedDateTime start = incidence.occurrence().timestamp().withZoneSameInstant(zone);
            byStartHour[start.getHour()]++;
            byWeekday[start.getDayOfWeek().getValue() - 1]++;
        }

        IncidenceMetrics toMetrics(List<Span> spans) {
            Duration total = spans.stream().map(Span::length).reduce(Duration.ZERO, Duration::plus);
            Duration longest = spans.stream().map(Span::length).max(Comparator.naturalOrder()).orElse(Duration.ZERO);

            return new IncidenceMetrics(incidenceCount, bySeverity, byCause, toList(byStartHour), toList(byWeekday),
                    lastingCount, total, longest, unionLength(spans));
        }

        private static List<Integer> toList(int[] counts) {
            return Arrays.stream(counts).boxed().toList();
        }

        private static Duration unionLength(List<Span> spans) {
            Duration union = Duration.ZERO;
            ZonedDateTime coveredUntil = null;

            for (Span span : spans.stream().sorted(Comparator.comparing(Span::from)).toList()) {
                ZonedDateTime from = coveredUntil == null ? span.from() : latest(span.from(), coveredUntil);
                if (from.isBefore(span.to())) {
                    union = union.plus(Duration.between(from, span.to()));
                    coveredUntil = span.to();
                }
            }

            return union;
        }
    }
}
