package es.codeurjc.students.trainfyre.statistics.infrastructure.adapter.in.web;

import es.codeurjc.students.trainfyre.statistics.domain.ConcurrentIncidenceUpdateException;
import es.codeurjc.students.trainfyre.statistics.domain.IncidenceAlreadyExistsException;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;

import java.util.NoSuchElementException;

import static org.assertj.core.api.Assertions.assertThat;

class IncidenceExceptionHandlerTest {

    private static final String MESSAGE = "something specific happened";

    private final IncidenceExceptionHandler handler = new IncidenceExceptionHandler();

    @Test
    void shouldAnswerNotFoundWithTheMessageWhenTheIncidenceDoesNotExist() {
        ProblemDetail problem = handler.handleNotFound(new NoSuchElementException(MESSAGE));

        assertThat(problem.getStatus()).isEqualTo(HttpStatus.NOT_FOUND.value());
        assertThat(problem.getDetail()).isEqualTo(MESSAGE);
    }

    @Test
    void shouldAnswerConflictWithTheMessageWhenTheExternalIdAlreadyExists() {
        ProblemDetail problem = handler.handleConflict(new IncidenceAlreadyExistsException(MESSAGE));

        assertThat(problem.getStatus()).isEqualTo(HttpStatus.CONFLICT.value());
        assertThat(problem.getDetail()).isEqualTo(MESSAGE);
    }

    @Test
    void shouldAnswerConflictWithTheMessageWhenAnotherTransactionChangedTheIncidence() {
        ProblemDetail problem = handler.handleConcurrentUpdate(new ConcurrentIncidenceUpdateException(MESSAGE));

        assertThat(problem.getStatus()).isEqualTo(HttpStatus.CONFLICT.value());
        assertThat(problem.getDetail()).isEqualTo(MESSAGE);
    }

    @Test
    void shouldAnswerBadRequestWithTheMessageWhenTheDomainRejectsAValue() {
        ProblemDetail problem = handler.handleInvalidValue(new IllegalArgumentException(MESSAGE));

        assertThat(problem.getStatus()).isEqualTo(HttpStatus.BAD_REQUEST.value());
        assertThat(problem.getDetail()).isEqualTo(MESSAGE);
    }
}
