package es.codeurjc.students.trainfyre.statistics.infrastructure.adapter.in.dev;

import es.codeurjc.students.trainfyre.common.domain.Occurrence;
import es.codeurjc.students.trainfyre.statistics.domain.AffectedNetwork;
import es.codeurjc.students.trainfyre.statistics.domain.Cause;
import es.codeurjc.students.trainfyre.statistics.domain.Classification;
import es.codeurjc.students.trainfyre.statistics.domain.Description;
import es.codeurjc.students.trainfyre.statistics.domain.FinalDelay;
import es.codeurjc.students.trainfyre.statistics.domain.IncidenceDetails;
import es.codeurjc.students.trainfyre.statistics.domain.LineServiceDay;
import es.codeurjc.students.trainfyre.statistics.domain.LineServiceDayId;
import es.codeurjc.students.trainfyre.statistics.domain.ReportedIncidence;
import es.codeurjc.students.trainfyre.statistics.domain.ServedTrip;
import es.codeurjc.students.trainfyre.statistics.domain.Severity;

import java.time.Duration;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.List;
import java.util.Random;
import java.util.stream.IntStream;

/**
 * Made-up trips of a line on a day that is over, for the development data only. They are a pure function of the line and the day,
 * so a day always gets the same ones. Some lines are more punctual than others, some days an incidence meets a part of the trips,
 * and on a few days too little is known to give a score.
 */
final class DemoServiceDay {

    private static final LocalTime FIRST_DEPARTURE = LocalTime.of(6, 0);
    private static final Duration BETWEEN_TRIPS = Duration.ofMinutes(30);
    private static final int TRIPS = 36;
    private static final Duration LENGTH = Duration.ofMinutes(50);

    private static final double CANCELLED_SHARE = 0.02;
    private static final double UNKNOWN_SHARE = 0.1;
    private static final double UNKNOWN_SHARE_OF_A_BAD_DAY = 0.75;
    private static final int UNKNOWN_DAY_ONE_IN = 20;
    private static final int INCIDENCE_ONE_IN = 5;
    private static final int CRITICAL_ONE_IN = 3;

    private DemoServiceDay() {
    }

    static LineServiceDay of(LineServiceDayId id, ZoneId zone) {
        Random random = new Random(id.toString().hashCode());
        double onTimeShare = 0.65 + new Random(id.line().toString().hashCode()).nextDouble() * 0.3 - random.nextDouble() * 0.15;
        double unknownShare = random.nextInt(UNKNOWN_DAY_ONE_IN) == 0 ? UNKNOWN_SHARE_OF_A_BAD_DAY : UNKNOWN_SHARE;
        ZonedDateTime first = id.serviceDate().atTime(FIRST_DEPARTURE).atZone(zone);

        LineServiceDay day = LineServiceDay.of(id);
        day.synchronizeWith(IntStream.range(0, TRIPS)
                .mapToObj(trip -> tripAt(first.plus(BETWEEN_TRIPS.multipliedBy(trip)), trip, onTimeShare, unknownShare, random)).toList());
        if (random.nextInt(INCIDENCE_ONE_IN) == 0) {
            ReportedIncidence incidence = incidenceOn(id, first.plusHours(random.nextInt(14)), random);
            day.assess(List.of(incidence), first.plusDays(1).toInstant());
        }
        return day;
    }

    private static ServedTrip tripAt(ZonedDateTime departure, int trip, double onTimeShare, double unknownShare, Random random) {
        boolean cancelled = random.nextDouble() < CANCELLED_SHARE;
        boolean known = !cancelled && random.nextDouble() >= unknownShare;

        return ServedTrip.of("demo-" + trip, departure.toInstant(), departure.plus(LENGTH).toInstant(), cancelled, 0,
                known ? new FinalDelay(delay(onTimeShare, random), false) : null);
    }

    private static Duration delay(double onTimeShare, Random random) {
        return Duration.ofSeconds(random.nextDouble() < onTimeShare ? random.nextInt(300) : 301 + random.nextInt(1_200));
    }

    private static ReportedIncidence incidenceOn(LineServiceDayId id, ZonedDateTime start, Random random) {
        Severity severity = random.nextInt(CRITICAL_ONE_IN) == 0 ? Severity.CRITICAL : Severity.HIGH;

        return new ReportedIncidence(new IncidenceDetails(
                new AffectedNetwork(id.line().map(), List.of(id.line().externalId())), new Occurrence(start, Duration.ofHours(2)),
                new Description("Demo", "Made up"), new Classification(severity, Cause.TECHNICAL_PROBLEM), null), null);
    }
}
