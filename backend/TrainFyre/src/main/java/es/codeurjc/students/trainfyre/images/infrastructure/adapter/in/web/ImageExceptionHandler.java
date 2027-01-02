package es.codeurjc.students.trainfyre.images.infrastructure.adapter.in.web;

import es.codeurjc.students.trainfyre.images.application.port.in.command.AvatarOwnerNotFoundException;
import es.codeurjc.students.trainfyre.images.application.port.in.command.ChangeAvatarDeniedException;
import es.codeurjc.students.trainfyre.images.application.port.in.query.AvatarNotFoundException;
import es.codeurjc.students.trainfyre.images.application.port.in.query.FindAvatarDeniedException;
import lombok.extern.slf4j.Slf4j;
import es.codeurjc.students.trainfyre.images.domain.UnsupportedPictureException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.multipart.MultipartException;
import org.springframework.web.multipart.support.MissingServletRequestPartException;

/**
 * Translates the errors of the avatar controller into problem details. The denied messages contain user ids,
 * so they are only logged.
 */
@Slf4j
@RestControllerAdvice(assignableTypes = ImageController.class)
public class ImageExceptionHandler {

    @ExceptionHandler({ChangeAvatarDeniedException.class, FindAvatarDeniedException.class})
    public ProblemDetail handleAccessDenied(RuntimeException exception) {
        log.warn("Access denied: {}", exception.getMessage());
        return ProblemDetail.forStatusAndDetail(HttpStatus.FORBIDDEN, "Access denied");
    }

    @ExceptionHandler(AvatarOwnerNotFoundException.class)
    public ProblemDetail handleOwnerNotFound() {
        return ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, "Account not found");
    }

    @ExceptionHandler(AvatarNotFoundException.class)
    public ProblemDetail handleAvatarNotFound() {
        return ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, "Avatar not found");
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ProblemDetail handleInvalidFile(IllegalArgumentException exception) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, exception.getMessage());
    }

    @ExceptionHandler(UnsupportedPictureException.class)
    public ProblemDetail handleUnsupportedPicture(UnsupportedPictureException exception) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.UNSUPPORTED_MEDIA_TYPE, exception.getMessage());
    }

    @ExceptionHandler({
            MissingServletRequestPartException.class,
            MissingServletRequestParameterException.class,
            MultipartException.class
    })
    public ProblemDetail handleMissingFile() {
        return ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, "A file is required");
    }
}
