package es.codeurjc.students.trainfyre.statistics.infrastructure.out;

import es.codeurjc.students.trainfyre.PostgresTestConfiguration;
import es.codeurjc.students.trainfyre.statistics.domain.SourceCoverage;
import es.codeurjc.students.trainfyre.statistics.domain.SourceCoverageId;
import es.codeurjc.students.trainfyre.statistics.domain.SourceKind;
import es.codeurjc.students.trainfyre.statistics.infrastructure.adapter.out.persistance.sql.SourceCoverageJPARepository;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.context.annotation.Import;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Import({SourceCoverageJPARepository.class, PostgresTestConfiguration.class})
class SourceCoveragePersistenceIntegrationTest {

    private static final LocalDate MONDAY = LocalDate.of(2026, 12, 28);
    private static final SourceCoverageId TRIPS = new SourceCoverageId("renfe", SourceKind.TRIPS, MONDAY);
    private static final SourceCoverageId INCIDENCES = new SourceCoverageId("renfe", SourceKind.INCIDENCES, MONDAY);

    @Autowired
    private SourceCoverageJPARepository adapter;

    @Autowired
    private EntityManager entityManager;

    private void save(SourceCoverage coverage) {
        adapter.save(coverage);
        entityManager.flush();
        entityManager.clear();
    }

    @Test
    void shouldKeepTheHoursOfEachSourceApart() {
        save(SourceCoverage.reconstitute(TRIPS, List.of(9, 10)));
        save(SourceCoverage.reconstitute(INCIDENCES, List.of(23)));

        assertThat(adapter.findById(TRIPS).orElseThrow().getHours()).containsExactly(9, 10);
        assertThat(adapter.findById(INCIDENCES).orElseThrow().getHours()).containsExactly(23);
    }

    @Test
    void shouldReplaceTheHoursWhenAnotherOneIsNoted() {
        save(SourceCoverage.reconstitute(TRIPS, List.of(9)));
        SourceCoverage stored = adapter.findById(TRIPS).orElseThrow();
        stored.noteReading(Instant.parse("2026-12-28T10:00:00Z"));

        save(stored);

        assertThat(adapter.findById(TRIPS).orElseThrow().getHours()).containsExactly(9, 10);
    }

    @Test
    void shouldFindNothingWhenTheSourceHasNotBeenReadThatDay() {
        assertThat(adapter.findById(TRIPS)).isEmpty();
    }
}
