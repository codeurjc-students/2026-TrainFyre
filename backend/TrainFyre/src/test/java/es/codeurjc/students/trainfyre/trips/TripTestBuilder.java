package es.codeurjc.students.trainfyre.trips;

import es.codeurjc.students.trainfyre.common.domain.LineSource;
import es.codeurjc.students.trainfyre.common.domain.DataSource;
import es.codeurjc.students.trainfyre.trips.domain.LineDay;
import es.codeurjc.students.trainfyre.trips.domain.PlannedCall;
import es.codeurjc.students.trainfyre.trips.domain.Trip;

import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

/** A trip of the line C5 of Madrid with two stops, which lasts 50 minutes. */
public class TripTestBuilder {

    public static final LocalDate MONDAY = LocalDate.of(2026, 12, 28);
    public static final LineDay C5_ON_MONDAY = new LineDay(new LineSource(new DataSource("renfe", "10"), "C5"), MONDAY);
    private static final Duration LENGTH = Duration.ofMinutes(50);

    private String externalId = "T1";
    private LineDay lineDay = C5_ON_MONDAY;
    private String headsign = "Humanes";
    private List<PlannedCall> calls = callsFrom("2026-12-28T07:10:00Z");
    private boolean detailKept = true;

    public static TripTestBuilder aTrip(String externalId) {
        TripTestBuilder builder = new TripTestBuilder();
        builder.externalId = externalId;
        return builder;
    }

    /** The two stops of a trip that departs at an instant. */
    public static List<PlannedCall> callsFrom(String departure) {
        Instant start = Instant.parse(departure);
        Instant end = start.plus(LENGTH);
        return List.of(new PlannedCall("35012", start, start), new PlannedCall("35001", end, end));
    }

    public TripTestBuilder on(LineDay lineDay) {
        this.lineDay = lineDay;
        return this;
    }

    public TripTestBuilder withHeadsign(String headsign) {
        this.headsign = headsign;
        return this;
    }

    public TripTestBuilder withCalls(List<PlannedCall> calls) {
        this.calls = calls;
        return this;
    }

    public TripTestBuilder departingAt(String departure) {
        return withCalls(callsFrom(departure));
    }

    public TripTestBuilder withoutKeepingItsDetail() {
        this.detailKept = false;
        return this;
    }

    public Trip build() {
        return Trip.plan(lineDay, externalId, headsign, calls, detailKept);
    }
}
