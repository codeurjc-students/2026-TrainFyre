package es.codeurjc.students.trainfyre.ingest.infrastructure.adapter.in.gtfs.gtfsstatic;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class GtfsTimeTest {

    private static final ZoneId MADRID = ZoneId.of("Europe/Madrid");

    @ParameterizedTest(name = "{0}: {2} of the service day {1}")
    @CsvSource({
            "an hour of the day,                    2026-12-28, 08:10:30, 2026-12-28T07:10:30Z",
            "an hour with one digit,                2026-12-28, 8:10:30,  2026-12-28T07:10:30Z",
            "the start of the day,                  2026-12-28, 00:00:00, 2026-12-27T23:00:00Z",
            "after midnight of the next day,        2026-12-28, 25:09:00, 2026-12-29T00:09:00Z",
            "before the clock goes forward,         2027-03-28, 01:30:00, 2027-03-27T23:30:00Z",
            "the day that the clock goes forward,   2027-03-28, 08:10:00, 2027-03-28T06:10:00Z",
            "the day that the clock goes back,      2027-10-31, 08:10:00, 2027-10-31T07:10:00Z",
            "the night that the clock goes forward, 2027-03-27, 27:30:00, 2027-03-28T02:30:00Z"
    })
    void shouldCountTheHoursFromTwelveHoursBeforeTheNoonOfTheServiceDay(String scenario, LocalDate day, String time, Instant expected) {
        assertThat(GtfsTime.parse(time).on(day, MADRID)).isEqualTo(expected);
    }

    @ParameterizedTest(name = "[{index}] ''{0}''")
    @NullSource
    @ValueSource(strings = {"", "8:10", "08:60:00", "08:10:60", "-1:10:00", "eight"})
    void shouldRejectWhatIsNotAnHour(String time) {
        assertThatThrownBy(() -> GtfsTime.parse(time)).isInstanceOf(IllegalArgumentException.class);
    }
}
