package es.codeurjc.students.trainfyre.ingest.infrastructure.adapter.in.gtfs.gtfsstatic.emtmadrid;

import es.codeurjc.students.trainfyre.ingest.infrastructure.adapter.in.gtfs.gtfsstatic.MapLine;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class EmtMadridTimetableMappingTest {

    private final EmtMadridTimetableMapping mapping = new EmtMadridTimetableMapping();

    @Test
    void shouldFindTheLineOfARouteInTheOnlyMapOfEmt() {
        assertThat(mapping.provider()).isEqualTo("emt-madrid");
        assertThat(mapping.lineOf("001")).contains(new MapLine("madrid", "001"));
        assertThat(mapping.lineOf(null)).isEmpty();
    }

    @Test
    void shouldNotTrustTheTripIdsBecauseTheyAreOrdinalsThatChangeWithEachFile() {
        assertThat(mapping.keepsTripIds()).isFalse();
    }

    @Test
    void shouldNotKeepTheDetailOfADayThatIsOverBecauseNobodySaysHowTheBusesWent() {
        assertThat(mapping.keepsDetail()).isFalse();
    }
}
