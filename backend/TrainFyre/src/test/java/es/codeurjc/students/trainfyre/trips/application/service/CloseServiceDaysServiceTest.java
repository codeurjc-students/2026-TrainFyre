package es.codeurjc.students.trainfyre.trips.application.service;

import es.codeurjc.students.trainfyre.common.domain.LineSource;
import es.codeurjc.students.trainfyre.common.domain.DataSource;
import es.codeurjc.students.trainfyre.trips.TripTestBuilder;
import es.codeurjc.students.trainfyre.trips.application.port.out.LineServiceDayPublisherPort;
import es.codeurjc.students.trainfyre.trips.application.port.out.TripPort;
import es.codeurjc.students.trainfyre.trips.domain.Cancellation;
import es.codeurjc.students.trainfyre.trips.domain.LineDay;
import es.codeurjc.students.trainfyre.trips.domain.Trip;
import es.codeurjc.students.trainfyre.trips.domain.TripRetention;
import es.codeurjc.students.trainfyre.trips.domain.event.LineServiceDaySynchronized;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.api.parallel.ResourceLock;
import org.junit.jupiter.api.parallel.Resources;
import org.mockito.InOrder;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;

import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import static es.codeurjc.students.trainfyre.trips.TripTestBuilder.C5_ON_MONDAY;
import static es.codeurjc.students.trainfyre.trips.TripTestBuilder.MONDAY;
import static es.codeurjc.students.trainfyre.trips.TripTestBuilder.aTrip;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** The trips last until 08:00 and their detail is kept for 7 days. */
@ExtendWith(OutputCaptureExtension.class)
@ResourceLock(Resources.SYSTEM_OUT)
class CloseServiceDaysServiceTest {

    private static final Instant ON_MONDAY_NIGHT = Instant.parse("2026-12-28T23:00:00Z");
    private static final LineDay C4_ON_MONDAY = new LineDay(new LineSource(new DataSource("renfe", "10"), "C4"), MONDAY);

    private final TripPort tripPort = mock(TripPort.class);
    private final LineServiceDayPublisherPort publisher = mock(LineServiceDayPublisherPort.class);
    private final List<LineDay> lineDays = new ArrayList<>();
    private CloseServiceDaysService service;

    @BeforeEach
    void setUp() {
        service = new CloseServiceDaysService(tripPort, publisher, new TripRetention(7));
        when(tripPort.findLineDays()).thenReturn(lineDays);
    }

    private static LineDay c5On(LocalDate day) {
        return new LineDay(new LineSource(new DataSource("renfe", "10"), "C5"), day);
    }

    /** One trip that leaves at 07:10 and arrives at 08:00. */
    private Trip givenATripOn(LineDay lineDay) {
        return givenATrip(aTrip("T1"), lineDay);
    }

    private Trip givenATrip(TripTestBuilder builder, LineDay lineDay) {
        Trip trip = builder.on(lineDay).departingAt(lineDay.serviceDate() + "T07:10:00Z").build();
        lineDays.add(lineDay);
        when(tripPort.findAllOf(lineDay)).thenReturn(List.of(trip));
        return trip;
    }

    private static List<String> summariesIn(CapturedOutput output) {
        return output.getOut().lines().filter(line -> line.contains("is over")).toList();
    }

    @Test
    void shouldPublishHowEveryStoredDayWentAlsoTodayAndTheOldOnes() {
        Trip today = givenATripOn(C5_ON_MONDAY);
        Trip lastWeek = givenATripOn(c5On(MONDAY.minusDays(6)));
        today.apply(new Cancellation());

        assertThat(service.execute(ON_MONDAY_NIGHT)).isZero();

        verify(publisher).publish(LineServiceDaySynchronized.of(C5_ON_MONDAY, List.of(today)));
        verify(publisher).publish(LineServiceDaySynchronized.of(c5On(MONDAY.minusDays(6)), List.of(lastWeek)));
        verify(tripPort, never()).deleteAllOf(any());
    }

    @Test
    void shouldDeleteTheTripsThatAreNotKeptAnyMoreAfterPublishingThem() {
        LineDay old = c5On(MONDAY.minusDays(8));
        givenATripOn(old);
        givenATripOn(c5On(MONDAY.minusDays(7)));
        when(tripPort.deleteAllOf(old)).thenReturn(40);

        assertThat(service.execute(ON_MONDAY_NIGHT)).isEqualTo(40);

        InOrder order = inOrder(publisher, tripPort);
        order.verify(publisher).publish(LineServiceDaySynchronized.of(old, tripPort.findAllOf(old)));
        order.verify(tripPort).deleteAllOf(old);
        verify(tripPort, never()).deleteAllOf(c5On(MONDAY.minusDays(7)));
    }

