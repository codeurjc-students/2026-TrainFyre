package es.codeurjc.students.trainfyre.common.domain;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class LineSourceTest {

    private static final DataSource MADRID = new DataSource("renfe", "10");

    @Test
    void shouldBeTheSameLineOnlyInTheSameMap() {
        assertThat(new LineSource(MADRID, "C5"))
                .isEqualTo(new LineSource(new DataSource("RENFE", "10"), "C5"))
                .isNotEqualTo(new LineSource(new DataSource("renfe", "20"), "C5"))
                .isNotEqualTo(new LineSource(MADRID, "C3"));
    }

    @Test
    void shouldStripItsExternalIdAndKeepItsCase() {
        assertThat(new LineSource(MADRID, " C5a\t").externalId()).isEqualTo("C5a");
    }

    @Test
    void shouldRejectNullValues() {
        assertThatThrownBy(() -> new LineSource(null, "C5")).isInstanceOf(NullPointerException.class);
        assertThatThrownBy(() -> new LineSource(MADRID, null)).isInstanceOf(NullPointerException.class);
    }

    @ParameterizedTest(name = "[{index}] external id \"{0}\"")
    @ValueSource(strings = {"", " ", "\t"})
    void shouldRejectABlankExternalId(String blank) {
        assertThatThrownBy(() -> new LineSource(MADRID, blank)).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void shouldBeWrittenAsItsIdsFromTheMapToTheLine() {
        assertThat(new LineSource(MADRID, "C5")).hasToString("renfe/10/C5");
    }
}
