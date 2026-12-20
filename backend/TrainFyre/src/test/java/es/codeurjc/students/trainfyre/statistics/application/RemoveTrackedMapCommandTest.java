package es.codeurjc.students.trainfyre.statistics.application;

import es.codeurjc.students.trainfyre.statistics.application.port.in.command.RemoveTrackedMapCommand;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class RemoveTrackedMapCommandTest {

    @Test
    void shouldThrowNullPointerExceptionWhenMapIdIsNull() {
        assertThatThrownBy(() -> new RemoveTrackedMapCommand(null)).isInstanceOf(NullPointerException.class);
    }

    @Test
    void shouldKeepTheMapId() {
        UUID mapId = UUID.fromString("00000000-0000-0000-0000-000000000001");

        assertThat(new RemoveTrackedMapCommand(mapId).mapId()).isEqualTo(mapId);
    }
}
