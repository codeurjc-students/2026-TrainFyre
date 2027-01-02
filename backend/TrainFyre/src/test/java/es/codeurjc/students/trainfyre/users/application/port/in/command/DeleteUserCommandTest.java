package es.codeurjc.students.trainfyre.users.application.port.in.command;

import es.codeurjc.students.trainfyre.security.domain.AuthenticatedUser;
import es.codeurjc.students.trainfyre.security.domain.Role;
import org.junit.jupiter.api.Test;

import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatNullPointerException;

class DeleteUserCommandTest {

    private static final UUID ID = UUID.randomUUID();
    private static final AuthenticatedUser OWNER = new AuthenticatedUser(ID, Set.of(Role.USER));

    @Test
    void shouldNeedTheAccountAndItsPassword() {
        assertThatNullPointerException().isThrownBy(() -> new DeleteUserCommand(OWNER, null, "a-password"));
        assertThatNullPointerException().isThrownBy(() -> new DeleteUserCommand(OWNER, ID, null));
    }

    @Test
    void shouldNotShowThePassword() {
        assertThat(new DeleteUserCommand(OWNER, ID, "a-password")).asString().contains(ID.toString()).doesNotContain("a-password");
    }
}
