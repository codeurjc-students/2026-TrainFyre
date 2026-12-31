package es.codeurjc.students.trainfyre.statistics.domain;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.function.Executable;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.MethodSource;

import java.time.Instant;
import java.time.ZoneId;
import java.util.List;
import java.util.UUID;
import java.util.stream.Stream;

import static es.codeurjc.students.trainfyre.statistics.LineServiceDayTestBuilder.MONDAY;
import static es.codeurjc.students.trainfyre.statistics.LineServiceDayTestBuilder.aLineServiceDay;
import static es.codeurjc.students.trainfyre.statistics.LineServiceDayTestBuilder.aTrip;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class PunctualityReportTest {

    private static final StatisticKey KEY = new StatisticKey(new MapTarget(UUID.randomUUID()), Granularity.DAY, MONDAY);
    private static final ZoneId MADRID = ZoneId.of("Europe/Madrid");

    @ParameterizedTest(name = "{0} is {1}")
    @CsvSource({
            "2026-12-27T23:00:00Z, EARLY_MORNING", "2026-12-28T04:59:00Z, EARLY_MORNING", "2026-12-28T05:00:00Z, MORNING",
            "2026-12-28T11:00:00Z, AFTERNOON", "2026-12-28T17:00:00Z, NIGHT", "2026-12-28T22:59:00Z, NIGHT"
    })
    void shouldPutEachTripInThePartOfTheDayInWhichItLeavesInTheMap(Instant departure, DayPart part) {
        PunctualityReport report = PunctualityReport.of(KEY, List.of(aLineServiceDay().withTrips(aTrip("T1", departure.toString())).build()), MADRID);

        assertThat(DayPart.values()).allSatisfy(each -> assertThat(report.byDayPart().get(each).trips()).isEqualTo(each == part ? 1 : 0));
    }

    @Test
    void shouldAddUpAllTheDaysCompactedOrNot() {
        LineServiceDay compacted = aLineServiceDay().withTrips(aTrip("T1", "2026-12-28T07:10:00Z")).build();
        compacted.compact();
        LineServiceDay open = aLineServiceDay().withTrips(aTrip("T2", "2026-12-28T07:40:00Z"), aTrip("T3", "2026-12-28T15:00:00Z")).build();

        PunctualityReport report = PunctualityReport.of(KEY, List.of(compacted, open), MADRID);

        assertThat(report.key()).isEqualTo(KEY);
        assertThat(report.whole().trips()).isEqualTo(3);
        assertThat(report.byDayPart().get(DayPart.MORNING).trips()).isEqualTo(2);
    }

    static Stream<Executable> nullArguments() {
        return Stream.of(
                () -> PunctualityReport.of(null, List.of(), MADRID),
                () -> PunctualityReport.of(KEY, null, MADRID),
                () -> PunctualityReport.of(KEY, List.of(aLineServiceDay().withTrips(aTrip("T1", "2026-12-28T07:10:00Z")).build()), null));
    }

    @ParameterizedTest
    @MethodSource("nullArguments")
    void shouldRejectNullValues(Executable creation) {
        assertThatThrownBy(creation::execute).isInstanceOf(NullPointerException.class);
    }
}
