package es.codeurjc.students.trainfyre.users.infrastructure.adapter.in.web.request;

import es.codeurjc.students.trainfyre.common.domain.EmailAddress;
import es.codeurjc.students.trainfyre.users.application.port.in.command.RequestPasswordRecoveryCommand;
import es.codeurjc.students.trainfyre.users.application.port.in.command.ResetPasswordCommand;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import java.util.stream.Stream;

import static es.codeurjc.students.trainfyre.common.RequestValidation.violatedPaths;
import static es.codeurjc.students.trainfyre.users.UserFixtures.CLIENT;
import static es.codeurjc.students.trainfyre.users.infrastructure.adapter.in.web.request.UserConstraints.EMAIL_MAX_LENGTH;
import static es.codeurjc.students.trainfyre.users.infrastructure.adapter.in.web.request.UserConstraints.PASSWORD_MAX_LENGTH;
import static es.codeurjc.students.trainfyre.users.infrastructure.adapter.in.web.request.UserConstraints.PASSWORD_MIN_LENGTH;
import static es.codeurjc.students.trainfyre.users.infrastructure.adapter.in.web.request.UserConstraints.TOKEN_MAX_LENGTH;
import static org.assertj.core.api.Assertions.assertThat;

class PasswordRecoveryRequestsTest {

    private static final String TOKEN = "abc_DEF-123";
    private static final String PASSWORD = "a-new-password-123";

    @ParameterizedTest(name = "{0}")
    @MethodSource("invalidRequests")
    void shouldRejectWhatIsMissingOrOutsideItsLength(String scenario, Object request, String path) {
        assertThat(violatedPaths(request)).containsExactly(path);
    }

    private static Stream<Arguments> invalidRequests() {
        return Stream.of(
                Arguments.of("no email", new RequestPasswordRecoveryRequest(null), "email"),
                Arguments.of("blank email", new RequestPasswordRecoveryRequest(" "), "email"),
                Arguments.of("long email", new RequestPasswordRecoveryRequest("a".repeat(EMAIL_MAX_LENGTH + 1)), "email"),
                Arguments.of("blank token", new ResetPasswordRequest(" ", PASSWORD), "token"),
                Arguments.of("long token", new ResetPasswordRequest("t".repeat(TOKEN_MAX_LENGTH + 1), PASSWORD), "token"),
                Arguments.of("no password", new ResetPasswordRequest(TOKEN, null), "password"),
                Arguments.of("short password", new ResetPasswordRequest(TOKEN, "p".repeat(PASSWORD_MIN_LENGTH - 1)), "password"),
                Arguments.of("long password", new ResetPasswordRequest(TOKEN, "p".repeat(PASSWORD_MAX_LENGTH + 1)), "password")
        );
    }

    @Test
    void shouldBuildTheCommands() {
        assertThat(new RequestPasswordRecoveryRequest("pablo@trainfyre.test").toCommand(CLIENT))
                .isEqualTo(new RequestPasswordRecoveryCommand(new EmailAddress("pablo@trainfyre.test"), CLIENT));
        assertThat(new ResetPasswordRequest(TOKEN, PASSWORD).toCommand()).isEqualTo(new ResetPasswordCommand(TOKEN, PASSWORD));
    }

    @Test
    void shouldHideTheTokenAndThePasswordWhenPrinted() {
        assertThat(new ResetPasswordRequest(TOKEN, PASSWORD)).hasToString("ResetPasswordRequest[token=****, password=****]");
    }
}
