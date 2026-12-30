package es.codeurjc.students.trainfyre.ingest.infrastructure.adapter.in.gtfs.gtfsstatic.renfe;

import es.codeurjc.students.trainfyre.ingest.infrastructure.adapter.in.gtfs.gtfsstatic.MapLine;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import static org.assertj.core.api.Assertions.assertThat;

class RenfeTimetableMappingTest {

    private final RenfeTimetableMapping mapping = new RenfeTimetableMapping();

    @ParameterizedTest(name = "{0} is the line {2} of the map {1}")
    @CsvSource({"10T0017C5, 10, C5", "10T0061C8a, 10, C8", "51T0219R3, 51, R3"})
    void shouldFindTheLineOfARouteWithTheIdsOfTheMaps(String routeId, String map, String line) {
        assertThat(mapping.lineOf(routeId)).contains(new MapLine(map, line));
    }

    @Test
    void shouldFindNoLineInARouteThatIsNotOfRenfe() {
        assertThat(mapping.lineOf("027")).isEmpty();
    }

    @Test
    void shouldReadTheTimetableOfTheSameProviderAsTheMaps() {
        assertThat(mapping.provider()).isEqualTo(RenfeMapMapping.PROVIDER_ID);
    }

    @Test
    void shouldKeepTheIdsOfTheTripsAndTheirDetail() {
        assertThat(mapping.keepsTripIds()).isTrue();
        assertThat(mapping.keepsDetail()).isTrue();
    }
}
