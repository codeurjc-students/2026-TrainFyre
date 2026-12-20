package es.codeurjc.students.trainfyre.statistics.application;

import es.codeurjc.students.trainfyre.statistics.application.port.in.command.RunStatisticsCycleCommand;
import org.junit.jupiter.api.Test;

import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class RunStatisticsCycleCommandTest {

    @Test
    void shouldThrowNullPointerExceptionWhenNowIsNull() {
        assertThatThrownBy(() -> new RunStatisticsCycleCommand(null)).isInstanceOf(NullPointerException.class);
    }

    @Test
    void shouldKeepNow() {
        Instant now = Instant.parse("2026-03-23T10:00:00Z");

        assertThat(new RunStatisticsCycleCommand(now).now()).isEqualTo(now);
    }
}
