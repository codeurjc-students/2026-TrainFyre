package es.codeurjc.students.trainfyre.statistics.application;

import es.codeurjc.students.trainfyre.common.domain.LineSource;
import es.codeurjc.students.trainfyre.common.domain.DataSource;
import es.codeurjc.students.trainfyre.statistics.application.port.in.query.GetLinePunctualityQuery;
import es.codeurjc.students.trainfyre.statistics.application.port.in.query.GetPunctualityQuery;
import es.codeurjc.students.trainfyre.statistics.application.port.out.LineServiceDayPort;
import es.codeurjc.students.trainfyre.statistics.application.port.out.TrackedMapPort;
import es.codeurjc.students.trainfyre.statistics.application.service.GetLinePunctualityService;
import es.codeurjc.students.trainfyre.statistics.application.service.GetPunctualityService;
import es.codeurjc.students.trainfyre.statistics.domain.Granularity;
import es.codeurjc.students.trainfyre.statistics.domain.LineServiceDay;
import es.codeurjc.students.trainfyre.statistics.domain.LineServiceDayId;
import es.codeurjc.students.trainfyre.statistics.domain.LineTarget;
import es.codeurjc.students.trainfyre.statistics.domain.MapTarget;
import es.codeurjc.students.trainfyre.statistics.domain.PunctualityReport;
import es.codeurjc.students.trainfyre.statistics.domain.StatisticKey;
import es.codeurjc.students.trainfyre.statistics.domain.TrackedLine;
import es.codeurjc.students.trainfyre.statistics.domain.TrackedMap;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.Optional;
import java.util.UUID;

import static es.codeurjc.students.trainfyre.statistics.LineServiceDayTestBuilder.MONDAY;
import static es.codeurjc.students.trainfyre.statistics.LineServiceDayTestBuilder.aLineServiceDay;
import static es.codeurjc.students.trainfyre.statistics.LineServiceDayTestBuilder.aTrip;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** The punctuality of a map or a line, and the one of all the lines of a map. */
@ExtendWith(MockitoExtension.class)
class GetPunctualityServiceTest {

    private static final UUID MAP_ID = UUID.fromString("00000000-0000-0000-0000-000000000001");
    private static final TrackedMap MAP = TrackedMap.of(MAP_ID, new DataSource("renfe", "10"), ZoneId.of("Europe/Madrid"),
            List.of(new TrackedLine(3L, "C3", "C-3"), new TrackedLine(5L, "C5", "C-5")));
    /** It is already Wednesday in Madrid, so Tuesday is the last day that is over. */
    private static final Instant NOW = Instant.parse("2026-12-29T23:30:00Z");
    private static final LocalDate TUESDAY = MONDAY.plusDays(1);
    private static final LineServiceDay C5 = aLineServiceDay().withTrips(aTrip("T1", "2026-12-28T07:10:00Z"), aTrip("T2", "2026-12-28T08:10:00Z")).build();
    private static final LineServiceDay C3 = aLineServiceDay().on(new LineServiceDayId(new LineSource(new DataSource("renfe", "10"), "C3"), MONDAY))
            .withTrips(aTrip("T3", "2026-12-28T07:10:00Z")).build();

    @Mock
    private TrackedMapPort trackedMapPort;
    @Mock
    private LineServiceDayPort lineServiceDayPort;
    private GetPunctualityService getPunctuality;
    private GetLinePunctualityService getLinePunctuality;

    @BeforeEach
    void setUp() {
        getPunctuality = new GetPunctualityService(trackedMapPort, lineServiceDayPort);
        getLinePunctuality = new GetLinePunctualityService(trackedMapPort, lineServiceDayPort);
    }

    private void givenDays(List<String> lines, LineServiceDay... days) {
        when(trackedMapPort.findById(MAP_ID)).thenReturn(Optional.of(MAP));
        when(lineServiceDayPort.findAllBetween(new DataSource("renfe", "10"), lines, MONDAY, TUESDAY)).thenReturn(List.of(days));
    }

    private static StatisticKey weekOf(Long lineId) {
        return new StatisticKey(lineId == null ? new MapTarget(MAP_ID) : new LineTarget(MAP_ID, lineId), Granularity.WEEK, TUESDAY);
    }

    @Test
    void shouldAddUpAllTheLinesOfAMapInTheDaysOfThePeriodThatAreOver() {
        givenDays(List.of("C3", "C5"), C3, C5);

        PunctualityReport report = getPunctuality.execute(new GetPunctualityQuery(weekOf(null), NOW));

        assertThat(report.key()).isEqualTo(weekOf(null));
        assertThat(report.whole().trips()).isEqualTo(3);
    }

    @Test
    void shouldOnlyReadTheLineThatIsAskedFor() {
        givenDays(List.of("C5"), C5);

        PunctualityReport report = getPunctuality.execute(new GetPunctualityQuery(weekOf(5L), NOW));

        assertThat(report.whole().trips()).isEqualTo(2);
    }

