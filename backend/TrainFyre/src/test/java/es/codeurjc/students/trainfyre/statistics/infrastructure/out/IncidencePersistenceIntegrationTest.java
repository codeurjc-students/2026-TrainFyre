package es.codeurjc.students.trainfyre.statistics.infrastructure.out;

import es.codeurjc.students.trainfyre.statistics.domain.AffectedNetwork;
import es.codeurjc.students.trainfyre.statistics.domain.ConcurrentIncidenceUpdateException;
import es.codeurjc.students.trainfyre.statistics.domain.Description;
import es.codeurjc.students.trainfyre.statistics.domain.Incidence;
import es.codeurjc.students.trainfyre.statistics.domain.Occurrence;
import es.codeurjc.students.trainfyre.statistics.domain.IncidenceAlreadyExistsException;
import es.codeurjc.students.trainfyre.statistics.infrastructure.adapter.out.persistance.sql.IncidenceCountCache;
import es.codeurjc.students.trainfyre.statistics.infrastructure.adapter.out.persistance.sql.IncidenceJPARepository;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.context.annotation.Import;

import static es.codeurjc.students.trainfyre.statistics.IncidenceTestBuilder.anIncidence;
import java.time.Duration;
import java.time.Instant;
import java.time.ZonedDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;


@DataJpaTest
@Import({
        IncidenceJPARepository.class,
        IncidenceCountCache.class
})
class IncidencePersistenceIntegrationTest {

    private static final ZonedDateTime LONG_AGO = ZonedDateTime.parse("2020-01-01T10:00:00Z");

    @Autowired
    private IncidenceJPARepository adapter;

    @Autowired
    private EntityManager entityManager;

    @Test
    void shouldPersistAndReloadIncidence() {
        Incidence original = anIncidence().build();

        adapter.save(original);
        entityManager.flush();
        entityManager.clear();

        Incidence reloaded =
                adapter.findById(original.getId(), Incidence.class);

        assertEquals(original.getId(), reloaded.getId());
        assertEquals(original.getIncidenceDetails(),
                reloaded.getIncidenceDetails());
        assertEquals(
                original.getAffectedNetwork().lineExternalIds(),
                reloaded.getAffectedNetwork().lineExternalIds()
        );
    }

    @Test
    void shouldDeleteOnlyTheIncidencesThatEndedAndAreNoLongerReported() {
        Incidence ended = anIncidence().withExternalId("ended").withOccurrence(new Occurrence(LONG_AGO, Duration.ofHours(1))).build();
        Incidence lasting = anIncidence().withExternalId("lasting").withOccurrence(new Occurrence(LONG_AGO, Duration.ofDays(3650))).build();
        adapter.save(ended);
        adapter.save(lasting);
        Instant afterSaving = Instant.now().plusSeconds(60);
        entityManager.clear();

        assertEquals(0, adapter.deleteEndedAndNotReportedSince(afterSaving, LONG_AGO.toInstant()));
        assertEquals(1, adapter.deleteEndedAndNotReportedSince(afterSaving, afterSaving));

        assertTrue(adapter.findByExternalId(ended.getAffectedNetwork().provider(), "ended").isEmpty());
        assertTrue(adapter.findByExternalId(lasting.getAffectedNetwork().provider(), "lasting").isPresent());
    }

    @Test
    void shouldKeepAnEndedIncidenceThatTheProviderStillReportsWithoutChangingItsVersion() {
        Incidence ended = anIncidence().withExternalId("ended").withOccurrence(new Occurrence(LONG_AGO, Duration.ZERO)).build();
        adapter.save(ended);
        Instant twoDaysLater = Instant.now().plus(Duration.ofDays(2));

        adapter.noteReported(ended.getId(), twoDaysLater);
        entityManager.clear();

        assertEquals(0, adapter.deleteEndedAndNotReportedSince(twoDaysLater, twoDaysLater.minusSeconds(1)));
        assertEquals(0L, adapter.findById(ended.getId(), Incidence.class).getVersion());
    }

    @Test
    void shouldPersistAndReloadTheExternalId() {
        Incidence original = anIncidence().withExternalId("ext-1").build();

        adapter.save(original);
        entityManager.clear();

        assertEquals("ext-1", adapter.findById(original.getId(), Incidence.class).getExternalId());
    }

    @Test
    void shouldFindAnIncidenceByTheExternalIdOfItsProvider() {
        Incidence original = anIncidence().withExternalId("ext-1").build();
        adapter.save(original);
        adapter.save(anIncidence().withExternalId("ext-2").build());
        entityManager.clear();

        assertEquals(original.getId(), adapter.findByExternalId("renfe", "ext-1").orElseThrow().getId());
        assertTrue(adapter.findByExternalId("adif", "ext-1").isEmpty());
        assertTrue(adapter.findByExternalId("renfe", "ext-3").isEmpty());
    }

    @Test
    void shouldStartAtVersionZeroAndIncreaseItWithEachUpdate() {
        Incidence original = anIncidence().build();
        adapter.save(original);
        entityManager.clear();

        Incidence loaded = adapter.findById(original.getId(), Incidence.class);
        assertEquals(0L, loaded.getVersion());

        loaded.changeDescription(new Description("New name", "New summary"));
        adapter.save(loaded);
        entityManager.clear();

        assertEquals(1L, adapter.findById(original.getId(), Incidence.class).getVersion());
    }