    @Test
    void shouldDeleteTheTripsWhoseDetailIsNotKeptAsSoonAsTheyAreOver() {
        givenATrip(aTrip("T1").withoutKeepingItsDetail(), C5_ON_MONDAY);
        when(tripPort.deleteAllOf(C5_ON_MONDAY)).thenReturn(1);

        assertThat(service.execute(Instant.parse("2026-12-28T11:00:00Z"))).isZero();
        assertThat(service.execute(Instant.parse("2026-12-28T11:00:01Z"))).isEqualTo(1);

        verify(publisher, times(2)).publish(LineServiceDaySynchronized.of(C5_ON_MONDAY, tripPort.findAllOf(C5_ON_MONDAY)));
    }

    @Test
    void shouldGoOnWithTheOtherLinesWhenTheTripsOfOneCannotBeDeleted() {
        givenATrip(aTrip("T1").withoutKeepingItsDetail(), C5_ON_MONDAY);
        givenATrip(aTrip("T1").withoutKeepingItsDetail(), C4_ON_MONDAY);
        when(tripPort.deleteAllOf(C5_ON_MONDAY)).thenThrow(new IllegalStateException("the database is down"));
        when(tripPort.deleteAllOf(C4_ON_MONDAY)).thenReturn(1);

        assertThat(service.execute(ON_MONDAY_NIGHT)).isEqualTo(1);
    }

    @Test
    void shouldKeepTheTripsThatCouldNotBePublishedAndGoOnWithTheOtherLines() {
        LineDay old = c5On(MONDAY.minusDays(8));
        LineServiceDaySynchronized failing = LineServiceDaySynchronized.of(old, List.of(givenATripOn(old)));
        Trip other = givenATripOn(C4_ON_MONDAY);
        doThrow(new IllegalStateException("the database is down")).when(publisher).publish(failing);

        service.execute(ON_MONDAY_NIGHT);

        verify(tripPort, never()).deleteAllOf(old);
        verify(publisher).publish(LineServiceDaySynchronized.of(C4_ON_MONDAY, List.of(other)));
    }

    @Test
    void shouldLogOnceHowTheLastFinishedDayOfEachMapWent(CapturedOutput output) {
        givenATripOn(c5On(MONDAY.minusDays(1)));
        givenATripOn(C5_ON_MONDAY);
        givenATripOn(C4_ON_MONDAY).apply(new Cancellation());

        service.execute(ON_MONDAY_NIGHT);
        service.execute(ON_MONDAY_NIGHT);

        assertThat(summariesIn(output)).singleElement().asString()
                .contains("The day 2026-12-28 of the map renfe/10 is over: 2 trips, 1 cancelled, no delay is known");
    }

    @Test
    void shouldNotSayAnyDelayOfADayWhenNoneIsKnown(CapturedOutput output) {
        givenATripOn(C5_ON_MONDAY);

        service.execute(ON_MONDAY_NIGHT);

        assertThat(summariesIn(output)).singleElement().asString().endsWith("1 trips, 0 cancelled, no delay is known");
    }

    @Test
    void shouldNotTakeADayAsFinishedUntilThreeHoursAfterItsLastArrival(CapturedOutput output) {
        givenATripOn(C5_ON_MONDAY);

        service.execute(Instant.parse("2026-12-28T11:00:00Z"));
        assertThat(summariesIn(output)).isEmpty();

        service.execute(Instant.parse("2026-12-28T11:00:01Z"));
        assertThat(summariesIn(output)).hasSize(1);
    }

    @Test
    void shouldNotTellHowADayWentUntilAllItsLinesCanBeRead(CapturedOutput output) {
        givenATripOn(C4_ON_MONDAY);
        Trip trip = givenATripOn(C5_ON_MONDAY);
        when(tripPort.findAllOf(C5_ON_MONDAY)).thenThrow(new IllegalStateException("the database is down")).thenReturn(List.of(trip));

        service.execute(ON_MONDAY_NIGHT);
        assertThat(summariesIn(output)).isEmpty();

        service.execute(ON_MONDAY_NIGHT);
        assertThat(summariesIn(output)).singleElement().asString().contains("2 trips");
    }
}
