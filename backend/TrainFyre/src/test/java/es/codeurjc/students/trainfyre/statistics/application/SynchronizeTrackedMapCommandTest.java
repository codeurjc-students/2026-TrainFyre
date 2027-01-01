package es.codeurjc.students.trainfyre.statistics.application;

import es.codeurjc.students.trainfyre.common.domain.DataSource;
import es.codeurjc.students.trainfyre.statistics.application.port.in.command.SynchronizeTrackedMapCommand;
import es.codeurjc.students.trainfyre.statistics.domain.TrackedMap;
import org.junit.jupiter.api.Test;

import java.time.ZoneId;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class SynchronizeTrackedMapCommandTest {

    private static final TrackedMap MAP = TrackedMap.of(
            UUID.fromString("00000000-0000-0000-0000-000000000001"), new DataSource("renfe", "madrid"), ZoneId.of("Europe/Madrid"), List.of());

    @Test
    void shouldThrowNullPointerExceptionWhenMapIsNull() {
        assertThatThrownBy(() -> new SynchronizeTrackedMapCommand(null)).isInstanceOf(NullPointerException.class);
    }

    @Test
    void shouldKeepTheMap() {
        assertThat(new SynchronizeTrackedMapCommand(MAP).map()).isEqualTo(MAP);
    }
}
