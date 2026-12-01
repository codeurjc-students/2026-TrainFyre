package es.codeurjc.students.trainfyre.users.infrastructure.adapter.in.web.response;

import es.codeurjc.students.trainfyre.security.domain.AccessToken;
import org.junit.jupiter.api.Test;

import java.time.Duration;

import static org.assertj.core.api.Assertions.assertThat;

class TokenResponseTest {

    @Test
    void shouldExposeTheTokenAsABearerWithItsLifetimeInSeconds() {
        TokenResponse response = TokenResponse.from(new AccessToken("jwt-value", Duration.ofMinutes(15)));

        assertThat(response).isEqualTo(new TokenResponse("jwt-value", "Bearer", 900));
    }

    @Test
    void shouldHideTheTokenWhenPrinted() {
        assertThat(new TokenResponse("jwt-value", "Bearer", 900))
                .hasToString("TokenResponse[accessToken=****, tokenType=Bearer, expiresIn=900]");
    }
}
