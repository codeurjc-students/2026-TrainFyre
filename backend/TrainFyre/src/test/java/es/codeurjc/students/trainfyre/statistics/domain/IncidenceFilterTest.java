package es.codeurjc.students.trainfyre.statistics.domain;

import es.codeurjc.students.trainfyre.common.domain.DataSource;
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

class IncidenceFilterTest {

    /** Of the map renfe/10, from 10:00 to 12:00 in Madrid. */
    private static final Incidence INCIDENCE = anIncidence()
            .withAffectedNetwork(new AffectedNetwork(new DataSource("renfe", "10"), List.of("C3")))
            .withOccurrence(new Occurrence(ZonedDateTime.parse("2026-12-22T10:00:00+01:00"), Duration.ofHours(2)))
            .build();

    @Test
    void shouldMatchEveryIncidenceWhenNothingIsAsked() {
        assertThat(IncidenceFilter.NONE.matches(INCIDENCE)).isTrue();
    }

    @ParameterizedTest(name = "{0}/{1} matches: {2}")
    @CsvSource({"renfe, 10, true", "renfe, 30, false", "emt-madrid, 10, false"})
    void shouldMatchTheIncidencesOfTheMapOnlyWhenItsProviderIsTheSameToo(String provider, String mapExternalId, boolean matches) {
        assertThat(new IncidenceFilter(new DataSource(provider, mapExternalId), null).matches(INCIDENCE)).isEqualTo(matches);
    }

    @ParameterizedTest(name = "at {0}: {1}")
    @CsvSource({
            "2026-12-22T08:59:59Z, false",
            "2026-12-22T09:00:00Z, true",
            "2026-12-22T10:59:59Z, true",
            "2026-12-22T11:00:00Z, false"
    })
    void shouldMatchTheCurrentIncidencesFromTheirStartUntilJustBeforeTheirEnd(Instant now, boolean matches) {
        assertThat(new IncidenceFilter(null, now).matches(INCIDENCE)).isEqualTo(matches);
    }

    /** Nobody has said how long it lasts, and it would be over before anyone could read it. */
    @ParameterizedTest(name = "at {0}: {1}")
    @CsvSource({
            "2026-12-22T08:59:59Z, false",
            "2026-12-22T09:00:00Z, true",
            "2026-12-22T14:59:59Z, true",
            "2026-12-22T15:00:00Z, false"
    })
    void shouldMatchANoticeWithoutDurationDuringSixHours(Instant now, boolean matches) {
        Incidence notice = anIncidence().withOccurrence(new Occurrence(ZonedDateTime.parse("2026-12-22T10:00:00+01:00"), Duration.ZERO)).build();

        assertThat(new IncidenceFilter(null, now).matches(notice)).isEqualTo(matches);
    }

    @Test
    void shouldAskForEverythingAtOnceWhenAMapAndAnInstantAreGiven() {
        Instant during = Instant.parse("2026-12-22T10:00:00Z");

        assertThat(new IncidenceFilter(new DataSource("renfe", "10"), during).matches(INCIDENCE)).isTrue();
        assertThat(new IncidenceFilter(new DataSource("renfe", "30"), during).matches(INCIDENCE)).isFalse();
    }

}
