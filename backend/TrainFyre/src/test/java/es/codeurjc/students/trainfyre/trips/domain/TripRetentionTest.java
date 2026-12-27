package es.codeurjc.students.trainfyre.trips.domain;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.time.Instant;
import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class TripRetentionTest {

    @ParameterizedTest(name = "at {0} the first day that is kept is {1}")
    @CsvSource({"2027-01-08T00:00:00Z, 2027-01-01", "2027-01-08T23:59:59Z, 2027-01-01"})
    void shouldKeepTheDetailOfTheLastDaysBesidesToday(Instant now, LocalDate firstDay) {
        assertThat(new TripRetention(7).firstDayKept(now)).isEqualTo(firstDay);
    }

    @ParameterizedTest
    @ValueSource(ints = {0, -1})
    void shouldRejectDaysThatAreNotPositive(int days) {
        assertThatThrownBy(() -> new TripRetention(days)).isInstanceOf(IllegalArgumentException.class);
    }
}
