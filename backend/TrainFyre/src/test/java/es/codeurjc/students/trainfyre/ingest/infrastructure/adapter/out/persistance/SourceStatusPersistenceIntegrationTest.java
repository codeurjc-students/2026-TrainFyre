package es.codeurjc.students.trainfyre.ingest.infrastructure.adapter.out.persistance;

import es.codeurjc.students.trainfyre.PostgresTestConfiguration;
import es.codeurjc.students.trainfyre.ingest.domain.archive.FeedKind;
import es.codeurjc.students.trainfyre.ingest.domain.archive.FeedSource;
import es.codeurjc.students.trainfyre.ingest.domain.status.SourceError;
import es.codeurjc.students.trainfyre.ingest.domain.status.SourceStatus;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.context.annotation.Import;

import java.time.Instant;
import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Import({SourceStatusJPARepository.class, PostgresTestConfiguration.class})
class SourceStatusPersistenceIntegrationTest {

    private static final Instant NOON = Instant.parse("2026-12-30T12:00:00Z");
    private static final FeedSource TIMETABLE = new FeedSource("renfe", FeedKind.TIMETABLE);
    private static final FeedSource ALERTS = new FeedSource("renfe", FeedKind.ALERTS);

    @Autowired
    private SourceStatusJPARepository adapter;

    @Autowired
    private EntityManager entityManager;

    private void save(SourceStatus status) {
        adapter.save(status);
        entityManager.flush();
        entityManager.clear();
    }

    @Test
    void shouldKeepTheStatusOfEachSourceApart() {
        SourceStatus timetable = SourceStatus.reconstitute(
                TIMETABLE, NOON, NOON.plusSeconds(60), SourceError.INCOMPLETE, LocalDate.of(2027, 1, 21));
        SourceStatus alerts = SourceStatus.reconstitute(ALERTS, null, NOON, SourceError.UNREACHABLE, null);
        save(timetable);
        save(alerts);

        assertThat(adapter.findBySource(TIMETABLE)).get().usingRecursiveComparison().isEqualTo(timetable);
        assertThat(adapter.findAll()).usingRecursiveFieldByFieldElementComparator().containsExactlyInAnyOrder(timetable, alerts);
    }

    @Test
    void shouldReplaceTheStatusOfASource() {
        save(SourceStatus.reconstitute(ALERTS, NOON, null, null, null));
        SourceStatus later = SourceStatus.reconstitute(ALERTS, NOON.plusSeconds(60), null, null, null);

        save(later);

        assertThat(adapter.findAll()).usingRecursiveFieldByFieldElementComparator().containsExactly(later);
    }

    @Test
    void shouldFindNothingWhenTheSourceHasNotBeenRead() {
        assertThat(adapter.findBySource(TIMETABLE)).isEmpty();
    }
}
