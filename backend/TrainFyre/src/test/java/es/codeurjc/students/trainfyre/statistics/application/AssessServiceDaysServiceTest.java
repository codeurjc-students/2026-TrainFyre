package es.codeurjc.students.trainfyre.statistics.application;

import es.codeurjc.students.trainfyre.common.domain.LineSource;
import es.codeurjc.students.trainfyre.common.domain.DataSource;
import es.codeurjc.students.trainfyre.common.domain.Occurrence;
import es.codeurjc.students.trainfyre.statistics.application.port.out.IncidencePort;
import es.codeurjc.students.trainfyre.statistics.application.port.out.LineServiceDayPort;
import es.codeurjc.students.trainfyre.statistics.application.service.AssessServiceDaysService;
import es.codeurjc.students.trainfyre.statistics.domain.AffectedNetwork;
import es.codeurjc.students.trainfyre.statistics.domain.Cause;
import es.codeurjc.students.trainfyre.statistics.domain.Classification;
import es.codeurjc.students.trainfyre.statistics.domain.ConcurrentLineServiceDayUpdateException;
import es.codeurjc.students.trainfyre.statistics.domain.Description;
import es.codeurjc.students.trainfyre.statistics.domain.IncidenceDetails;
import es.codeurjc.students.trainfyre.statistics.domain.LineServiceDay;
import es.codeurjc.students.trainfyre.statistics.domain.LineServiceDayId;
import es.codeurjc.students.trainfyre.statistics.domain.ReportedIncidence;
import es.codeurjc.students.trainfyre.statistics.domain.ServedTrip;
import es.codeurjc.students.trainfyre.statistics.domain.ServiceDetailRetention;
import es.codeurjc.students.trainfyre.statistics.domain.Severity;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZonedDateTime;
import java.util.List;
import java.util.Optional;

