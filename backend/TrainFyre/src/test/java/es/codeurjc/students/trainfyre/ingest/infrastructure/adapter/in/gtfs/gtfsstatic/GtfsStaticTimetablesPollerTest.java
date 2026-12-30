package es.codeurjc.students.trainfyre.ingest.infrastructure.adapter.in.gtfs.gtfsstatic;

import es.codeurjc.students.trainfyre.ingest.application.port.in.NoteSourceReadingUseCase;
import es.codeurjc.students.trainfyre.ingest.application.port.in.ReportMapTimetableUseCase;
import es.codeurjc.students.trainfyre.ingest.application.port.in.ReportNetworkMapUseCase;
import es.codeurjc.students.trainfyre.ingest.application.port.in.ReportTimetableUseCase;
import es.codeurjc.students.trainfyre.ingest.application.port.in.command.NoteSourceReadingCommand;
import es.codeurjc.students.trainfyre.ingest.domain.MapTimetableReported;
import es.codeurjc.students.trainfyre.ingest.domain.ScheduledTrip;
import es.codeurjc.students.trainfyre.ingest.domain.TimetableReported;
import es.codeurjc.students.trainfyre.ingest.domain.archive.FeedKind;
import es.codeurjc.students.trainfyre.ingest.domain.archive.FeedSource;
import es.codeurjc.students.trainfyre.ingest.domain.status.SourceError;
import es.codeurjc.students.trainfyre.ingest.domain.status.SourceReading;
import es.codeurjc.students.trainfyre.ingest.infrastructure.adapter.in.gtfs.GtfsFeedReader;
import es.codeurjc.students.trainfyre.ingest.infrastructure.adapter.in.gtfs.SourceStatusNoter;
import es.codeurjc.students.trainfyre.ingest.infrastructure.adapter.in.gtfs.gtfsstatic.renfe.RenfeMapMapping;
import es.codeurjc.students.trainfyre.ingest.infrastructure.adapter.in.gtfs.gtfsstatic.renfe.RenfeTimetableMapping;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InOrder;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.io.IOException;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

import static es.codeurjc.students.trainfyre.ingest.infrastructure.adapter.in.gtfs.gtfsstatic.GtfsStaticFixtures.routesZip;
import static es.codeurjc.students.trainfyre.ingest.infrastructure.adapter.in.gtfs.gtfsstatic.GtfsStaticFixtures.zip;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.atLeast;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/** The poller with a provider that also has a timetable: Renfe, with a trip of the line C5 on Monday. */
@ExtendWith(MockitoExtension.class)
class GtfsStaticTimetablesPollerTest {

    private static final Clock CLOCK = Clock.fixed(Instant.parse("2026-12-28T09:00:00Z"), ZoneOffset.UTC);
    private static final String ROUTES = "route_id,route_short_name,route_long_name,route_type\n10T0017C5,C5,Mostoles-Humanes,2\n";
    private static final byte[] DOWNLOADED = zipWithTrip("NEW");
    private static final byte[] KEPT = zipWithTrip("KEPT");
    private static final byte[] WITHOUT_TIMETABLE = routesZip(ROUTES);

    @Mock
    private ReportNetworkMapUseCase reportNetworkMapUseCase;
    @Mock
    private ReportTimetableUseCase reportTimetableUseCase;
    @Mock
    private ReportMapTimetableUseCase reportMapTimetableUseCase;
    @Mock
    private GtfsTimetableArchive archive;
    @Mock
    private NoteSourceReadingUseCase status;

    private static byte[] zipWithTrip(String tripId) {
        Map<String, String> files = new HashMap<>();
        files.put("routes.txt", ROUTES);
        files.put("calendar_dates.txt", "service_id,date,exception_type\nMON,20261228,1\nTUE,20261229,1\n");
        files.put("trips.txt", "route_id,service_id,trip_id\n10T0017C5,MON," + tripId + "\n10T0017C5,TUE,TUESDAY\n");
        files.put("stop_times.txt", "trip_id,arrival_time,departure_time,stop_id,stop_sequence\n"
                + tripId + ",10:10:00,10:10:00,A,1\n" + tripId + ",11:00:00,11:00:00,B,2\n"
                + "TUESDAY,10:10:00,10:10:00,A,1\nTUESDAY,11:00:00,11:00:00,B,2\n");
        return zip(files);
    }

    @BeforeEach
    void theArchiveHasATimetable() {
        lenient().when(archive.latest("renfe")).thenReturn(Optional.of(KEPT));
    }

    private void poll(GtfsFeedReader feedReader) {
        new GtfsStaticMapsPoller(
                reportNetworkMapUseCase,
                new GtfsTimetableReporter(reportTimetableUseCase, reportMapTimetableUseCase, List.of(new RenfeTimetableMapping()), CLOCK),
                archive, new SourceStatusNoter(status, CLOCK), feedReader, List.of(new RenfeMapMapping(RenfeMapMapping.DEFAULT_FEED_URL))).poll();
    }

    /** The first trip of each day that was reported. */
    private List<String> reportedTrips() {
        ArgumentCaptor<TimetableReported> captor = ArgumentCaptor.forClass(TimetableReported.class);
        verify(reportTimetableUseCase, atLeast(0)).execute(captor.capture());
        return captor.getAllValues().stream().map(report -> report.trips().getFirst()).map(ScheduledTrip::externalId).toList();
    }

