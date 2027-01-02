package es.codeurjc.students.trainfyre.statistics.infrastructure.out;

import es.codeurjc.students.trainfyre.common.domain.DataSource;
import es.codeurjc.students.trainfyre.common.Pageable;
import es.codeurjc.students.trainfyre.common.PagedResponse;
import es.codeurjc.students.trainfyre.common.domain.Occurrence;
import es.codeurjc.students.trainfyre.statistics.domain.AffectedNetwork;
import es.codeurjc.students.trainfyre.statistics.domain.ConcurrentIncidenceUpdateException;
import es.codeurjc.students.trainfyre.statistics.domain.Description;
import es.codeurjc.students.trainfyre.statistics.domain.Incidence;
import es.codeurjc.students.trainfyre.statistics.domain.IncidenceAlreadyExistsException;
import es.codeurjc.students.trainfyre.statistics.domain.IncidenceFilter;
import es.codeurjc.students.trainfyre.statistics.domain.ReportedIncidence;
import es.codeurjc.students.trainfyre.statistics.infrastructure.adapter.out.persistance.sql.IncidenceCountCache;
import es.codeurjc.students.trainfyre.statistics.infrastructure.adapter.out.persistance.sql.IncidenceEntity;
import es.codeurjc.students.trainfyre.statistics.infrastructure.adapter.out.persistance.sql.IncidenceJPARepository;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.context.annotation.Import;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.time.Duration;
import java.time.Instant;
import java.time.ZonedDateTime;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.UUID;

