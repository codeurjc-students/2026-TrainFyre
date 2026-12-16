package es.codeurjc.students.trainfyre.network.domain.event;

import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class TransportMapRemovedTest {

    @Test
    void shouldThrowNullPointerExceptionWhenMapIdIsNull() {
        assertThatThrownBy(() -> new TransportMapRemoved(null)).isInstanceOf(NullPointerException.class);
    }

    @Test
    void shouldKeepTheMapId() {
        UUID mapId = UUID.fromString("00000000-0000-0000-0000-000000000001");

        assertThat(new TransportMapRemoved(mapId).mapId()).isEqualTo(mapId);
    }
}
