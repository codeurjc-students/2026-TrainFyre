package es.codeurjc.students.trainfyre.users.infrastructure.adapter.in.web.request;

import es.codeurjc.students.trainfyre.common.domain.EmailAddress;
import es.codeurjc.students.trainfyre.users.application.port.in.command.LoginCommand;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.Set;

import static es.codeurjc.students.trainfyre.common.RequestValidation.violatedPaths;
import static es.codeurjc.students.trainfyre.users.UserFixtures.CLIENT;
import static es.codeurjc.students.trainfyre.users.infrastructure.adapter.in.web.request.UserConstraints.EMAIL_MAX_LENGTH;
import static es.codeurjc.students.trainfyre.users.infrastructure.adapter.in.web.request.UserConstraints.PASSWORD_MAX_LENGTH;
import static org.assertj.core.api.Assertions.assertThat;

class LoginRequestTest {

    private static final String EMAIL = "pablo@trainfyre.test";
    private static final String PASSWORD = "any-password";

    @Test
    void shouldAcceptCredentialsWithinTheLimits() {
        assertThat(violatedPaths(new LoginRequest(EMAIL, PASSWORD))).isEmpty();
        assertThat(violatedPaths(new LoginRequest("u".repeat(EMAIL_MAX_LENGTH), "p".repeat(PASSWORD_MAX_LENGTH))))
                .isEmpty();
    }

    @ParameterizedTest(name = "[{index}] email=''{0}''")
    @NullAndEmptySource
    @ValueSource(strings = {" "})
    void shouldRejectBlankEmail(String email) {
        assertThat(violatedPaths(new LoginRequest(email, PASSWORD))).containsExactly("email");
    }

    @ParameterizedTest(name = "[{index}] password=''{0}''")
    @NullAndEmptySource
    @ValueSource(strings = {" "})
    void shouldRejectBlankPassword(String password) {
        assertThat(violatedPaths(new LoginRequest(EMAIL, password))).containsExactly("password");
    }

    @Test
    void shouldRejectCredentialsLongerThanTheMaximum() {
        LoginRequest request = new LoginRequest("u".repeat(EMAIL_MAX_LENGTH + 1),
                "p".repeat(PASSWORD_MAX_LENGTH + 1));

        assertThat(violatedPaths(request)).isEqualTo(Set.of("email", "password"));
    }

    @Test
    void shouldBuildTheCommandWithTheCredentials() {
        assertThat(new LoginRequest(EMAIL, PASSWORD).toCommand(CLIENT)).isEqualTo(new LoginCommand(new EmailAddress(EMAIL), PASSWORD, CLIENT));
    }

    @Test
    void shouldHideThePasswordWhenPrinted() {
        assertThat(new LoginRequest(EMAIL, PASSWORD))
                .hasToString("LoginRequest[email=" + EMAIL + ", password=****]");
    }
}
