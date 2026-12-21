package es.codeurjc.students.trainfyre.notifications.infrastructure.adapter.out.mail;

import es.codeurjc.students.trainfyre.notifications.application.port.out.EmailDeliveryException;
import es.codeurjc.students.trainfyre.notifications.domain.Email;
import es.codeurjc.students.trainfyre.notifications.domain.EmailAddress;
import es.codeurjc.students.trainfyre.notifications.domain.Message;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mail.MailSendException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

@ExtendWith(MockitoExtension.class)
class SmtpEmailSenderTest {

    private static final String FROM = "alertas@trainfyre.example";
    private static final Email EMAIL = new Email(
            new EmailAddress("ana@example.com"), new Message("Incidencia en la línea 27", "Avería en la línea 27.\nRetraso: 20 min."));

    @Mock
    private JavaMailSender mailSender;
    private SmtpEmailSender emailSender;

    @BeforeEach
    void setUp() {
        emailSender = new SmtpEmailSender(mailSender, FROM);
    }

    @Test
    void shouldSendAPlainTextMessageFromTheConfiguredSenderToTheRecipientWithTheSubjectAndBody() {
        emailSender.send(EMAIL);

        ArgumentCaptor<SimpleMailMessage> captor = ArgumentCaptor.forClass(SimpleMailMessage.class);
        verify(mailSender).send(captor.capture());
        SimpleMailMessage sent = captor.getValue();
        assertThat(sent.getFrom()).isEqualTo(FROM);
        assertThat(sent.getTo()).containsExactly("ana@example.com");
        assertThat(sent.getSubject()).isEqualTo("Incidencia en la línea 27");
        assertThat(sent.getText()).isEqualTo("Avería en la línea 27.\nRetraso: 20 min.");
    }

    @Test
    void shouldReportAsUndeliverableTheEmailsTheMailServiceCannotTake() {
        MailSendException failure = new MailSendException("connection refused");
        doThrow(failure).when(mailSender).send(any(SimpleMailMessage.class));

        assertThatThrownBy(() -> emailSender.send(EMAIL))
                .isInstanceOf(EmailDeliveryException.class)
                .hasCause(failure);
    }

    @Test
    void shouldRejectNullEmailWithoutSending() {
        assertThatThrownBy(() -> emailSender.send(null)).isInstanceOf(NullPointerException.class);

        verifyNoInteractions(mailSender);
    }

    @Test
    void shouldRejectNullSender() {
        assertThatThrownBy(() -> new SmtpEmailSender(mailSender, null)).isInstanceOf(NullPointerException.class);
    }

    @ParameterizedTest(name = "[{index}] \"{0}\"")
    @ValueSource(strings = {"", "  ", "not-an-email", "alertas@trainfyre"})
    void shouldRejectSenderThatIsNotAnEmailAddress(String from) {
        assertThatThrownBy(() -> new SmtpEmailSender(mailSender, from)).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void shouldSendFromTheConfiguredSenderTrimmedAndInLowerCase() {
        new SmtpEmailSender(mailSender, "  Alertas@TrainFyre.example ").send(EMAIL);

        ArgumentCaptor<SimpleMailMessage> captor = ArgumentCaptor.forClass(SimpleMailMessage.class);
        verify(mailSender).send(captor.capture());
        assertThat(captor.getValue().getFrom()).isEqualTo(FROM);
    }
}
