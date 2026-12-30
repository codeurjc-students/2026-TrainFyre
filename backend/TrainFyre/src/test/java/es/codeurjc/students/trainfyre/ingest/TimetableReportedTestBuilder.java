package es.codeurjc.students.trainfyre.ingest;

import es.codeurjc.students.trainfyre.ingest.domain.ScheduledCall;
import es.codeurjc.students.trainfyre.ingest.domain.ScheduledTrip;
import es.codeurjc.students.trainfyre.ingest.domain.TimetableReported;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;

public class TimetableReportedTestBuilder {

    private String provider = "renfe";
    private String mapExternalId = "10";
    private String lineExternalId = "C5";
    private LocalDate serviceDate = LocalDate.of(2026, 12, 28);
    private ZoneId timezone = ZoneId.of("Europe/Madrid");
    private Instant importedAt = Instant.parse("2026-12-27T20:00:00Z");
    private List<ScheduledTrip> trips = List.of(aTrip("1061L27757C5"));
    private boolean detailKept = true;

    public static TimetableReportedTestBuilder aTimetableReported() {
        return new TimetableReportedTestBuilder();
    }

    /** A trip from 08:10 to 09:00 of Madrid with two stops. */
    public static ScheduledTrip aTrip(String externalId) {
        Instant departure = Instant.parse("2026-12-28T07:10:00Z");
        Instant arrival = Instant.parse("2026-12-28T08:00:00Z");

        return new ScheduledTrip(externalId, null, List.of(
                new ScheduledCall("35012", departure, departure), new ScheduledCall("35001", arrival, arrival)));
    }

    public TimetableReportedTestBuilder withProvider(String provider) {
        this.provider = provider;
        return this;
    }

    public TimetableReportedTestBuilder withMapExternalId(String mapExternalId) {
        this.mapExternalId = mapExternalId;
        return this;
    }

    public TimetableReportedTestBuilder withLineExternalId(String lineExternalId) {
        this.lineExternalId = lineExternalId;
        return this;
    }

    public TimetableReportedTestBuilder withServiceDate(LocalDate serviceDate) {
        this.serviceDate = serviceDate;
        return this;
    }

    public TimetableReportedTestBuilder withTimezone(ZoneId timezone) {
        this.timezone = timezone;
        return this;
    }

    public TimetableReportedTestBuilder withImportedAt(Instant importedAt) {
        this.importedAt = importedAt;
        return this;
    }

    public TimetableReportedTestBuilder withTrips(List<ScheduledTrip> trips) {
        this.trips = trips;
        return this;
    }

    public TimetableReportedTestBuilder withoutKeepingItsDetail() {
        this.detailKept = false;
        return this;
    }

    public TimetableReported build() {
        return new TimetableReported(provider, mapExternalId, lineExternalId, serviceDate, timezone, importedAt, trips, detailKept);
    }
}
