package es.codeurjc.students.trainfyre.users.application.port.in.command;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ConfirmEmailCommandTest {

    @Test
    void shouldRejectANullToken() {
        assertThatThrownBy(() -> new ConfirmEmailCommand(null)).isInstanceOf(NullPointerException.class);
    }

    @ParameterizedTest(name = "token ''{0}''")
    @ValueSource(strings = {"", "  "})
    void shouldRejectABlankToken(String token) {
        assertThatThrownBy(() -> new ConfirmEmailCommand(token)).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void shouldHideTheTokenWhenPrinted() {
        assertThat(new ConfirmEmailCommand("secret-token")).hasToString("ConfirmEmailCommand[token=****]");
    }
}