import static es.codeurjc.students.trainfyre.statistics.IncidenceTestBuilder.anIncidence;
import static es.codeurjc.students.trainfyre.statistics.IncidenceTestBuilder.describe;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;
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

        assertTrue(adapter.findByExternalId(ended.getAffectedNetwork().map().provider(), "ended").isEmpty());
        assertTrue(adapter.findByExternalId(lasting.getAffectedNetwork().map().provider(), "lasting").isPresent());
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

        describe(loaded, new Description("New name", "New summary"));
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

        describe(first, new Description("First name", "First summary"));
        adapter.save(first);
        entityManager.clear();
        describe(second, new Description("Second name", "Second summary"));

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
        AffectedNetwork other = new AffectedNetwork(new DataSource("adif", "map-1"), List.of("line-1"));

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

        List<ReportedIncidence> found = adapter.findAllByMapStartingBefore(new DataSource("renfe", "map-1"), before);

        assertThat(found).extracting(reported -> reported.details().externalId()).containsExactlyInAnyOrder("a", "b");
    }

    @Test
    void shouldLeaveOutTheIncidencesOfOtherMapsAndProviders() {
        ZonedDateTime before = ZonedDateTime.parse("2026-03-18T00:00:00Z");
        Occurrence early = new Occurrence(before.minusHours(2), Duration.ofMinutes(5));
        Incidence mine = anIncidence().withExternalId("a").withOccurrence(early).build();
        adapter.save(mine);
        adapter.save(anIncidence().withExternalId("b").withOccurrence(early)
                .withAffectedNetwork(new AffectedNetwork(new DataSource("renfe", "map-2"), List.of("line-1"))).build());
        adapter.save(anIncidence().withExternalId("c").withOccurrence(early)
                .withAffectedNetwork(new AffectedNetwork(new DataSource("metro", "map-1"), List.of("line-1"))).build());
        entityManager.flush();
        entityManager.clear();

        assertThat(adapter.findAllByMapStartingBefore(new DataSource("renfe", "map-1"), before)).extracting(reported -> reported.details().externalId()).containsExactly("a");
    }

    @Test
    void shouldFindNothingWhenTheMapHasNoIncidenceBeforeTheInstant() {
        assertThat(adapter.findAllByMapStartingBefore(new DataSource("renfe", "map-1"), ZonedDateTime.parse("2026-03-18T00:00:00Z"))).isEmpty();
    }

    @Test
    void shouldThrowNullPointerExceptionWhenLookingForTheIncidencesOfAMapWithANullArgument() {
        ZonedDateTime before = ZonedDateTime.parse("2026-03-18T00:00:00Z");

        assertThrows(NullPointerException.class, () -> adapter.findAllByMapStartingBefore(new DataSource(null, "map-1"), before));
        assertThrows(NullPointerException.class, () -> adapter.findAllByMapStartingBefore(new DataSource("renfe", null), before));
        assertThrows(NullPointerException.class, () -> adapter.findAllByMapStartingBefore(new DataSource("renfe", "map-1"), null));
    }

    @Test
    void shouldStoreTheVersionEachIncidenceExpectsOnceSaved() {
        Incidence created = anIncidence().build();
        adapter.save(created);
        entityManager.flush();
        entityManager.clear();

        Incidence stored = adapter.findById(created.getId(), Incidence.class);
        assertEquals(created.versionOnceSaved(), stored.getVersion());

        describe(stored, new Description("Otro nombre", "Otro resumen"));
        long expected = stored.versionOnceSaved();
        adapter.save(stored);
        entityManager.flush();
        entityManager.clear();

        assertEquals(expected, adapter.findById(created.getId(), Incidence.class).getVersion());
    }


    private Incidence savedAndDismissed(String externalId, Occurrence occurrence) {
        Incidence incidence = anIncidence().withExternalId(externalId).withOccurrence(occurrence).build();
        adapter.save(incidence);
        entityManager.clear();
        Incidence stored = adapter.findById(incidence.getId(), Incidence.class);
        stored.dismiss();
        adapter.save(stored);
        entityManager.clear();

        return incidence;
    }

    @Test
    void shouldFindADismissedIncidenceOnlyByItsExternalId() {
        Occurrence occurrence = new Occurrence(LONG_AGO, Duration.ofDays(3650));
        Incidence seen = anIncidence().withExternalId("seen").withOccurrence(occurrence).build();
        adapter.save(seen);
        Incidence dismissed = savedAndDismissed("dismissed", occurrence);
        UUID id = dismissed.getId();
        Pageable firstPage = new Pageable(0, 10);
        IncidenceFilter ofTheMap = new IncidenceFilter(new DataSource("renfe", "map-1"), null);

        assertThat(adapter.findByExternalId("renfe", "dismissed")).get().matches(Incidence::isDismissed);
        assertThrows(NoSuchElementException.class, () -> adapter.findById(id, Incidence.class));
        assertThat(adapter.findAllByMapStartingBefore(new DataSource("renfe", "map-1"), LONG_AGO.plusDays(1)))
                .extracting(reported -> reported.details().externalId()).containsExactly("seen");
        for (PagedResponse<Incidence> page : List.of(adapter.findAll(firstPage), adapter.findAll(firstPage, ofTheMap))) {
            assertThat(page.content()).extracting(Incidence::getId).containsExactly(seen.getId());
            assertThat(page.totalElements()).isEqualTo(1);
        }
    }

    /** The database must choose the same ones as the domain. */
    @ParameterizedTest(name = "{0} after the start")
    @ValueSource(strings = {"PT-1S", "PT0S", "PT59M59S", "PT1H", "PT5H59M59S", "PT6H"})
    void shouldFindTheCurrentIncidencesWithTheSameRuleAsTheFilter(Duration sinceTheStart) {
        List<Incidence> incidences = List.of(
                anIncidence().withExternalId("hour").withOccurrence(new Occurrence(LONG_AGO, Duration.ofHours(1))).build(),
                anIncidence().withExternalId("notice").withOccurrence(new Occurrence(LONG_AGO, Duration.ZERO)).build());
        incidences.forEach(adapter::save);
        IncidenceFilter current = new IncidenceFilter(null, LONG_AGO.toInstant().plus(sinceTheStart));

        PagedResponse<Incidence> found = adapter.findAll(new Pageable(0, 10), current);

        assertThat(found.content()).extracting(Incidence::getId)
                .containsExactlyInAnyOrderElementsOf(incidences.stream().filter(current::matches).map(Incidence::getId).toList());
    }

    @Test
    void shouldRejectTheExternalIdOfADismissedIncidence() {
        savedAndDismissed("ext-1", new Occurrence(LONG_AGO, Duration.ofHours(1)));

        assertThrows(IncidenceAlreadyExistsException.class,
                () -> adapter.save(anIncidence().withExternalId("ext-1").build()));
    }

    @Test
    void shouldDeleteADismissedIncidenceOnlyWhenItsProviderNoLongerReportsItAlthoughItHasNotEnded() {
        savedAndDismissed("dismissed", new Occurrence(LONG_AGO, Duration.ofDays(3650)));
        adapter.save(anIncidence().withExternalId("ended").withOccurrence(new Occurrence(LONG_AGO, Duration.ZERO)).build());
        savedAndDismissed("dismissed-and-ended", new Occurrence(LONG_AGO, Duration.ZERO));
        Instant afterSaving = Instant.now().plusSeconds(60);

        assertEquals(1, adapter.deleteEndedAndNotReportedSince(afterSaving, afterSaving));
        assertEquals(0, adapter.deleteDismissedAndNotReportedSince(LONG_AGO.toInstant()));
        assertTrue(adapter.findByExternalId("renfe", "dismissed-and-ended").isPresent());

        assertEquals(2, adapter.deleteDismissedAndNotReportedSince(afterSaving));
        assertTrue(adapter.findByExternalId("renfe", "dismissed").isEmpty());
    }

    @Test
    void shouldNoteEachReportOfAnIncidenceWithoutAKnownEndAndKeepItWhenItIsEdited() {
        Incidence openEnded = anIncidence().withExternalId("open").withOccurrence(new Occurrence(LONG_AGO, Duration.ofHours(2), true)).build();
        Incidence withAnEnd = anIncidence().withExternalId("closed").build();
        adapter.save(openEnded);
        adapter.save(withAnEnd);
        Instant firstReport = Instant.parse("2026-12-27T10:00:00Z");
        Instant aMinuteLater = firstReport.plusSeconds(60);

        for (Instant report : List.of(firstReport, aMinuteLater)) {
            adapter.noteReported(openEnded.getId(), report);
            adapter.noteReported(withAnEnd.getId(), report);
        }
        entityManager.clear();
        Incidence edited = adapter.findById(openEnded.getId(), Incidence.class);
        describe(edited, new Description("Edited", "By an administrator"));
        adapter.save(edited);
        entityManager.clear();

        assertThat(lastSeenAt(openEnded)).isEqualTo(aMinuteLater);
        assertThat(lastSeenAt(withAnEnd)).isNull();
        assertThat(adapter.findAllByMapStartingBefore(new DataSource("renfe", "map-1"), ZonedDateTime.parse("2100-01-01T00:00:00Z")))
                .extracting(reported -> reported.details().externalId(), ReportedIncidence::lastSeenAt)
                .contains(tuple("open", aMinuteLater), tuple("closed", null));
    }

    private Instant lastSeenAt(Incidence incidence) {
        return entityManager.find(IncidenceEntity.class, incidence.getId()).getLastSeenAt();
    }
}
