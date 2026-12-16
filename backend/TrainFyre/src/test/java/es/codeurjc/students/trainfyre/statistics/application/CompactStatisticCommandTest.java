package es.codeurjc.students.trainfyre.statistics.application;

import es.codeurjc.students.trainfyre.statistics.application.port.in.command.CompactStatisticCommand;
import es.codeurjc.students.trainfyre.statistics.domain.Granularity;
import es.codeurjc.students.trainfyre.statistics.domain.MapTarget;
import es.codeurjc.students.trainfyre.statistics.domain.StatisticKey;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class CompactStatisticCommandTest {

    private static final StatisticKey PARENT_KEY = new StatisticKey(
            new MapTarget(UUID.fromString("00000000-0000-0000-0000-000000000001")),
            Granularity.MONTH,
            LocalDate.of(2026, 3, 1));

    @Test
    void shouldThrowNullPointerExceptionWhenParentKeyIsNull() {
        assertThatThrownBy(() -> new CompactStatisticCommand(null)).isInstanceOf(NullPointerException.class);
    }

    @Test
    void shouldKeepTheParentKey() {
        assertThat(new CompactStatisticCommand(PARENT_KEY).parentKey()).isEqualTo(PARENT_KEY);
    }
}
