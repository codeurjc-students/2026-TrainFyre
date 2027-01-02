package es.codeurjc.students.trainfyre.users.api;

import java.util.UUID;

public interface AccountExistsUseCase {

    boolean exists(UUID accountId);
}
