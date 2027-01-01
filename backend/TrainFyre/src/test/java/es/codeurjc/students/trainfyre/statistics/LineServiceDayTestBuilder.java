package es.codeurjc.students.trainfyre.statistics;

import es.codeurjc.students.trainfyre.common.domain.LineSource;
import es.codeurjc.students.trainfyre.common.domain.DataSource;
import es.codeurjc.students.trainfyre.statistics.domain.LineServiceDay;
import es.codeurjc.students.trainfyre.statistics.domain.LineServiceDayId;
import es.codeurjc.students.trainfyre.statistics.domain.ServedTrip;

import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

/** The line C5 of Madrid on a Monday. */
public class LineServiceDayTestBuilder {

    public static final LocalDate MONDAY = LocalDate.of(2026, 12, 28);
    public static final LineServiceDayId C5_ON_MONDAY = new LineServiceDayId(new LineSource(new DataSource("renfe", "10"), "C5"), MONDAY);
    private static final Duration LENGTH = Duration.ofMinutes(50);

    private LineServiceDayId id = C5_ON_MONDAY;
    private List<ServedTrip> trips = List.of();

    public static LineServiceDayTestBuilder aLineServiceDay() {
        return new LineServiceDayTestBuilder();
    }

    /** A trip of 50 minutes about which only its plan is known. */
    public static ServedTrip aTrip(String externalId, String departure) {
        Instant start = Instant.parse(departure);
        return ServedTrip.of(externalId, start, start.plus(LENGTH), false, 0, null);
    }

    public LineServiceDayTestBuilder on(LineServiceDayId id) {
        this.id = id;
        return this;
    }

    public LineServiceDayTestBuilder withTrips(ServedTrip... trips) {
        this.trips = List.of(trips);
        return this;
    }

    public LineServiceDay build() {
        LineServiceDay day = LineServiceDay.of(id);
        day.synchronizeWith(trips);
        return day;
    }
}
