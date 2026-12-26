package es.codeurjc.students.trainfyre.users.application.port.in.command;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import static es.codeurjc.students.trainfyre.users.UserFixtures.CLIENT;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ResetPasswordCommandTest {

    @Test
    void shouldRejectNullValues() {
        assertThatThrownBy(() -> new ResetPasswordCommand(null, "password")).isInstanceOf(NullPointerException.class);
        assertThatThrownBy(() -> new ResetPasswordCommand("token", null)).isInstanceOf(NullPointerException.class);
        assertThatThrownBy(() -> new RequestPasswordRecoveryCommand(null, CLIENT)).isInstanceOf(NullPointerException.class);
    }

    @ParameterizedTest(name = "token ''{0}''")
    @ValueSource(strings = {"", "  "})
    void shouldRejectABlankToken(String token) {
        assertThatThrownBy(() -> new ResetPasswordCommand(token, "password")).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void shouldHideTheTokenAndThePasswordWhenPrinted() {
        assertThat(new ResetPasswordCommand("secret-token", "secret-password"))
                .hasToString("ResetPasswordCommand[token=****, password=****]");
    }
}
