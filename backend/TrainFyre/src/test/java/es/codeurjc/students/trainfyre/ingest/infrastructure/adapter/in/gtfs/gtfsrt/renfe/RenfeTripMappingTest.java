package es.codeurjc.students.trainfyre.ingest.infrastructure.adapter.in.gtfs.gtfsrt.renfe;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.net.URI;

import static org.assertj.core.api.Assertions.assertThat;

class RenfeTripMappingTest {

    private static final RenfeTripMapping MAPPING =
            new RenfeTripMapping(RenfeTripMapping.DEFAULT_POSITIONS_URL, RenfeTripMapping.DEFAULT_FORECASTS_URL);

    @Test
    void shouldReadTheFeedsItIsGivenForTheRenfeProvider() {
        RenfeTripMapping mapping = new RenfeTripMapping("http://renfe.test/positions.pb", "http://renfe.test/forecasts.pb");

        assertThat(mapping.provider()).isEqualTo("renfe");
        assertThat(mapping.positionsUri()).isEqualTo(URI.create("http://renfe.test/positions.pb"));
        assertThat(mapping.forecastsUri()).isEqualTo(URI.create("http://renfe.test/forecasts.pb"));
    }

    @ParameterizedTest(name = "{0} is of the map {1}")
    @CsvSource({"3060D23657C4, 30", "1060D27309C4a, 10", "5160D15874R11, 51", "4060D75027RG1, 40"})
    void shouldTakeTheMapFromTheIdOfTheTrip(String tripId, String map) {
        assertThat(MAPPING.mapOf(tripId)).contains(map);
    }

    @ParameterizedTest(name = "[{index}] \"{0}\"")
    @ValueSource(strings = {"", "23657", "C4-23657", "306D23657C4", "3060D23657"})
    void shouldNotGuessTheMapOfAnotherKindOfId(String tripId) {
        assertThat(MAPPING.mapOf(tripId)).isEmpty();
    }

    @ParameterizedTest(name = "{0} is at the platform {1}")
    @CsvSource({"C5-27757-PLATF.(1), 1", "C4-23657-PLATF.(8), 8", "R1-25793-PLATF.(9AM), 9AM"})
    void shouldTakeThePlatformFromTheLabelOfTheTrain(String label, String platform) {
        assertThat(MAPPING.platformIn(label)).contains(platform);
    }

    @ParameterizedTest(name = "[{index}] \"{0}\"")
    @ValueSource(strings = {"", "C5-23737", "C5-23737-PLATF.()"})
    void shouldNotFindAPlatformThatTheLabelDoesNotName(String label) {
        assertThat(MAPPING.platformIn(label)).isEmpty();
    }

    @Test
    void shouldTellTheStopsFromTheOneThatRenfeWritesWhenItDoesNotKnowIt() {
        assertThat(MAPPING.isStop("51003")).isTrue();
        assertThat(MAPPING.isStop("00000")).isFalse();
    }
}
