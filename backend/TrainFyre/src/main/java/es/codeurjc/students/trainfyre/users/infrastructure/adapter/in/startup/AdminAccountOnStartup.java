package es.codeurjc.students.trainfyre.users.infrastructure.adapter.in.startup;

import es.codeurjc.students.trainfyre.common.domain.EmailAddress;
import es.codeurjc.students.trainfyre.users.application.port.in.EnsureAdminAccountUseCase;
import es.codeurjc.students.trainfyre.users.application.port.in.command.EnsureAdminAccountCommand;
import lombok.extern.slf4j.Slf4j;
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
@Slf4j
@Component
@PrimaryAdapter
public class AdminAccountOnStartup {

    private final EnsureAdminAccountUseCase ensureAdminAccountUseCase;
    private final String email;
    private final String password;

    public AdminAccountOnStartup(EnsureAdminAccountUseCase ensureAdminAccountUseCase,
                                 @Value("${trainfyre.admin.email:}") String email,
                                 @Value("${trainfyre.admin.password:}") String password) {
        this.ensureAdminAccountUseCase = ensureAdminAccountUseCase;
        this.email = email;
        this.password = password;
    }

    @EventListener(ApplicationReadyEvent.class)
    public void onApplicationReady() {
        if (email.isBlank() && password.isBlank()) return;

        boolean created = ensureAdminAccountUseCase.execute(new EnsureAdminAccountCommand(new EmailAddress(email), password));
        log.info(created ? "Administrator account created" : "The administrator account already exists and is left as it is");
    }
}
