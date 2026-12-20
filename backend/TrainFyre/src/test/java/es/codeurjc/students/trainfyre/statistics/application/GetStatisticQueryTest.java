package es.codeurjc.students.trainfyre.statistics.application;

import es.codeurjc.students.trainfyre.statistics.application.port.in.query.GetStatisticQuery;
import es.codeurjc.students.trainfyre.statistics.domain.Granularity;
import es.codeurjc.students.trainfyre.statistics.domain.MapTarget;
import es.codeurjc.students.trainfyre.statistics.domain.StatisticKey;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class GetStatisticQueryTest {

    private static final StatisticKey KEY = new StatisticKey(
            new MapTarget(UUID.fromString("00000000-0000-0000-0000-000000000001")),
            Granularity.MONTH,
            LocalDate.of(2026, 3, 1));

    @Test
    void shouldThrowNullPointerExceptionWhenKeyIsNull() {
        assertThatThrownBy(() -> new GetStatisticQuery(null)).isInstanceOf(NullPointerException.class);
    }

    @Test
    void shouldKeepTheKey() {
        assertThat(new GetStatisticQuery(KEY).key()).isEqualTo(KEY);
    }
}
