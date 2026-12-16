package es.codeurjc.students.trainfyre.statistics.domain;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class TrackedLineTest {

    @Test
    void shouldThrowNullPointerExceptionWhenLineIdIsNull() {
        assertThatThrownBy(() -> new TrackedLine(null, "C1")).isInstanceOf(NullPointerException.class);
    }

    @Test
    void shouldThrowNullPointerExceptionWhenExternalIdIsNull() {
        assertThatThrownBy(() -> new TrackedLine(1L, null)).isInstanceOf(NullPointerException.class);
    }

    @ParameterizedTest
    @ValueSource(strings = {"", " ", "\t"})
    void shouldThrowIllegalArgumentExceptionWhenExternalIdIsBlank(String externalId) {
        assertThatThrownBy(() -> new TrackedLine(1L, externalId)).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void shouldKeepTheLineIdAndTheExternalId() {
        TrackedLine line = new TrackedLine(7L, "C1");

        assertThat(line.lineId()).isEqualTo(7L);
        assertThat(line.externalId()).isEqualTo("C1");
    }
}