    @Test
    void shouldReportTheMapsBeforeTheirTimetableAndKeepTheZip() {
        poll((uri, timeout) -> DOWNLOADED);

        InOrder order = inOrder(reportNetworkMapUseCase, reportTimetableUseCase);
        order.verify(reportNetworkMapUseCase).execute(any());
        order.verify(reportTimetableUseCase, times(2)).execute(any());
        assertThat(reportedTrips()).containsExactly("NEW", "TUESDAY");
        verify(archive).keep("renfe", DOWNLOADED);
    }

    @Test
    void shouldReportTheLastTimetableThatWasKeptWhenTheProviderDoesNotAnswer() {
        poll((uri, timeout) -> {
            throw new IOException("connection refused");
        });

        assertThat(reportedTrips()).containsExactly("KEPT", "TUESDAY");
        verifyNoInteractions(reportNetworkMapUseCase);
    }

    @Test
    void shouldReportTheNewMapsWithTheLastTimetableThatWasKeptWhenTheNewOneIsIncomplete() {
        poll((uri, timeout) -> WITHOUT_TIMETABLE);

        verify(reportNetworkMapUseCase).execute(any());
        assertThat(reportedTrips()).containsExactly("KEPT", "TUESDAY");
        verify(archive, never()).keep(any(), any());
    }

    /** Three lines with a trip on Monday, and the given ones on Tuesday. */
    private static byte[] zipWithTripsOnTuesday(String name, String... linesOnTuesday) {
        StringBuilder routes = new StringBuilder("route_id,route_short_name,route_long_name,route_type\n");
        StringBuilder trips = new StringBuilder("route_id,service_id,trip_id\n");
        StringBuilder stopTimes = new StringBuilder("trip_id,arrival_time,departure_time,stop_id,stop_sequence\n");
        for (String line : List.of("C3", "C4", "C5")) {
            routes.append("10T0017%s,%s,%s,2\n".formatted(line, line, line));
            for (String day : Arrays.asList(linesOnTuesday).contains(line) ? List.of("MON", "TUE") : List.of("MON")) {
                String trip = name + "-" + day + "-" + line;
                trips.append("10T0017%s,%s,%s\n".formatted(line, day, trip));
                stopTimes.append("%s,10:10:00,10:10:00,A,1\n%s,11:00:00,11:00:00,B,2\n".formatted(trip, trip));
            }
        }
        return zip(Map.of("routes.txt", routes.toString(), "trips.txt", trips.toString(), "stop_times.txt", stopTimes.toString(),
                "calendar_dates.txt", "service_id,date,exception_type\nMON,20261228,1\nTUE,20261229,1\n"));
    }

    @Test
    void shouldTakeOnlyTheDaysThatTheNewTimetableDoesNotHaveFromTheLastOneThatWasKept() {
        when(archive.latest("renfe")).thenReturn(Optional.of(zipWithTripsOnTuesday("KEPT", "C3", "C4", "C5")));

        poll((uri, timeout) -> zipWithTripsOnTuesday("NEW", "C3"));

        assertThat(reportedTrips()).containsExactlyInAnyOrder(
                "NEW-MON-C3", "NEW-MON-C4", "NEW-MON-C5", "KEPT-TUE-C3", "KEPT-TUE-C4", "KEPT-TUE-C5");
        verify(archive, never()).keep(any(), any());
        verify(status).execute(noteOf(new SourceReading.Failed(CLOCK.instant(), SourceError.INCOMPLETE)));
    }

    private static NoteSourceReadingCommand noteOf(SourceReading reading) {
        return new NoteSourceReadingCommand(new FeedSource("renfe", FeedKind.TIMETABLE), reading);
    }

    @Test
    void shouldNoteTheLastDayOfTheTimetable() {
        poll((uri, timeout) -> DOWNLOADED);

        verify(status).execute(noteOf(new SourceReading.Good(CLOCK.instant(), LocalDate.of(2026, 12, 29))));
    }

    @Test
    void shouldReportNoTimetableWhenNoneIsKept() {
        when(archive.latest("renfe")).thenReturn(Optional.empty());

        poll((uri, timeout) -> WITHOUT_TIMETABLE);

        verifyNoInteractions(reportTimetableUseCase);
    }

    @Test
    void shouldKeepReportingTheOtherDaysWhenOneFails() {
        when(reportTimetableUseCase.execute(any())).thenThrow(new IllegalStateException("a listener failed")).thenAnswer(call -> null);

        poll((uri, timeout) -> DOWNLOADED);

        assertThat(reportedTrips()).containsExactly("NEW", "TUESDAY");
    }

    @Test
    void shouldTellTheLinesAndTheDaysOfEachMapOnceItsWholeTimetableIsReported() {
        poll((uri, timeout) -> DOWNLOADED);

        InOrder order = inOrder(reportTimetableUseCase, reportMapTimetableUseCase);
        order.verify(reportTimetableUseCase, times(2)).execute(any());
        order.verify(reportMapTimetableUseCase).execute(new MapTimetableReported(
                "renfe", "10", Set.of("C5"), ZoneId.of("Europe/Madrid"), CLOCK.instant(),
                Set.of(LocalDate.of(2026, 12, 28), LocalDate.of(2026, 12, 29))));
    }

    @Test
    void shouldKeepTheZipAlthoughItsLinesCannotBeTold() {
        when(reportMapTimetableUseCase.execute(any())).thenThrow(new IllegalStateException("a listener failed"));

        poll((uri, timeout) -> DOWNLOADED);

        verify(archive).keep("renfe", DOWNLOADED);
    }
}
