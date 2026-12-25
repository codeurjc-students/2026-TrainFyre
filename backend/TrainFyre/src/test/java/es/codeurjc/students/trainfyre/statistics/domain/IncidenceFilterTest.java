package es.codeurjc.students.trainfyre.statistics.domain;

import es.codeurjc.students.trainfyre.common.domain.Occurrence;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.time.Duration;
import java.time.Instant;
import java.time.ZonedDateTime;
import java.util.List;

import static es.codeurjc.students.trainfyre.statistics.IncidenceTestBuilder.anIncidence;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

class IncidenceFilterTest {

    /** Of the map renfe/10, from 10:00 to 12:00 in Madrid. */
    private static final Incidence INCIDENCE = anIncidence()
            .withAffectedNetwork(new AffectedNetwork("renfe", "10", List.of("C3")))
            .withOccurrence(new Occurrence(ZonedDateTime.parse("2026-12-22T10:00:00+01:00"), Duration.ofHours(2)))
            .build();

    @Test
    void shouldMatchEveryIncidenceWhenNothingIsAsked() {
        assertThat(IncidenceFilter.NONE.matches(INCIDENCE)).isTrue();
    }

    @ParameterizedTest(name = "{0}/{1} matches: {2}")
    @CsvSource({"renfe, 10, true", "renfe, 30, false", "emt-madrid, 10, false"})
    void shouldMatchTheIncidencesOfTheMapOnlyWhenItsProviderIsTheSameToo(String provider, String mapExternalId, boolean matches) {
        assertThat(new IncidenceFilter(provider, mapExternalId, null).matches(INCIDENCE)).isEqualTo(matches);
    }

    @ParameterizedTest(name = "at {0}: {1}")
    @CsvSource({
            "2026-12-22T08:59:59Z, false",
            "2026-12-22T09:00:00Z, true",
            "2026-12-22T10:59:59Z, true",
            "2026-12-22T11:00:00Z, false"
    })
    void shouldMatchTheCurrentIncidencesFromTheirStartUntilJustBeforeTheirEnd(Instant now, boolean matches) {
        assertThat(new IncidenceFilter(null, null, now).matches(INCIDENCE)).isEqualTo(matches);
    }

    @Test
    void shouldAskForEverythingAtOnceWhenAMapAndAnInstantAreGiven() {
        Instant during = Instant.parse("2026-12-22T10:00:00Z");

        assertThat(new IncidenceFilter("renfe", "10", during).matches(INCIDENCE)).isTrue();
        assertThat(new IncidenceFilter("renfe", "30", during).matches(INCIDENCE)).isFalse();
    }

    @ParameterizedTest(name = "provider ''{0}'', map ''{1}''")
    @CsvSource(value = {"renfe, null", "null, 10", "'', 10", "renfe, ' '"}, nullValues = "null")
    void shouldRejectAMapThatIsNotFullyIdentified(String provider, String mapExternalId) {
        assertThatIllegalArgumentException()
                .isThrownBy(() -> new IncidenceFilter(provider, mapExternalId, null))
                .withMessage("provider and map external id should be given together and not be blank");
    }
}
