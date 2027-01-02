package es.codeurjc.students.trainfyre.statistics.infrastructure.adapter.in.dev;

import es.codeurjc.students.trainfyre.common.domain.DataSource;
import es.codeurjc.students.trainfyre.common.domain.LineSource;
import es.codeurjc.students.trainfyre.statistics.domain.LineServiceDay;
import es.codeurjc.students.trainfyre.statistics.domain.LineServiceDayId;
import es.codeurjc.students.trainfyre.statistics.domain.Punctuality;
import es.codeurjc.students.trainfyre.statistics.domain.Severity;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import java.util.stream.IntStream;

import static org.assertj.core.api.Assertions.assertThat;

class DemoServiceDayTest {

    private static final ZoneId MADRID = ZoneId.of("Europe/Madrid");
    private static final LocalDate DAY = LocalDate.of(2026, 12, 15);

    private static LineServiceDay dayOf(String line, LocalDate date) {
        return DemoServiceDay.of(new LineServiceDayId(new LineSource(new DataSource("renfe", "10"), line), date), MADRID);
    }

    private static List<Punctuality> figuresOf(String line) {
        return IntStream.range(0, 60).mapToObj(back -> Punctuality.of(dayOf(line, DAY.minusDays(back)).hourlySummary())).toList();
    }

    @Test
    void shouldGiveTheSameTripsToTheSameDay() {
        assertThat(dayOf("C4", DAY).getTrips()).isNotEmpty().isEqualTo(dayOf("C4", DAY).getTrips());
        assertThat(dayOf("C4", DAY).getTrips()).isNotEqualTo(dayOf("C4", DAY.minusDays(1)).getTrips());
    }

    @Test
    void shouldRunOnItsDayInTheZoneOfTheMap() {
        assertThat(dayOf("C4", DAY).getTrips()).isNotEmpty()
                .allSatisfy(trip -> assertThat(trip.departure().atZone(MADRID).toLocalDate()).isEqualTo(DAY));
    }

    @Test
    void shouldHaveTrainsOfEveryKindInTwoMonths() {
        List<Punctuality> figures = figuresOf("C4");

        assertThat(figures).anyMatch(day -> day.onTime() > 0)
                .anyMatch(day -> day.meanLateness().isPresent())
                .anyMatch(day -> day.cancelled() > 0)
                .anyMatch(day -> day.known() < day.trips())
                .anyMatch(day -> day.affected().containsKey(Severity.HIGH))
                .anyMatch(day -> day.affected().containsKey(Severity.CRITICAL));
    }

    @Test
    void shouldHaveDaysWithAScoreAndSomeWithoutEnoughKnownTrains() {
        List<Punctuality> figures = figuresOf("C4");

        assertThat(figures).anyMatch(day -> day.reliability().isEmpty());
        assertThat(figures.stream().filter(day -> day.reliability().isPresent()).count()).isGreaterThan(45);
    }

    @Test
    void shouldMakeSomeLinesMorePunctualThanOthers() {
        assertThat(List.of("C1", "C2", "C3", "C4", "C5", "C7", "C8", "C10"))
                .extracting(line -> figuresOf(line).stream().mapToInt(Punctuality::onTime).sum())
                .satisfies(onTime -> assertThat(onTime.stream().distinct().count()).isGreaterThan(5));
    }
}
