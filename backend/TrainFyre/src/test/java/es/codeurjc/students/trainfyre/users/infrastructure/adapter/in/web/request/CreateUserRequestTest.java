package es.codeurjc.students.trainfyre.users.infrastructure.adapter.in.web.request;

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
import static es.codeurjc.students.trainfyre.users.infrastructure.adapter.in.web.request.UserConstraints.PASSWORD_MAX_LENGTH;
import static es.codeurjc.students.trainfyre.users.infrastructure.adapter.in.web.request.UserConstraints.PASSWORD_MIN_LENGTH;
import static es.codeurjc.students.trainfyre.users.infrastructure.adapter.in.web.request.UserConstraints.USERNAME_MAX_LENGTH;
import static es.codeurjc.students.trainfyre.users.infrastructure.adapter.in.web.request.UserConstraints.USERNAME_MIN_LENGTH;
import static org.assertj.core.api.Assertions.assertThat;

class CreateUserRequestTest {

    private static final String USERNAME = "pablo.sainz";
    private static final String PASSWORD = "a-long-enough-password";

    @Test
    void shouldAcceptUsernameAndPasswordWithinTheLimits() {
        assertThat(violatedPaths(new CreateUserRequest(USERNAME, PASSWORD))).isEmpty();
    }

    @ParameterizedTest(name = "[{index}] username=''{0}''")
    @NullAndEmptySource
    @ValueSource(strings = {" ", "ab", "has space", "bad/name"})
    void shouldRejectUsernameThatIsBlankShortOrWithForbiddenCharacters(String username) {
        assertThat(violatedPaths(new CreateUserRequest(username, PASSWORD))).contains("username");
    }

    @Test
    void shouldAcceptUsernameWithTheMinimumAndMaximumLength() {
        assertThat(violatedPaths(new CreateUserRequest("a".repeat(USERNAME_MIN_LENGTH), PASSWORD))).isEmpty();
        assertThat(violatedPaths(new CreateUserRequest("a".repeat(USERNAME_MAX_LENGTH), PASSWORD))).isEmpty();
    }

    @Test
    void shouldRejectUsernameLongerThanTheMaximum() {
        assertThat(violatedPaths(new CreateUserRequest("a".repeat(USERNAME_MAX_LENGTH + 1), PASSWORD)))
                .containsExactly("username");
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("passwordsOutsideTheLimits")
    void shouldRejectPasswordThatIsMissingBlankOrOutsideTheLength(String scenario, String password) {
        assertThat(violatedPaths(new CreateUserRequest(USERNAME, password))).contains("password");
    }

    @Test
    void shouldAcceptPasswordWithTheMinimumAndMaximumLength() {
        assertThat(violatedPaths(new CreateUserRequest(USERNAME, "p".repeat(PASSWORD_MIN_LENGTH)))).isEmpty();
        assertThat(violatedPaths(new CreateUserRequest(USERNAME, "p".repeat(PASSWORD_MAX_LENGTH)))).isEmpty();
    }

    @Test
    void shouldReportEveryInvalidField() {
        assertThat(violatedPaths(new CreateUserRequest(null, null))).isEqualTo(Set.of("username", "password"));
    }

    @Test
    void shouldBuildTheCommandWithTheCredentials() {
        assertThat(new CreateUserRequest(USERNAME, PASSWORD).toCommand())
                .isEqualTo(new CreateUserCommand(USERNAME, PASSWORD));
    }

    @Test
    void shouldHideThePasswordWhenPrinted() {
        assertThat(new CreateUserRequest(USERNAME, PASSWORD))
                .hasToString("CreateUserRequest[username=" + USERNAME + ", password=****]");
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
