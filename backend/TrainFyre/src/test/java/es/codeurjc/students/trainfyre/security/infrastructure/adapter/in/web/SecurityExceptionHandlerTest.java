package es.codeurjc.students.trainfyre.security.infrastructure.adapter.in.web;

import es.codeurjc.students.trainfyre.security.domain.TooManyAttemptsException;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;

import java.time.Duration;

import static org.assertj.core.api.Assertions.assertThat;

class SecurityExceptionHandlerTest {

    private final SecurityExceptionHandler handler = new SecurityExceptionHandler();

    @Test
    void shouldTellInHowManySecondsToTryAgainWithoutFallingShort() {
        ResponseEntity<ProblemDetail> answer = handler.handleTooManyAttempts(new TooManyAttemptsException(Duration.ofMillis(1_500)));

        assertThat(answer.getStatusCode()).isEqualTo(HttpStatus.TOO_MANY_REQUESTS);
        assertThat(answer.getHeaders().getFirst(HttpHeaders.RETRY_AFTER)).isEqualTo("2");
        assertThat(answer.getBody()).isNotNull().extracting(ProblemDetail::getDetail).isEqualTo("Too many attempts");
    }

    @Test
    void shouldAskToTryAgainInAFewSecondsWhenThereAreTooManyPasswordsWaiting() {
        ResponseEntity<ProblemDetail> answer = handler.handlePasswordChecksBusy();

        assertThat(answer.getStatusCode()).isEqualTo(HttpStatus.SERVICE_UNAVAILABLE);
        assertThat(answer.getHeaders().getFirst(HttpHeaders.RETRY_AFTER)).isEqualTo("5");
        assertThat(answer.getBody()).isNotNull().extracting(ProblemDetail::getDetail).isEqualTo("Too many sign-ins at the same time");
    }
}
