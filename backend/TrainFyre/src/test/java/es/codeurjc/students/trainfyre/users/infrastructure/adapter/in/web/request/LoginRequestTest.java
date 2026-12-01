package es.codeurjc.students.trainfyre.users.infrastructure.adapter.in.web.request;

import es.codeurjc.students.trainfyre.users.application.port.in.command.LoginCommand;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.Set;

import static es.codeurjc.students.trainfyre.common.RequestValidation.violatedPaths;
import static es.codeurjc.students.trainfyre.users.infrastructure.adapter.in.web.request.UserConstraints.PASSWORD_MAX_LENGTH;
import static es.codeurjc.students.trainfyre.users.infrastructure.adapter.in.web.request.UserConstraints.USERNAME_MAX_LENGTH;
import static org.assertj.core.api.Assertions.assertThat;

class LoginRequestTest {

    private static final String USERNAME = "pablo";
    private static final String PASSWORD = "any-password";

    @Test
    void shouldAcceptCredentialsWithinTheLimits() {
        assertThat(violatedPaths(new LoginRequest(USERNAME, PASSWORD))).isEmpty();
        assertThat(violatedPaths(new LoginRequest("u".repeat(USERNAME_MAX_LENGTH), "p".repeat(PASSWORD_MAX_LENGTH))))
                .isEmpty();
    }

    @ParameterizedTest(name = "[{index}] username=''{0}''")
    @NullAndEmptySource
    @ValueSource(strings = {" "})
    void shouldRejectBlankUsername(String username) {
        assertThat(violatedPaths(new LoginRequest(username, PASSWORD))).containsExactly("username");
    }

    @ParameterizedTest(name = "[{index}] password=''{0}''")
    @NullAndEmptySource
    @ValueSource(strings = {" "})
    void shouldRejectBlankPassword(String password) {
        assertThat(violatedPaths(new LoginRequest(USERNAME, password))).containsExactly("password");
    }

    @Test
    void shouldRejectCredentialsLongerThanTheMaximum() {
        LoginRequest request = new LoginRequest("u".repeat(USERNAME_MAX_LENGTH + 1),
                "p".repeat(PASSWORD_MAX_LENGTH + 1));

        assertThat(violatedPaths(request)).isEqualTo(Set.of("username", "password"));
    }

    @Test
    void shouldBuildTheCommandWithTheCredentials() {
        assertThat(new LoginRequest(USERNAME, PASSWORD).toCommand()).isEqualTo(new LoginCommand(USERNAME, PASSWORD));
    }

    @Test
    void shouldHideThePasswordWhenPrinted() {
        assertThat(new LoginRequest(USERNAME, PASSWORD))
                .hasToString("LoginRequest[username=" + USERNAME + ", password=****]");
    }
}
