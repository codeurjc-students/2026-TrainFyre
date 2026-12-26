package es.codeurjc.students.trainfyre.users.infrastructure.adapter.in.web.request;

import es.codeurjc.students.trainfyre.common.domain.EmailAddress;
import es.codeurjc.students.trainfyre.users.application.port.in.command.CreateUserCommand;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.Set;
import java.util.stream.Stream;

import static es.codeurjc.students.trainfyre.common.RequestValidation.violatedPaths;
import static es.codeurjc.students.trainfyre.users.UserFixtures.CLIENT;
import static es.codeurjc.students.trainfyre.users.infrastructure.adapter.in.web.request.UserConstraints.EMAIL_MAX_LENGTH;
import static es.codeurjc.students.trainfyre.users.infrastructure.adapter.in.web.request.UserConstraints.PASSWORD_MAX_LENGTH;
import static es.codeurjc.students.trainfyre.users.infrastructure.adapter.in.web.request.UserConstraints.PASSWORD_MIN_LENGTH;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class CreateUserRequestTest {

    private static final String EMAIL = "Pablo.Sainz@TrainFyre.test";
    private static final String PASSWORD = "a-long-enough-password";

    @Test
    void shouldAcceptEmailAndPasswordWithinTheLimits() {
        assertThat(violatedPaths(new CreateUserRequest(EMAIL, PASSWORD))).isEmpty();
    }

    @ParameterizedTest(name = "[{index}] email=''{0}''")
    @NullAndEmptySource
    @ValueSource(strings = {" "})
    void shouldRejectBlankEmail(String email) {
        assertThat(violatedPaths(new CreateUserRequest(email, PASSWORD))).contains("email");
    }

    @Test
    void shouldRejectEmailLongerThanTheMaximum() {
        String tooLong = "a".repeat(EMAIL_MAX_LENGTH - "@trainfyre.test".length() + 1) + "@trainfyre.test";

        assertThat(violatedPaths(new CreateUserRequest(tooLong, PASSWORD))).containsExactly("email");
    }

    @Test
    void shouldRejectAMalformedEmailWhenBuildingTheCommand() {
        CreateUserRequest request = new CreateUserRequest("not-an-email", PASSWORD);

        assertThatThrownBy(() -> request.toCommand(CLIENT)).isInstanceOf(IllegalArgumentException.class);
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("passwordsOutsideTheLimits")
    void shouldRejectPasswordThatIsMissingBlankOrOutsideTheLength(String scenario, String password) {
        assertThat(violatedPaths(new CreateUserRequest(EMAIL, password))).contains("password");
    }

    @Test
    void shouldAcceptPasswordWithTheMinimumAndMaximumLength() {
        assertThat(violatedPaths(new CreateUserRequest(EMAIL, "p".repeat(PASSWORD_MIN_LENGTH)))).isEmpty();
        assertThat(violatedPaths(new CreateUserRequest(EMAIL, "p".repeat(PASSWORD_MAX_LENGTH)))).isEmpty();
    }

    @Test
    void shouldReportEveryInvalidField() {
        assertThat(violatedPaths(new CreateUserRequest(null, null))).isEqualTo(Set.of("email", "password"));
    }

    @Test
    void shouldBuildTheCommandWithTheCredentials() {
        assertThat(new CreateUserRequest(EMAIL, PASSWORD).toCommand(CLIENT))
                .isEqualTo(new CreateUserCommand(new EmailAddress(EMAIL), PASSWORD, CLIENT));
    }

    @Test
    void shouldHideThePasswordWhenPrinted() {
        assertThat(new CreateUserRequest(EMAIL, PASSWORD))
                .hasToString("CreateUserRequest[email=" + EMAIL + ", password=****]");
    }

    private static Stream<Arguments> passwordsOutsideTheLimits() {
        return Stream.of(
                Arguments.of("null", null),
                Arguments.of("empty", ""),
                Arguments.of("blank", " ".repeat(PASSWORD_MIN_LENGTH)),
                Arguments.of("shorter than the minimum", "p".repeat(PASSWORD_MIN_LENGTH - 1)),
                Arguments.of("longer than the maximum", "p".repeat(PASSWORD_MAX_LENGTH + 1))
        );
    }
}
