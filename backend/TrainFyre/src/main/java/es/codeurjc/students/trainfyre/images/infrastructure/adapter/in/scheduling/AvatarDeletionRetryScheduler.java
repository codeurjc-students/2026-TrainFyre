package es.codeurjc.students.trainfyre.images.infrastructure.adapter.in.scheduling;

import es.codeurjc.students.trainfyre.users.domain.event.UserDeleted;
import lombok.RequiredArgsConstructor;
import org.jmolecules.architecture.hexagonal.PrimaryAdapter;
import org.springframework.modulith.events.IncompleteEventPublications;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * Every {@code trainfyre.images.deletion-retry-interval} (one hour by default) deletes again the avatars whose deletion
 * did not finish, because the storage failed or the application stopped, so nothing of a deleted account remains.
 */
@PrimaryAdapter
@Component
@RequiredArgsConstructor
public class AvatarDeletionRetryScheduler {

    private final IncompleteEventPublications publications;

    @Scheduled(fixedDelayString = "${trainfyre.images.deletion-retry-interval:PT1H}",
            initialDelayString = "${trainfyre.images.deletion-retry-interval:PT1H}")
    public void retry() {
        publications.resubmitIncompletePublications(publication -> publication.getEvent() instanceof UserDeleted);
    }
}
