package es.codeurjc.students.trainfyre.ingest.domain;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ReportedStopTest {

    private static final GeoPoint LOCATION = new GeoPoint(40.4065, -3.6895);

    @Test
    void shouldKeepItsValuesWithoutTheSpacesAround() {
        ReportedStop stop = new ReportedStop(" par_4_1 ", " est_90_21 ", " Atocha ", LOCATION);

        assertThat(stop).isEqualTo(new ReportedStop("par_4_1", "est_90_21", "Atocha", LOCATION));
        assertThat(stop.externalId()).isEqualTo("par_4_1");
        assertThat(stop.stationExternalId()).isEqualTo("est_90_21");
        assertThat(stop.name()).isEqualTo("Atocha");
        assertThat(stop.location()).isEqualTo(LOCATION);
    }

    @ParameterizedTest(name = "[{index}] station=''{0}''")
    @NullSource
    @ValueSource(strings = {"", " "})
    void shouldHaveNoStationWhenTheProviderDoesNotGiveIt(String station) {
        assertThat(new ReportedStop("18000", station, "Atocha", LOCATION).stationExternalId()).isNull();
    }

    @ParameterizedTest(name = "[{index}] ''{0}''")
    @ValueSource(strings = {"", " "})
    void shouldRejectBlankExternalIdOrName(String blank) {
        assertThatThrownBy(() -> new ReportedStop(blank, null, "Atocha", LOCATION)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new ReportedStop("18000", null, blank, LOCATION)).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void shouldRejectNullValues() {
        assertThatThrownBy(() -> new ReportedStop(null, null, "Atocha", LOCATION)).isInstanceOf(NullPointerException.class);
        assertThatThrownBy(() -> new ReportedStop("18000", null, null, LOCATION)).isInstanceOf(NullPointerException.class);
        assertThatThrownBy(() -> new ReportedStop("18000", null, "Atocha", null)).isInstanceOf(NullPointerException.class);
    }
}
