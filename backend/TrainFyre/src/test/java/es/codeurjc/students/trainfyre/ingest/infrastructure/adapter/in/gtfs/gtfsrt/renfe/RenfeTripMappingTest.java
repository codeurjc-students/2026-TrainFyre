package es.codeurjc.students.trainfyre.ingest.infrastructure.adapter.in.gtfs.gtfsrt.renfe;

import org.junit.jupiter.api.Test;

import java.net.URI;

import static org.assertj.core.api.Assertions.assertThat;

class RenfeTripMappingTest {

    @Test
    void shouldReadTheFeedsItIsGivenForTheRenfeProvider() {
        RenfeTripMapping mapping = new RenfeTripMapping("http://renfe.test/positions.pb", "http://renfe.test/forecasts.pb");

        assertThat(mapping.provider()).isEqualTo("renfe");
        assertThat(mapping.positionsUri()).isEqualTo(URI.create("http://renfe.test/positions.pb"));
        assertThat(mapping.forecastsUri()).isEqualTo(URI.create("http://renfe.test/forecasts.pb"));
    }
}
