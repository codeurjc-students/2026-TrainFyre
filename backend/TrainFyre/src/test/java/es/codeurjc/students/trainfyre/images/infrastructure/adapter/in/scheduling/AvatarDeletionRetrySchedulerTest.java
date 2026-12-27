package es.codeurjc.students.trainfyre.images.infrastructure.adapter.in.scheduling;

import es.codeurjc.students.trainfyre.users.domain.event.UserDeleted;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.modulith.events.EventPublication;
import org.springframework.modulith.events.IncompleteEventPublications;

import java.util.UUID;
import java.util.function.Predicate;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class AvatarDeletionRetrySchedulerTest {

    private final IncompleteEventPublications publications = mock(IncompleteEventPublications.class);
    private final AvatarDeletionRetryScheduler scheduler = new AvatarDeletionRetryScheduler(publications);

    @Test
    void shouldRetryTheDeletedAccountsAndNoOtherEventSoNoOldEmailIsSent() {
        scheduler.retry();

        ArgumentCaptor<Predicate<EventPublication>> retried = ArgumentCaptor.captor();
        verify(publications).resubmitIncompletePublications(retried.capture());
        assertThat(retried.getValue()).accepts(publicationOf(new UserDeleted(UUID.randomUUID())));
        assertThat(retried.getValue()).rejects(publicationOf("another event"));
    }

    private static EventPublication publicationOf(Object event) {
        EventPublication publication = mock(EventPublication.class);
        when(publication.getEvent()).thenReturn(event);
        return publication;
    }
}
