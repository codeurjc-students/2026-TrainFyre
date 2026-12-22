package es.codeurjc.students.trainfyre.users.infrastructure.adapter.in.startup;

import es.codeurjc.students.trainfyre.users.application.port.in.EnsureAdminAccountUseCase;
import org.jmolecules.architecture.hexagonal.PrimaryAdapter;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

/**
 * Makes sure, when the application starts, that the administrator of {@code trainfyre.admin.email} and
 * {@code trainfyre.admin.password} exists, because nobody can register as one. Without both properties it does
 * nothing. A wrong configuration stops the application, so it is noticed in the deployment and not later.
 */
@Component
@PrimaryAdapter
public class AdminAccountOnStartup {

    public AdminAccountOnStartup(EnsureAdminAccountUseCase ensureAdminAccountUseCase,
                                 @Value("${trainfyre.admin.email:}") String email,
                                 @Value("${trainfyre.admin.password:}") String password) {
    }

    @EventListener(ApplicationReadyEvent.class)
    public void onApplicationReady() {
        throw new UnsupportedOperationException();
    }
}
