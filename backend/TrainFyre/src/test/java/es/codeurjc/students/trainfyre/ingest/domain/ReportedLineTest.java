package es.codeurjc.students.trainfyre.ingest.domain;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ReportedLineTest {

    private static final String EXTERNAL_ID = "027";
    private static final LineName NAME = new LineName("27", "Glorieta de Embajadores - Plaza de Castilla");
    private static final LineColors COLORS = new LineColors("0178BC", "FFFFFF");

    @Test
    void shouldKeepItsValuesWhenTheyAreValid() {
        ReportedLine line = new ReportedLine(EXTERNAL_ID, NAME, TransportMode.BUS, COLORS);

        assertThat(line.externalId()).isEqualTo(EXTERNAL_ID);
        assertThat(line.name()).isEqualTo(NAME);
        assertThat(line.mode()).isEqualTo(TransportMode.BUS);
        assertThat(line.colors()).isEqualTo(COLORS);
    }

    @Test
    void shouldAcceptALineWithoutColorsBecauseProvidersMayNotPublishThem() {
        ReportedLine line = new ReportedLine(EXTERNAL_ID, NAME, TransportMode.BUS, null);

        assertThat(line.colors()).isNull();
    }

    @Test
    void shouldStripTheExternalId() {
        ReportedLine line = new ReportedLine("  " + EXTERNAL_ID + "\t", NAME, TransportMode.BUS, COLORS);

        assertThat(line.externalId()).isEqualTo(EXTERNAL_ID);
    }

    @Test
    void shouldKeepTheCaseOfTheExternalId() {
        assertThat(new ReportedLine("c4a", NAME, TransportMode.RAIL, COLORS))
                .isNotEqualTo(new ReportedLine("C4A", NAME, TransportMode.RAIL, COLORS));
    }

    @Test
    void shouldRejectNullExternalId() {
        assertThatThrownBy(() -> new ReportedLine(null, NAME, TransportMode.BUS, COLORS))
                .isInstanceOf(NullPointerException.class);
    }

    @ParameterizedTest(name = "[{index}] externalId=''{0}''")
    @ValueSource(strings = {"", " ", "\t"})
    void shouldRejectEmptyOrBlankExternalId(String externalId) {
        assertThatThrownBy(() -> new ReportedLine(externalId, NAME, TransportMode.BUS, COLORS))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void shouldRejectNullName() {
        assertThatThrownBy(() -> new ReportedLine(EXTERNAL_ID, null, TransportMode.BUS, COLORS))
                .isInstanceOf(NullPointerException.class);
    }

    @Test
    void shouldRejectNullMode() {
        assertThatThrownBy(() -> new ReportedLine(EXTERNAL_ID, NAME, null, COLORS))
                .isInstanceOf(NullPointerException.class);
    }
}