import static es.codeurjc.students.trainfyre.statistics.LineServiceDayTestBuilder.aTrip;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AssessServiceDaysServiceTest {

    private static final Instant NOW = Instant.parse("2027-01-08T10:00:00Z");
    private static final LocalDate TODAY = LocalDate.of(2027, 1, 8);
    private static final LocalDate LAST_DAY_OF_DETAIL = LocalDate.of(2027, 1, 1);
    private static final LocalDate OVER = LocalDate.of(2026, 12, 31);

    @Mock
    private LineServiceDayPort lineServiceDayPort;
    @Mock
    private IncidencePort incidencePort;
    private AssessServiceDaysService service;

    @BeforeEach
    void setUp() {
        service = new AssessServiceDaysService(lineServiceDayPort, incidencePort, new ServiceDetailRetention(7));
        lenient().when(lineServiceDayPort.findById(any())).thenAnswer(call -> Optional.of(stored(call.getArgument(0))));
    }

    private static LineServiceDayId c5On(LocalDate day) {
        return new LineServiceDayId(new LineSource(new DataSource("renfe", "10"), "C5"), day);
    }

    private static ServedTrip tripOf(LineServiceDayId id) {
        return aTrip("T1", id.serviceDate() + "T07:10:00Z");
    }

    private static LineServiceDay stored(LineServiceDayId id) {
        return LineServiceDay.reconstitute(id, 3L, false, List.of(tripOf(id)), List.of());
    }

    private void givenOpenDays(LineServiceDayId... ids) {
        when(lineServiceDayPort.findAllOpenIds()).thenReturn(List.of(ids));
    }

    private void givenAnIncidenceInC5During(LocalDate day) {
        ZonedDateTime start = ZonedDateTime.parse(day + "T00:00:00Z");
        ReportedIncidence incidence = new ReportedIncidence(new IncidenceDetails(
                new AffectedNetwork(new DataSource("renfe", "10"), List.of("C5")), new Occurrence(start, Duration.ofDays(1)),
                new Description("Avería", "Avería en Atocha"), new Classification(Severity.HIGH, Cause.OTHER), "ext"), null);
        when(incidencePort.findAllByMapStartingBefore(eq(new DataSource("renfe", "10")), any())).thenReturn(List.of(incidence));
    }

    private List<LineServiceDay> saved(int times) {
        ArgumentCaptor<LineServiceDay> days = ArgumentCaptor.forClass(LineServiceDay.class);
        verify(lineServiceDayPort, times(times)).save(days.capture());
        return days.getAllValues();
    }

    @Test
    void shouldMarkTheTripsOfTheDaysThatCanChangeAndSaveOnlyTheOnesThatDo() {
        givenOpenDays(c5On(LAST_DAY_OF_DETAIL), c5On(TODAY), c5On(TODAY.plusDays(7)));
        givenAnIncidenceInC5During(TODAY.plusDays(7));

        service.execute(NOW);

        assertThat(saved(1)).singleElement().satisfies(day -> {
            assertThat(day.getId()).isEqualTo(c5On(TODAY.plusDays(7)));
            assertThat(day.getTrips()).extracting(ServedTrip::affectedBy).containsExactly(Severity.HIGH);
            assertThat(day.isCompacted()).isFalse();
        });
    }

    @Test
    void shouldAskOnceForTheIncidencesOfEachMapThatCanTouchItsDays() {
        LineServiceDayId inBarcelona = new LineServiceDayId(new LineSource(new DataSource("renfe", "51"), "R1"), TODAY);
        givenOpenDays(c5On(TODAY), c5On(TODAY.plusDays(7)), inBarcelona);

        service.execute(NOW);

        // A trip that leaves on a service day may arrive the day after.
        verify(incidencePort).findAllByMapStartingBefore(new DataSource("renfe", "10"), ZonedDateTime.parse("2027-01-17T00:00:00Z"));
        verify(incidencePort).findAllByMapStartingBefore(new DataSource("renfe", "51"), ZonedDateTime.parse("2027-01-10T00:00:00Z"));
    }

    @Test
    void shouldAssessADayForTheLastTimeBeforeItIsCompacted() {
        givenOpenDays(c5On(OVER));
        givenAnIncidenceInC5During(OVER);

        service.execute(NOW);

        assertThat(saved(1)).singleElement().satisfies(day -> {
            assertThat(day.isCompacted()).isTrue();
            assertThat(day.getHours()).singleElement().satisfies(hour ->
                    assertThat(hour.affected()).containsEntry(Severity.HIGH, 1));
        });
    }

    @Test
    void shouldTellTheOldestDayThatCanStillChange() {
        givenOpenDays(c5On(TODAY), c5On(OVER), c5On(LAST_DAY_OF_DETAIL));

        assertThat(service.execute(NOW)).contains(LAST_DAY_OF_DETAIL);
    }

    @Test
    void shouldTellThatNoDayCanChangeWhenAllOfThemAreCompacted() {
        givenOpenDays(c5On(OVER));

        assertThat(service.execute(NOW)).isEmpty();
    }

    @Test
    void shouldNotReadAnyIncidenceWhenThereAreNoDays() {
        givenOpenDays();

        assertThat(service.execute(NOW)).isEmpty();

        verifyNoInteractions(incidencePort);
    }

    @Test
    void shouldGoOnWithTheOtherDaysWhenOneFailsWhichCanStillChange() {
        LineServiceDayId failing = c5On(OVER.minusDays(1));
        givenOpenDays(failing, c5On(OVER), c5On(TODAY));
        when(lineServiceDayPort.findById(failing)).thenThrow(new IllegalStateException("the database is down"));

        assertThat(service.execute(NOW)).contains(failing.serviceDate());

        assertThat(saved(1)).singleElement().satisfies(day -> assertThat(day.getId()).isEqualTo(c5On(OVER)));
    }

    @Test
    void shouldGoOnWithTheOtherMapsWhenTheIncidencesOfOneCannotBeRead() {
        LineServiceDayId inBarcelona = new LineServiceDayId(new LineSource(new DataSource("renfe", "51"), "R1"), OVER);
        givenOpenDays(c5On(OVER), inBarcelona);
        when(incidencePort.findAllByMapStartingBefore(eq(new DataSource("renfe", "10")), any())).thenThrow(new IllegalStateException("the storage is down"));
        when(incidencePort.findAllByMapStartingBefore(eq(new DataSource("renfe", "51")), any())).thenReturn(List.of());

        assertThat(service.execute(NOW)).contains(OVER);

        assertThat(saved(1)).singleElement().satisfies(day -> assertThat(day.getId()).isEqualTo(inBarcelona));
    }

    @Test
    void shouldReadTheDayAgainAndTryOnceMoreWhenItWasChangedAtTheSameTime() {
        givenOpenDays(c5On(OVER));
        doThrow(new ConcurrentLineServiceDayUpdateException("changed")).doNothing().when(lineServiceDayPort).save(any());

        assertThat(service.execute(NOW)).isEmpty();

        verify(lineServiceDayPort, times(2)).findById(c5On(OVER));
    }

    @Test
    void shouldIgnoreADayThatDoesNotExistAnyMore() {
        givenOpenDays(c5On(OVER));
        when(lineServiceDayPort.findById(c5On(OVER))).thenReturn(Optional.empty());

        assertThat(service.execute(NOW)).isEmpty();

        verify(lineServiceDayPort, never()).save(any());
    }
}