    @Test
    void shouldGiveAReportOfEachLineOfTheMapAlsoOfTheOnesWithoutTrips() {
        givenDays(List.of("C3", "C5"), C5);

        List<PunctualityReport> reports = getLinePunctuality.execute(new GetLinePunctualityQuery(MAP_ID, Granularity.WEEK, TUESDAY, NOW));

        assertThat(reports).extracting(PunctualityReport::key).containsExactly(weekOf(3L), weekOf(5L));
        assertThat(reports).extracting(report -> report.whole().trips()).containsExactly(0, 2);
    }

    @Test
    void shouldAddUpAPeriodOnceInTenMinutes() {
        givenDays(List.of("C3", "C5"), C3, C5);

        for (Instant now : List.of(NOW, NOW.plusSeconds(599))) {
            assertThat(getPunctuality.execute(new GetPunctualityQuery(weekOf(null), now)).whole().trips()).isEqualTo(3);
            assertThat(getLinePunctuality.execute(new GetLinePunctualityQuery(MAP_ID, Granularity.WEEK, TUESDAY, now))).hasSize(2);
        }
        verify(lineServiceDayPort, times(2)).findAllBetween(any(), any(), any(), any());

        getPunctuality.execute(new GetPunctualityQuery(weekOf(null), NOW.plusSeconds(600)));
        getLinePunctuality.execute(new GetLinePunctualityQuery(MAP_ID, Granularity.WEEK, TUESDAY, NOW.plusSeconds(600)));
        verify(lineServiceDayPort, times(4)).findAllBetween(any(), any(), any(), any());
    }

    @Test
    void shouldAddUpThePeriodAgainWhenAnotherDayIsOver() {
        Instant beforeMidnight = Instant.parse("2026-12-29T22:59:00Z");
        when(trackedMapPort.findById(MAP_ID)).thenReturn(Optional.of(MAP));
        when(lineServiceDayPort.findAllBetween(any(), any(), eq(MONDAY), eq(MONDAY))).thenReturn(List.of(C3));
        when(lineServiceDayPort.findAllBetween(any(), any(), eq(MONDAY), eq(TUESDAY))).thenReturn(List.of(C3, C5));

        assertThat(getPunctuality.execute(new GetPunctualityQuery(weekOf(null), beforeMidnight)).whole().trips()).isEqualTo(1);
        assertThat(getPunctuality.execute(new GetPunctualityQuery(weekOf(null), beforeMidnight.plusSeconds(60))).whole().trips()).isEqualTo(3);
    }

    @Test
    void shouldNotAnswerWhatItRemembersOfAMapThatWasRemoved() {
        givenDays(List.of("C3", "C5"), C3, C5);
        GetPunctualityQuery ofTheMap = new GetPunctualityQuery(weekOf(null), NOW);
        getPunctuality.execute(ofTheMap);
        when(trackedMapPort.findById(MAP_ID)).thenReturn(Optional.of(MAP.removed()));

        assertThatThrownBy(() -> getPunctuality.execute(ofTheMap)).isInstanceOf(NoSuchElementException.class);
    }

    @Test
    void shouldNotFindTheMapThatDoesNotExistOrWasRemovedNorTheLineThatItDoesNotHave() {
        GetPunctualityQuery ofTheMap = new GetPunctualityQuery(weekOf(null), NOW);
        GetPunctualityQuery ofAnotherLine = new GetPunctualityQuery(weekOf(9L), NOW);
        GetLinePunctualityQuery ofTheLines = new GetLinePunctualityQuery(MAP_ID, Granularity.WEEK, TUESDAY, NOW);

        when(trackedMapPort.findById(MAP_ID)).thenReturn(Optional.empty(), Optional.of(MAP.removed()), Optional.empty(), Optional.of(MAP));

        assertThatThrownBy(() -> getPunctuality.execute(ofTheMap)).isInstanceOf(NoSuchElementException.class);
        assertThatThrownBy(() -> getPunctuality.execute(ofTheMap)).isInstanceOf(NoSuchElementException.class);
        assertThatThrownBy(() -> getLinePunctuality.execute(ofTheLines)).isInstanceOf(NoSuchElementException.class);
        assertThatThrownBy(() -> getPunctuality.execute(ofAnotherLine)).isInstanceOf(NoSuchElementException.class);
    }

    @Test
    void shouldRejectAQueryWithNullValues() {
        StatisticKey key = weekOf(null);

        assertThatThrownBy(() -> new GetPunctualityQuery(null, NOW)).isInstanceOf(NullPointerException.class);
        assertThatThrownBy(() -> new GetPunctualityQuery(key, null)).isInstanceOf(NullPointerException.class);
        assertThatThrownBy(() -> new GetLinePunctualityQuery(null, Granularity.WEEK, TUESDAY, NOW)).isInstanceOf(NullPointerException.class);
        assertThatThrownBy(() -> new GetLinePunctualityQuery(MAP_ID, null, TUESDAY, NOW)).isInstanceOf(NullPointerException.class);
        assertThatThrownBy(() -> new GetLinePunctualityQuery(MAP_ID, Granularity.WEEK, null, NOW)).isInstanceOf(NullPointerException.class);
        assertThatThrownBy(() -> new GetLinePunctualityQuery(MAP_ID, Granularity.WEEK, TUESDAY, null)).isInstanceOf(NullPointerException.class);
    }
}
