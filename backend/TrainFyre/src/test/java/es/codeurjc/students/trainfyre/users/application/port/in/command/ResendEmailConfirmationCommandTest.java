package es.codeurjc.students.trainfyre.users.application.port.in.command;

import es.codeurjc.students.trainfyre.security.domain.AuthenticatedUser;
import es.codeurjc.students.trainfyre.security.domain.Role;
import org.junit.jupiter.api.Test;

import java.util.Set;
import java.util.UUID;

import static es.codeurjc.students.trainfyre.users.UserFixtures.CLIENT;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ResendEmailConfirmationCommandTest {

    private static final UUID ID = UUID.randomUUID();

    @Test
    void shouldRejectNullValues() {
        var requester = new AuthenticatedUser(ID, Set.of(Role.USER));

        assertThatThrownBy(() -> new ResendEmailConfirmationCommand(null, ID, CLIENT)).isInstanceOf(NullPointerException.class);
        assertThatThrownBy(() -> new ResendEmailConfirmationCommand(requester, null, CLIENT))
                .isInstanceOf(NullPointerException.class);
    }
}
