package es.codeurjc.students.trainfyre.ingest.infrastructure.adapter.in.gtfs.gtfsrt.renfe;

import es.codeurjc.students.trainfyre.ingest.infrastructure.adapter.in.gtfs.gtfsrt.renfe.SpanishSchedule;
import es.codeurjc.students.trainfyre.ingest.infrastructure.adapter.in.gtfs.gtfsrt.renfe.TimeWindow;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.List;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;

class SpanishScheduleTest {

    private static final ZoneId MADRID = ZoneId.of("Europe/Madrid");
    private static final ZonedDateTime PUBLISHED = at(2026, 12, 1, 12, 11);

    private static ZonedDateTime at(int year, int month, int day, int hour, int minute) {
        return ZonedDateTime.of(year, month, day, hour, minute, 0, 0, MADRID);
    }

    private static TimeWindow window(ZonedDateTime start, ZonedDateTime end) {
        return new TimeWindow(start, end);
    }

    private static List<TimeWindow> windowsIn(String text) {
        return SpanishSchedule.windowsIn(text, PUBLISHED, MADRID);
    }

    @Test
    void shouldReadOneWindowForEachDayOfARangeWithTheHoursFromTheStartOfServiceUntilAGivenTime() {
        String text = "Por obras de mejora, del 5 al 8 de diciembre desde inicio de servicio hasta las 08:00h, los trenes no prestarán servicio.";

        assertThat(windowsIn(text)).containsExactly(
                window(at(2026, 12, 5, 5, 0), at(2026, 12, 5, 8, 0)),
                window(at(2026, 12, 6, 5, 0), at(2026, 12, 6, 8, 0)),
                window(at(2026, 12, 7, 5, 0), at(2026, 12, 7, 8, 0)),
                window(at(2026, 12, 8, 5, 0), at(2026, 12, 8, 8, 0)));
    }

    @Test
    void shouldJoinTheDaysOfAListWhenNoHoursLimitThem() {
        String text = "Por obras, los días 5, 6, 7 y 8 de diciembre, los trenes no prestarán servicio.";

        assertThat(windowsIn(text)).containsExactly(window(at(2026, 12, 5, 0, 0), at(2026, 12, 9, 0, 0)));
    }

    @Test
    void shouldKeepSeparateWindowsForDaysThatDoNotTouch() {
        assertThat(windowsIn("Los días 5 y 7 de diciembre no habrá servicio.")).containsExactly(
                window(at(2026, 12, 5, 0, 0), at(2026, 12, 6, 0, 0)),
                window(at(2026, 12, 7, 0, 0), at(2026, 12, 8, 0, 0)));
    }

    @Test
    void shouldReadARangeBetweenTwoMonths() {
        ZonedDateTime published = at(2026, 11, 10, 9, 0);

        assertThat(SpanishSchedule.windowsIn("del 12 de noviembre al 14 de diciembre se modifica el servicio", published, MADRID))
                .containsExactly(window(at(2026, 11, 12, 0, 0), at(2026, 12, 15, 0, 0)));
    }

    @Test
    void shouldReadAnOpeningWithNoEnd() {
        assertThat(windowsIn("Entran en vigor nuevos horarios a partir del 30 de noviembre."))
                .containsExactly(window(at(2026, 11, 30, 0, 0), null));
    }

    @ParameterizedTest(name = "[{index}] {0}")
    @ValueSource(strings = {
            "Desde el día 3 de diciembre, el transporte de bicicletas se rige por las condiciones generales.",
            "Desde el 3 de diciembre se modifica el servicio."
    })
    void shouldReadADayFromWhichTheNoticeAppliesAsAnOpeningWithNoEnd(String text) {
        assertThat(windowsIn(text)).containsExactly(window(at(2026, 12, 3, 0, 0), null));
    }

    @ParameterizedTest(name = "[{index}] {0}")
    @ValueSource(strings = {
            "Desde el 3 de diciembre hasta el 7 de diciembre se modifica el servicio.",
            "Desde el 3 hasta el 7 de diciembre se modifica el servicio."
    })
    void shouldReadTheEndOfANoticeThatAlsoSaysFromWhichDayItApplies(String text) {
        assertThat(windowsIn(text)).containsExactly(window(PUBLISHED, at(2026, 12, 8, 0, 0)));
    }

    @Test
    void shouldReadASingleDayThatLastsAllDay() {
        assertThat(windowsIn("El día 3 de diciembre no habrá servicio."))
                .containsExactly(window(at(2026, 12, 3, 0, 0), at(2026, 12, 4, 0, 0)));
    }

    @Test
    void shouldReadAClosingFromTheMomentTheAlertWasPublished() {
        assertThat(windowsIn("Servicio modificado hasta el 14 de diciembre."))
                .containsExactly(window(PUBLISHED, at(2026, 12, 15, 0, 0)));
    }

    @Test
    void shouldReadAnOvernightWindowThatEndsTheNextDay() {
        assertThat(windowsIn("El 5 de diciembre, de 22:00 a 05:00, no habrá trenes."))
                .containsExactly(window(at(2026, 12, 5, 22, 0), at(2026, 12, 6, 5, 0)));
    }

    @Test
    void shouldReadTheYearWhenTheTextSaysIt() {
        assertThat(windowsIn("El 5 de enero de 2028 no habrá servicio."))
                .containsExactly(window(at(2028, 1, 5, 0, 0), at(2028, 1, 6, 0, 0)));
    }

    @Test
    void shouldUseTheNextYearForDaysThatWouldBeMonthsBeforeThePublication() {
        ZonedDateTime published = at(2026, 12, 20, 9, 0);

        assertThat(SpanishSchedule.windowsIn("Del 30 de diciembre al 2 de enero no habrá servicio.", published, MADRID))
                .containsExactly(window(at(2026, 12, 30, 0, 0), at(2027, 1, 3, 0, 0)));
    }

    @ParameterizedTest(name = "[{index}] {0}")
    @ValueSource(strings = {
            "Tren con salida a las 15:03h con destino Sevilla circula con una demora de 17 minutos.",
            "Ascensor de la estación de Majadahonda fuera de servicio.",
            "Del 30 al 31 de febrero no habrá servicio.",
            ""
    })
    void shouldHaveNoWindowsWhenTheTextHasNoValidDays(String text) {
        assertThat(windowsIn(text)).isEmpty();
    }

    static Stream<Arguments> hoursWithoutDays() {
        return Stream.of(
                Arguments.of("a departure time is not a schedule", "Tren con salida a las 15:03h hacia Sevilla."),
                Arguments.of("hours alone are not a schedule", "Desde las 22:00 hasta las 05:00 habrá obras.")
        );
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("hoursWithoutDays")
    void shouldIgnoreHoursThatComeWithNoDays(String scenario, String text) {
        assertThat(windowsIn(text)).isEmpty();
    }
}
