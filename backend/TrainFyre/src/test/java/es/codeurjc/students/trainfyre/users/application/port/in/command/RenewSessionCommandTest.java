package es.codeurjc.students.trainfyre.users.application.port.in.command;

import es.codeurjc.students.trainfyre.security.domain.AuthenticatedUser;
import es.codeurjc.students.trainfyre.security.domain.Role;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThatThrownBy;

class RenewSessionCommandTest {

    private static final AuthenticatedUser REQUESTER = new AuthenticatedUser(UUID.randomUUID(), Set.of(Role.USER));

    @Test
    void shouldRejectNullValues() {
        assertThatThrownBy(() -> new RenewSessionCommand(null, Instant.EPOCH)).isInstanceOf(NullPointerException.class);
        assertThatThrownBy(() -> new RenewSessionCommand(REQUESTER, null)).isInstanceOf(NullPointerException.class);
    }
}
