package es.codeurjc.students.trainfyre.ingest.infrastructure.adapter.in.gtfs.renfe;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

import static org.assertj.core.api.Assertions.assertThat;

class RenfeRouteIdTest {

    @ParameterizedTest(name = "{0} is line {2} of nucleus {1}")
    @CsvSource({"10T0017C5,10,C5", "10T0013C4a,10,C4", "10T0027C8b,10,C8", "30T0003C10,30,C10", "10T0001C1  ,10,C1"})
    void shouldReadTheNucleusAndTheLineWithoutItsVariantLetter(String routeId, String nucleus, String line) {
        assertThat(RenfeRouteId.parse(routeId)).contains(new RenfeRouteId(nucleus, line));
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"4__1___", "027"})
    void shouldReadNothingWhenTheIdDoesNotFollowTheFormatOfRenfe(String routeId) {
        assertThat(RenfeRouteId.parse(routeId)).isEmpty();
    }

    @Test
    void shouldKeepALowercaseLetterThatDoesNotFollowTheLineNumber() {
        assertThat(RenfeRouteId.parse("10T0001Ra")).contains(new RenfeRouteId("10", "Ra"));
    }
}
