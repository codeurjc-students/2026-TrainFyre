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
        assertThatThrownBy(() -> new SynchronizedLine(null, "C1", "C1")).isInstanceOf(NullPointerException.class);
    }

    @ParameterizedTest
    @NullSource
    void shouldThrowNullPointerExceptionWhenExternalIdIsNull(String externalId) {
        assertThatThrownBy(() -> new SynchronizedLine(1L, externalId, externalId)).isInstanceOf(NullPointerException.class);
    }

    @ParameterizedTest
    @ValueSource(strings = {"", " ", "\t"})
    void shouldThrowIllegalArgumentExceptionWhenExternalIdIsBlank(String externalId) {
        assertThatThrownBy(() -> new SynchronizedLine(1L, externalId, externalId)).isInstanceOf(IllegalArgumentException.class);
    }

    @ParameterizedTest
    @NullSource
    void shouldThrowNullPointerExceptionWhenCodeIsNull(String code) {
        assertThatThrownBy(() -> new SynchronizedLine(1L, "C1", code)).isInstanceOf(NullPointerException.class);
    }

    @ParameterizedTest
    @ValueSource(strings = {"", " ", "	"})
    void shouldThrowIllegalArgumentExceptionWhenCodeIsBlank(String code) {
        assertThatThrownBy(() -> new SynchronizedLine(1L, "C1", code)).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void shouldKeepTheLineIdTheExternalIdAndTheCode() {
        SynchronizedLine line = new SynchronizedLine(7L, "C1", "C1 Atocha");

        assertThat(line.lineId()).isEqualTo(7L);
        assertThat(line.externalId()).isEqualTo("C1");
        assertThat(line.code()).isEqualTo("C1 Atocha");
    }
}
