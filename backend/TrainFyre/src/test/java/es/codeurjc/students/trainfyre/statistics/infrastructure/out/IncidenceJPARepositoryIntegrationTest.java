package es.codeurjc.students.trainfyre.statistics.infrastructure.out;

import es.codeurjc.students.trainfyre.common.Pageable;
import es.codeurjc.students.trainfyre.common.PagedResponse;
import es.codeurjc.students.trainfyre.statistics.domain.ConcurrentIncidenceUpdateException;
import es.codeurjc.students.trainfyre.statistics.domain.Incidence;
import es.codeurjc.students.trainfyre.statistics.domain.IncidenceAlreadyExistsException;
import es.codeurjc.students.trainfyre.statistics.infrastructure.adapter.out.persistance.sql.IncidenceCountCache;
import es.codeurjc.students.trainfyre.statistics.infrastructure.adapter.out.persistance.sql.IncidenceEntity;
import es.codeurjc.students.trainfyre.statistics.infrastructure.adapter.out.persistance.sql.IncidenceJPARepository;
import es.codeurjc.students.trainfyre.statistics.infrastructure.adapter.out.persistance.sql.SpringDataIncidenceRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;

import java.sql.SQLException;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.Optional;
import java.util.UUID;

import static es.codeurjc.students.trainfyre.statistics.IncidenceTestBuilder.anIncidence;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class IncidenceJPARepositoryIntegrationTest {

    @Mock
    private SpringDataIncidenceRepository repository;

    @Mock
    private IncidenceCountCache countCache;

    @Test
    void shouldDeleteIncidenceById() {
        UUID id = UUID.fromString("123e4567-e89b-12d3-a456-426614174000");
        IncidenceJPARepository adapter = new IncidenceJPARepository(repository, countCache);

        adapter.delete(id);

        verify(repository).deleteById(id);
    }

    @Test
    void shouldSaveIncidence() {
        Incidence incidence = anIncidence().build();
        IncidenceJPARepository adapter = new IncidenceJPARepository(repository, countCache);

        adapter.save(incidence);

        ArgumentCaptor<IncidenceEntity> captor =
                ArgumentCaptor.forClass(IncidenceEntity.class);
        verify(repository).saveAndFlush(captor.capture());

        IncidenceEntity saved = captor.getValue();
        assertEquals(incidence.getId(), saved.getId());
        assertEquals(incidence.getExternalId(), saved.getExternalId());
        assertEquals(incidence.getAffectedNetwork().map().provider(), saved.getMapProvider());
        assertEquals(incidence.getAffectedNetwork().map().externalId(), saved.getMapExternalId());
        assertEquals(incidence.getAffectedNetwork().lineExternalIds(), saved.getLineExternalIds());
        assertEquals(incidence.getOccurrence().timestamp(), saved.getTimestamp());
        assertEquals(incidence.getOccurrence().duration(), saved.getDuration());
        assertEquals(incidence.getDescription().name(), saved.getName());
        assertEquals(incidence.getDescription().summary(), saved.getSummary());
        assertEquals(incidence.getClassification().severity(), saved.getSeverity());
        assertEquals(incidence.getClassification().cause(), saved.getCause());
    }


    @Test
    void shouldKeepTheExternalIdWhenSavingAndRebuilding() {
        Incidence incidence = anIncidence().withExternalId("ext-5").withVersion(0L).build();

        IncidenceEntity entity = new IncidenceEntity(incidence);

        assertEquals("ext-5", entity.getExternalId());
        assertEquals("ext-5", entity.toDomain().getExternalId());
    }

    @Test
    void shouldReportDuplicatedExternalIdWhenTheUniqueConstraintIsViolated() {
        Incidence incidence = anIncidence().withExternalId("ext-5").build();
        IncidenceJPARepository adapter = new IncidenceJPARepository(repository, countCache);

        when(repository.saveAndFlush(any(IncidenceEntity.class))).thenThrow(new DataIntegrityViolationException(
                "could not execute statement", new SQLException("duplicate key value violates unique constraint \"uk_incidence_external_id\"")));

        assertThrows(IncidenceAlreadyExistsException.class, () -> adapter.save(incidence));
        verifyNoInteractions(countCache);
    }

    @Test
    void shouldRethrowOtherIntegrityViolationsWhenSaving() {
        Incidence incidence = anIncidence().build();
        IncidenceJPARepository adapter = new IncidenceJPARepository(repository, countCache);

        when(repository.saveAndFlush(any(IncidenceEntity.class))).thenThrow(new DataIntegrityViolationException(
                "could not execute statement", new SQLException("null value in column \"name\"")));

        assertThrows(DataIntegrityViolationException.class, () -> adapter.save(incidence));
    }

    @Test
    void shouldFindIncidenceByProviderAndExternalId() {
        Incidence original = anIncidence().withExternalId("ext-5").withVersion(0L).build();
        IncidenceJPARepository adapter = new IncidenceJPARepository(repository, countCache);

        when(repository.findByMapProviderAndExternalId("renfe", "ext-5"))
                .thenReturn(Optional.of(new IncidenceEntity(original)));

        Optional<Incidence> result = adapter.findByExternalId("renfe", "ext-5");

        assertTrue(result.isPresent());
        assertEquals(original.getIncidenceDetails(), result.get().getIncidenceDetails());
    }

    @Test
    void shouldReturnEmptyWhenNoIncidenceHasTheExternalId() {
        IncidenceJPARepository adapter = new IncidenceJPARepository(repository, countCache);

        when(repository.findByMapProviderAndExternalId("renfe", "missing")).thenReturn(Optional.empty());

        assertTrue(adapter.findByExternalId("renfe", "missing").isEmpty());
    }

    @Test
    void shouldRejectNullProviderOrExternalIdWhenFindingByExternalId() {
        IncidenceJPARepository adapter = new IncidenceJPARepository(repository, countCache);

        assertThrows(NullPointerException.class, () -> adapter.findByExternalId(null, "ext-5"));
        assertThrows(NullPointerException.class, () -> adapter.findByExternalId("renfe", null));
    }

    @Test
    void shouldKeepTheVersionWhenConvertingBetweenTheIncidenceAndItsEntity() {
        Incidence persisted = anIncidence().withExternalId("ext-5").withVersion(4L).build();

        IncidenceEntity entity = new IncidenceEntity(persisted);

        assertEquals(4L, entity.getVersion());
        assertEquals(4L, entity.toDomain().getVersion());
    }

    @Test
    void shouldReportAConcurrentUpdateWhenTheVersionIsStale() {
        Incidence stale = anIncidence().withVersion(1L).build();
        IncidenceJPARepository adapter = new IncidenceJPARepository(repository, countCache);

        when(repository.saveAndFlush(any(IncidenceEntity.class))).thenThrow(new OptimisticLockingFailureException("stale"));

        assertThrows(ConcurrentIncidenceUpdateException.class, () -> adapter.save(stale));
        verifyNoInteractions(countCache);
    }

    @Test
    void shouldFindIncidenceById() {
        Incidence original = anIncidence().withVersion(0L).build();
        UUID id = original.getId();
        IncidenceJPARepository adapter = new IncidenceJPARepository(repository, countCache);

        when(repository.findByIdAndDismissedFalse(id))
                .thenReturn(Optional.of(new IncidenceEntity(original)));

        Incidence result = adapter.findById(id, Incidence.class);

        assertNotSame(original, result);
        assertEquals(id, result.getId());
        assertEquals(original.getIncidenceDetails(), result.getIncidenceDetails());
        verify(repository).findByIdAndDismissedFalse(id);
    }


    @Test
    void shouldFindIncidencesPaginated() {
        Incidence first = anIncidence().withVersion(0L).build();
        Incidence second = anIncidence().withVersion(0L).build();
        Pageable pageable = new Pageable(1, 2);
        PageRequest pageRequest = PageRequest.of(1, 2);
        IncidenceJPARepository adapter = new IncidenceJPARepository(repository, countCache);

        when(repository.findAllSlice(pageRequest)).thenReturn(
                new PageImpl<>(
                        List.of(
                                new IncidenceEntity(first),
                                new IncidenceEntity(second)
                        ),
                        pageRequest,
                        5
                )
        );
        when(countCache.getTotalElements()).thenReturn(5L);

        PagedResponse<Incidence> result = adapter.findAll(pageable);

        assertEquals(1, result.page());
        assertEquals(2, result.size());
        assertEquals(5L, result.totalElements());
        assertEquals(2, result.content().size());

        assertEquals(first.getId(), result.content().get(0).getId());
        assertEquals(first.getIncidenceDetails(),
                result.content().get(0).getIncidenceDetails());
        assertEquals(second.getId(), result.content().get(1).getId());
        assertEquals(second.getIncidenceDetails(),
                result.content().get(1).getIncidenceDetails());

        verify(repository).findAllSlice(pageRequest);
        verify(countCache).getTotalElements();
    }


    @Test
    void shouldFailWhenIncidenceDoesNotExist() {
        UUID id = UUID.fromString("123e4567-e89b-12d3-a456-426614174000");
        IncidenceJPARepository adapter = new IncidenceJPARepository(repository, countCache);
        when(repository.findByIdAndDismissedFalse(id)).thenReturn(Optional.empty());

        assertThrows(NoSuchElementException.class,
                () -> adapter.findById(id, Incidence.class));

        verify(repository).findByIdAndDismissedFalse(id);
    }

    @Test
    void shouldDescribeIncidenceNotFound() {
        UUID id = UUID.fromString("123e4567-e89b-12d3-a456-426614174000");
        IncidenceJPARepository adapter = new IncidenceJPARepository(repository, countCache);
        when(repository.findByIdAndDismissedFalse(id)).thenReturn(Optional.empty());

        NoSuchElementException exception = assertThrows(
                NoSuchElementException.class,
                () -> adapter.findById(id, Incidence.class)
        );

        assertEquals("Incidence not found: " + id, exception.getMessage());
        verify(repository).findByIdAndDismissedFalse(id);
    }

    @Test
    void shouldRejectNullIdWhenDeleting() {
        IncidenceJPARepository adapter = new IncidenceJPARepository(repository, countCache);

        NullPointerException exception = assertThrows(
                NullPointerException.class,
                () -> adapter.delete(null)
        );

        assertEquals("id should not be null", exception.getMessage());
        verifyNoInteractions(repository);
    }

    @Test
    void shouldRejectNullIncidenceWhenSaving() {
        IncidenceJPARepository adapter = new IncidenceJPARepository(repository, countCache);

        NullPointerException exception = assertThrows(
                NullPointerException.class,
                () -> adapter.save(null)
        );

        assertEquals("incidence should not be null", exception.getMessage());
        verifyNoInteractions(repository);
    }

    @Test
    void shouldRejectNullIdWhenFindingById() {
        IncidenceJPARepository adapter = new IncidenceJPARepository(repository, countCache);

        NullPointerException exception = assertThrows(
                NullPointerException.class,
                () -> adapter.findById(null, Incidence.class)
        );

        assertEquals("id should not be null", exception.getMessage());
        verifyNoInteractions(repository);
    }

    @Test
    void shouldRejectNullPageable() {
        IncidenceJPARepository adapter = new IncidenceJPARepository(repository, countCache);

        NullPointerException exception = assertThrows(
                NullPointerException.class,
                () -> adapter.findAll(null)
        );

        assertEquals("pageable should not be null", exception.getMessage());
        verifyNoInteractions(repository);
    }


}