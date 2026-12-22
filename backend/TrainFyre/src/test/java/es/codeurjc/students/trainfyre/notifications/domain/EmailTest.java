package es.codeurjc.students.trainfyre.notifications.domain;

import es.codeurjc.students.trainfyre.common.domain.EmailAddress;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.function.Executable;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.junit.jupiter.params.provider.Arguments.argumentSet;

class EmailTest {

    private static final EmailAddress TO = new EmailAddress("rider@example.com");
    private static final Message MESSAGE = new Message("Incidencia en la línea 27", "Avería en la línea 27.");

    @ParameterizedTest
    @MethodSource("nullArguments")
    void shouldRejectNullArguments(Executable construction) {
        assertThatThrownBy(construction::execute).isInstanceOf(NullPointerException.class);
    }

    @Test
    void shouldKeepTheRecipientAndTheMessage() {
        Email email = new Email(TO, MESSAGE);

        assertThat(email.to()).isEqualTo(TO);
        assertThat(email.message()).isEqualTo(MESSAGE);
    }

    static Stream<Arguments> nullArguments() {
        return Stream.of(
                argumentSet("null recipient", (Executable) () -> new Email(null, MESSAGE)),
                argumentSet("null message", (Executable) () -> new Email(TO, null)));
    }
}
