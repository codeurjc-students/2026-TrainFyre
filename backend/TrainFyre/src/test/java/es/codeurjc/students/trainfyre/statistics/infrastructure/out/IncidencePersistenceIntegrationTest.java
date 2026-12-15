package es.codeurjc.students.trainfyre.statistics.infrastructure.out;

import es.codeurjc.students.trainfyre.statistics.domain.AffectedNetwork;
import es.codeurjc.students.trainfyre.statistics.domain.ConcurrentIncidenceUpdateException;
import es.codeurjc.students.trainfyre.statistics.domain.Description;
import es.codeurjc.students.trainfyre.statistics.domain.Incidence;
import es.codeurjc.students.trainfyre.statistics.domain.IncidenceAlreadyExistsException;
import es.codeurjc.students.trainfyre.statistics.infrastructure.adapter.out.persistance.sql.IncidenceCountCache;
import es.codeurjc.students.trainfyre.statistics.infrastructure.adapter.out.persistance.sql.IncidenceJPARepository;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.context.annotation.Import;

import static es.codeurjc.students.trainfyre.statistics.IncidenceTestBuilder.anIncidence;
import java.util.List;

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
}
