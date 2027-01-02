package es.codeurjc.students.trainfyre.images.infrastructure.adapter.out.users;

import es.codeurjc.students.trainfyre.images.application.port.out.AccountPort;
import es.codeurjc.students.trainfyre.users.api.AccountExistsUseCase;
import lombok.AllArgsConstructor;
import org.jmolecules.architecture.hexagonal.SecondaryAdapter;
import org.springframework.stereotype.Component;

import java.util.UUID;

/** Asks the users module. */
@Component
@SecondaryAdapter
@AllArgsConstructor
public class UsersAccountAdapter implements AccountPort {

    private final AccountExistsUseCase accountExists;

    @Override
    public boolean exists(UUID accountId) {
        return accountExists.exists(accountId);
    }
}
