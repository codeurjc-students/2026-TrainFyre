package es.codeurjc.students.trainfyre.images.infrastructure.adapter.in.web;

import es.codeurjc.students.trainfyre.images.application.port.in.command.ChangeAvatarDeniedException;
import es.codeurjc.students.trainfyre.images.application.port.in.query.AvatarNotFoundException;
import es.codeurjc.students.trainfyre.images.application.port.in.query.FindAvatarDeniedException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.multipart.MultipartException;
import org.springframework.web.multipart.support.MissingServletRequestPartException;

import java.util.UUID;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;

class ImageExceptionHandlerTest {

    private final ImageExceptionHandler handler = new ImageExceptionHandler();

    @ParameterizedTest(name = "{0}")
    @MethodSource("deniedExceptions")
    void shouldAnswerForbiddenWithoutLeakingTheIdsWhenAccessIsDenied(String scenario, RuntimeException exception) {
        ProblemDetail problem = handler.handleAccessDenied(exception);

        assertThat(problem.getStatus()).isEqualTo(HttpStatus.FORBIDDEN.value());
        assertThat(problem.getDetail()).isEqualTo("Access denied");
    }

    @Test
    void shouldAnswerNotFoundWhenTheAvatarDoesNotExist() {
        ProblemDetail problem = handler.handleAvatarNotFound();

        assertThat(problem.getStatus()).isEqualTo(HttpStatus.NOT_FOUND.value());
        assertThat(problem.getDetail()).isEqualTo("Avatar not found");
    }

    @Test
    void shouldAnswerNotFoundWithoutTheIdWhenTheAccountOfTheAvatarDoesNotExist() {
        ProblemDetail problem = handler.handleOwnerNotFound();

        assertThat(problem.getStatus()).isEqualTo(HttpStatus.NOT_FOUND.value());
        assertThat(problem.getDetail()).isEqualTo("Account not found");
    }

    @Test
    void shouldAnswerBadRequestWithTheMessageWhenTheFileIsNotValid() {
        ProblemDetail problem = handler.handleInvalidFile(new IllegalArgumentException("image file cannot be empty"));

        assertThat(problem.getStatus()).isEqualTo(HttpStatus.BAD_REQUEST.value());
        assertThat(problem.getDetail()).isEqualTo("image file cannot be empty");
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("missingFileExceptions")
    void shouldAnswerBadRequestWhenTheFileIsMissing(String scenario, Exception exception) {
        ProblemDetail problem = handler.handleMissingFile();

        assertThat(problem.getStatus()).isEqualTo(HttpStatus.BAD_REQUEST.value());
        assertThat(problem.getDetail()).isEqualTo("A file is required");
    }

    private static Stream<Arguments> deniedExceptions() {
        UUID id = UUID.randomUUID();

        return Stream.of(
                Arguments.of("change denied", new ChangeAvatarDeniedException(id)),
                Arguments.of("find denied", new FindAvatarDeniedException(id))
        );
    }

    private static Stream<Arguments> missingFileExceptions() {
        return Stream.of(
                Arguments.of("missing part", new MissingServletRequestPartException("file")),
                Arguments.of("missing parameter", new MissingServletRequestParameterException("file", "MultipartFile")),
                Arguments.of("invalid multipart", new MultipartException("not multipart"))
        );
    }
}
