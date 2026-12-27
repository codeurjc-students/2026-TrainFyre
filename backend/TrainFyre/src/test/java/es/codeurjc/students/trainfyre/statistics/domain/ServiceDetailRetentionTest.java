package es.codeurjc.students.trainfyre.statistics.domain;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.time.Instant;
import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ServiceDetailRetentionTest {

    private static final Instant NOW = Instant.parse("2027-01-08T10:00:00Z");

    @ParameterizedTest(name = "{0} is over: {1}")
    @CsvSource({"2026-12-31, true", "2027-01-01, false", "2027-01-08, false"})
    void shouldKeepTheDetailOfTheLastDaysBesidesToday(LocalDate serviceDate, boolean over) {
        assertThat(new ServiceDetailRetention(7).isOver(serviceDate, NOW)).isEqualTo(over);
    }

    @ParameterizedTest
    @ValueSource(ints = {-1, 0, 6})
    void shouldNeedTheDaysThatTheStatisticsReview(int days) {
        assertThatThrownBy(() -> new ServiceDetailRetention(days)).isInstanceOf(IllegalArgumentException.class);
    }
}
