package es.codeurjc.students.trainfyre.notifications.domain;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.function.Executable;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.junit.jupiter.params.provider.Arguments.argumentSet;

class MessageTest {

    private static final String SUBJECT = "Incidencia en la línea 27";
    private static final String BODY = "Avería en la línea 27.\nRetraso estimado: 20 minutos.";

    @ParameterizedTest
    @MethodSource("nullArguments")
    void shouldRejectNullArguments(Executable construction) {
        assertThatThrownBy(construction::execute).isInstanceOf(NullPointerException.class);
    }

    @ParameterizedTest
    @MethodSource("blankArguments")
    void shouldRejectBlankArguments(Executable construction) {
        assertThatThrownBy(construction::execute).isInstanceOf(IllegalArgumentException.class);
    }

    @ParameterizedTest(name = "[{index}] subject with a line break")
    @ValueSource(strings = {"Incidencia\nBcc: victim@example.com", "Incidencia\r\nBcc: victim@example.com", "Incidencia\r"})
    void shouldRejectSubjectWithLineBreaks(String subject) {
        assertThatThrownBy(() -> new Message(subject, BODY)).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void shouldKeepSubjectAndBodyAsTheyAreIncludingTheLineBreaksOfTheBody() {
        Message message = new Message(SUBJECT, BODY);

        assertThat(message.subject()).isEqualTo(SUBJECT);
        assertThat(message.body()).isEqualTo(BODY);
    }

    static Stream<Arguments> nullArguments() {
        return Stream.of(
                argumentSet("null subject", (Executable) () -> new Message(null, BODY)),
                argumentSet("null body", (Executable) () -> new Message(SUBJECT, null)));
    }

    static Stream<Arguments> blankArguments() {
        return Stream.of(
                argumentSet("empty subject", (Executable) () -> new Message("", BODY)),
                argumentSet("blank subject", (Executable) () -> new Message("  \t", BODY)),
                argumentSet("empty body", (Executable) () -> new Message(SUBJECT, "")),
                argumentSet("blank body", (Executable) () -> new Message(SUBJECT, " \n\t ")));
    }
}