    @Test
    void shouldRejectSavingAnIncidenceThatAnotherSaveChangedAfterItWasLoaded() {
        Incidence original = anIncidence().build();
        adapter.save(original);
        entityManager.clear();
        Incidence first = adapter.findById(original.getId(), Incidence.class);
        Incidence second = adapter.findById(original.getId(), Incidence.class);

        first.changeDescription(new Description("First name", "First summary"));
        adapter.save(first);
        entityManager.clear();
        second.changeDescription(new Description("Second name", "Second summary"));

        assertThrows(ConcurrentIncidenceUpdateException.class, () -> adapter.save(second));
    }

    @Test
    void shouldDoNothingWhenDeletingAnIdThatDoesNotExist() {
        assertDoesNotThrow(() -> adapter.delete(java.util.UUID.randomUUID()));
    }

    @Test
    void shouldRejectTheSameExternalIdOfTheSameProvider() {
        adapter.save(anIncidence().withExternalId("ext-1").build());

        assertThrows(IncidenceAlreadyExistsException.class,
                () -> adapter.save(anIncidence().withExternalId("ext-1").build()));
    }

    @Test
    void shouldAcceptTheSameExternalIdOfAnotherProvider() {
        adapter.save(anIncidence().withExternalId("ext-1").build());
        AffectedNetwork other = new AffectedNetwork("adif", "map-1", List.of("line-1"));

        assertDoesNotThrow(() -> adapter.save(anIncidence().withAffectedNetwork(other).withExternalId("ext-1").build()));
    }

    @Test
    void shouldAcceptSeveralIncidencesWithoutExternalId() {
        adapter.save(anIncidence().build());

        assertDoesNotThrow(() -> adapter.save(anIncidence().build()));
    }

    @Test
    void shouldFindTheIncidencesOfTheMapThatStartBeforeTheInstantWhateverTheirDuration() {
        ZonedDateTime before = ZonedDateTime.parse("2026-03-18T00:00:00Z");
        Incidence earlyAndLong = anIncidence().withExternalId("a")
                .withOccurrence(new Occurrence(before.minusDays(3), Duration.ofDays(10))).build();
        Incidence justBefore = anIncidence().withExternalId("b")
                .withOccurrence(new Occurrence(before.minusSeconds(1), Duration.ZERO)).build();
        adapter.save(earlyAndLong);
        adapter.save(justBefore);
        adapter.save(anIncidence().withExternalId("c").withOccurrence(new Occurrence(before, Duration.ofMinutes(5))).build());
        adapter.save(anIncidence().withExternalId("d").withOccurrence(new Occurrence(before.plusHours(1), Duration.ofMinutes(5))).build());
        entityManager.flush();
        entityManager.clear();

        List<Incidence> found = adapter.findAllByMapStartingBefore("renfe", "map-1", before);

        assertThat(found).extracting(Incidence::getId).containsExactlyInAnyOrder(earlyAndLong.getId(), justBefore.getId());
    }

    @Test
    void shouldLeaveOutTheIncidencesOfOtherMapsAndProviders() {
        ZonedDateTime before = ZonedDateTime.parse("2026-03-18T00:00:00Z");
        Occurrence early = new Occurrence(before.minusHours(2), Duration.ofMinutes(5));
        Incidence mine = anIncidence().withExternalId("a").withOccurrence(early).build();
        adapter.save(mine);
        adapter.save(anIncidence().withExternalId("b").withOccurrence(early)
                .withAffectedNetwork(new AffectedNetwork("renfe", "map-2", List.of("line-1"))).build());
        adapter.save(anIncidence().withExternalId("c").withOccurrence(early)
                .withAffectedNetwork(new AffectedNetwork("metro", "map-1", List.of("line-1"))).build());
        entityManager.flush();
        entityManager.clear();

        assertThat(adapter.findAllByMapStartingBefore("renfe", "map-1", before)).extracting(Incidence::getId).containsExactly(mine.getId());
    }

    @Test
    void shouldFindNothingWhenTheMapHasNoIncidenceBeforeTheInstant() {
        assertThat(adapter.findAllByMapStartingBefore("renfe", "map-1", ZonedDateTime.parse("2026-03-18T00:00:00Z"))).isEmpty();
    }

    @Test
    void shouldThrowNullPointerExceptionWhenLookingForTheIncidencesOfAMapWithANullArgument() {
        ZonedDateTime before = ZonedDateTime.parse("2026-03-18T00:00:00Z");

        assertThrows(NullPointerException.class, () -> adapter.findAllByMapStartingBefore(null, "map-1", before));
        assertThrows(NullPointerException.class, () -> adapter.findAllByMapStartingBefore("renfe", null, before));
        assertThrows(NullPointerException.class, () -> adapter.findAllByMapStartingBefore("renfe", "map-1", null));
    }

    @Test
    void shouldStoreTheVersionEachIncidenceExpectsOnceSaved() {
        Incidence created = anIncidence().build();
        adapter.save(created);
        entityManager.flush();
        entityManager.clear();

        Incidence stored = adapter.findById(created.getId(), Incidence.class);
        assertEquals(created.versionOnceSaved(), stored.getVersion());

        stored.changeDescription(new Description("Otro nombre", "Otro resumen"));
        long expected = stored.versionOnceSaved();
        adapter.save(stored);
        entityManager.flush();
        entityManager.clear();

        assertEquals(expected, adapter.findById(created.getId(), Incidence.class).getVersion());
    }

}
