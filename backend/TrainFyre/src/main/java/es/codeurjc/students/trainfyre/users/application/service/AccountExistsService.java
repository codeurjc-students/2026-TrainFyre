package es.codeurjc.students.trainfyre.users.application.service;

import es.codeurjc.students.trainfyre.users.api.AccountExistsUseCase;
import es.codeurjc.students.trainfyre.users.application.port.out.UserPort;
import lombok.AllArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.UUID;

@Service
@AllArgsConstructor
public class AccountExistsService implements AccountExistsUseCase {

    private final UserPort userPort;

    @Override
    public boolean exists(UUID accountId) {
        return userPort.existsById(accountId);
    }
}
