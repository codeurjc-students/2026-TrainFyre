package es.codeurjc.students.trainfyre.notifications.domain;

import es.codeurjc.students.trainfyre.common.domain.EmailAddress;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.function.Executable;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.junit.jupiter.params.provider.Arguments.argumentSet;

class NotificationRequestedTest {

    private static final EmailAddress ANA = new EmailAddress("ana@example.com");
    private static final EmailAddress LUIS = new EmailAddress("luis@example.com");
    private static final Message MESSAGE = new Message("Incidencia en la línea 27", "Avería en la línea 27.");

    @ParameterizedTest
    @MethodSource("nullArguments")
    void shouldRejectNullArguments(Executable construction) {
        assertThatThrownBy(construction::execute).isInstanceOf(NullPointerException.class);
    }

    @Test
    void shouldRejectEmptyRecipients() {
        Set<EmailAddress> nobody = Set.of();

        assertThatThrownBy(() -> new NotificationRequested(nobody, MESSAGE)).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void shouldKeepTheRecipientsAndTheMessage() {
        NotificationRequested event = new NotificationRequested(Set.of(ANA, LUIS), MESSAGE);

        assertThat(event.recipients()).containsExactlyInAnyOrder(ANA, LUIS);
        assertThat(event.message()).isEqualTo(MESSAGE);
    }

    @Test
    void shouldNotChangeWhenTheOriginalRecipientsChange() {
        Set<EmailAddress> recipients = new HashSet<>(Set.of(ANA));
        NotificationRequested event = new NotificationRequested(recipients, MESSAGE);

        recipients.add(LUIS);

        assertThat(event.recipients()).containsExactly(ANA);
    }

    @Test
    void shouldNotLetTheRecipientsBeModified() {
        NotificationRequested event = new NotificationRequested(new HashSet<>(Set.of(ANA)), MESSAGE);
        Set<EmailAddress> recipients = event.recipients();

        assertThatThrownBy(() -> recipients.add(LUIS)).isInstanceOf(UnsupportedOperationException.class);
    }

    static Stream<Arguments> nullArguments() {
        Set<EmailAddress> withNull = new HashSet<>(Arrays.asList(ANA, null));
        return Stream.of(
                argumentSet("null recipients", (Executable) () -> new NotificationRequested(null, MESSAGE)),
                argumentSet("null recipient among them", (Executable) () -> new NotificationRequested(withNull, MESSAGE)),
                argumentSet("null message", (Executable) () -> new NotificationRequested(Set.of(ANA), null)));
    }
}
