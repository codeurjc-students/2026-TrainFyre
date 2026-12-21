package es.codeurjc.students.trainfyre.users.infrastructure.adapter.in.web.request;

import es.codeurjc.students.trainfyre.users.application.port.in.command.ConfirmEmailCommand;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

import static es.codeurjc.students.trainfyre.common.RequestValidation.violatedPaths;
import static es.codeurjc.students.trainfyre.users.infrastructure.adapter.in.web.request.UserConstraints.TOKEN_MAX_LENGTH;
import static org.assertj.core.api.Assertions.assertThat;

class ConfirmEmailRequestTest {

    private static final String TOKEN = "abc_DEF-123";

    @Test
    void shouldAcceptATokenWithinTheLimit() {
        assertThat(violatedPaths(new ConfirmEmailRequest(TOKEN))).isEmpty();
        assertThat(violatedPaths(new ConfirmEmailRequest("t".repeat(TOKEN_MAX_LENGTH)))).isEmpty();
    }

    @ParameterizedTest(name = "[{index}] token=''{0}''")
    @NullAndEmptySource
    @ValueSource(strings = {" "})
    void shouldRejectABlankToken(String token) {
        assertThat(violatedPaths(new ConfirmEmailRequest(token))).containsExactly("token");
    }

    @Test
    void shouldRejectATokenLongerThanTheLimit() {
        assertThat(violatedPaths(new ConfirmEmailRequest("t".repeat(TOKEN_MAX_LENGTH + 1)))).containsExactly("token");
    }

    @Test
    void shouldBuildTheCommandAndHideTheTokenWhenPrinted() {
        ConfirmEmailRequest request = new ConfirmEmailRequest(TOKEN);

        assertThat(request.toCommand()).isEqualTo(new ConfirmEmailCommand(TOKEN));
        assertThat(request).hasToString("ConfirmEmailRequest[token=****]");
    }
}
