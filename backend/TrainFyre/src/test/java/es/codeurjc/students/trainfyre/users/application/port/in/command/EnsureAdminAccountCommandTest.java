package es.codeurjc.students.trainfyre.users.application.port.in.command;

import es.codeurjc.students.trainfyre.common.domain.EmailAddress;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class EnsureAdminAccountCommandTest {

    private static final EmailAddress ADMIN = new EmailAddress("admin@trainfyre.test");

    @Test
    void shouldRejectNullValues() {
        assertThatThrownBy(() -> new EnsureAdminAccountCommand(null, "a-long-password")).isInstanceOf(NullPointerException.class);
        assertThatThrownBy(() -> new EnsureAdminAccountCommand(ADMIN, null)).isInstanceOf(NullPointerException.class);
    }

    @Test
    void shouldRequireAPasswordOfAtLeastTwelveCharacters() {
        assertThatThrownBy(() -> new EnsureAdminAccountCommand(ADMIN, "x".repeat(11))).isInstanceOf(IllegalArgumentException.class);
        assertThatCode(() -> new EnsureAdminAccountCommand(ADMIN, "x".repeat(12))).doesNotThrowAnyException();
    }

    @Test
    void shouldNotPrintThePassword() {
        assertThat(new EnsureAdminAccountCommand(ADMIN, "a-long-password").toString()).doesNotContain("a-long-password");
    }
}
