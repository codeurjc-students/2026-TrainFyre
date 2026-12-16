package es.codeurjc.students.trainfyre.network.domain.event;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class SynchronizedLineTest {

    @Test
    void shouldThrowNullPointerExceptionWhenLineIdIsNull() {
        assertThatThrownBy(() -> new SynchronizedLine(null, "C1")).isInstanceOf(NullPointerException.class);
    }

    @ParameterizedTest
    @NullSource
    void shouldThrowNullPointerExceptionWhenExternalIdIsNull(String externalId) {
        assertThatThrownBy(() -> new SynchronizedLine(1L, externalId)).isInstanceOf(NullPointerException.class);
    }

    @ParameterizedTest
    @ValueSource(strings = {"", " ", "\t"})
    void shouldThrowIllegalArgumentExceptionWhenExternalIdIsBlank(String externalId) {
        assertThatThrownBy(() -> new SynchronizedLine(1L, externalId)).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void shouldKeepTheLineIdAndTheExternalId() {
        SynchronizedLine line = new SynchronizedLine(7L, "C1");

        assertThat(line.lineId()).isEqualTo(7L);
        assertThat(line.externalId()).isEqualTo("C1");
    }
}
