package es.codeurjc.students.trainfyre.images.infrastructure.adapter.in.web;

import es.codeurjc.students.trainfyre.images.application.port.DeleteUserAvatarUseCase;
import es.codeurjc.students.trainfyre.images.application.port.FindUserAvatarUseCase;
import es.codeurjc.students.trainfyre.images.application.port.UploadUserAvatarUseCase;
import es.codeurjc.students.trainfyre.images.application.port.in.command.Delete;
import es.codeurjc.students.trainfyre.images.application.port.in.command.Upload;
import es.codeurjc.students.trainfyre.images.application.port.in.query.Find;
import es.codeurjc.students.trainfyre.images.domain.Image;
import es.codeurjc.students.trainfyre.images.domain.PictureFormat;
import es.codeurjc.students.trainfyre.images.domain.UnsupportedPictureException;
import es.codeurjc.students.trainfyre.security.domain.AuthenticatedUser;
import lombok.AllArgsConstructor;
import lombok.NonNull;
import org.jmolecules.architecture.hexagonal.PrimaryAdapter;
import org.springframework.core.io.InputStreamResource;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.InvalidMediaTypeException;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.util.UUID;

@AllArgsConstructor
@PrimaryAdapter
@RestController
@RequestMapping("/api/v2/avatars")
public class ImageController {

    private final UploadUserAvatarUseCase uploadUserAvatarUseCase;
    private final FindUserAvatarUseCase findUserAvatarUseCase;
    private final DeleteUserAvatarUseCase deleteUserAvatarUseCase;

    @PutMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public Void upload(@NonNull @PathVariable("id") UUID id, @AuthenticationPrincipal AuthenticatedUser authenticatedUser, @NonNull @RequestParam("file") MultipartFile file) {
        return upload(authenticatedUser, id, file);
    }

    @PutMapping("/me")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public Void upload(@AuthenticationPrincipal AuthenticatedUser authenticatedUser, @NonNull @RequestParam("file") MultipartFile file) {
        return upload(authenticatedUser, authenticatedUser.id(), file);
    }

    @GetMapping("/{id}")
    public ResponseEntity<InputStreamResource> find(@NonNull @PathVariable("id") UUID id, @AuthenticationPrincipal AuthenticatedUser authenticatedUser) {
        return toResponse(findUserAvatarUseCase.execute(new Find(authenticatedUser, id)));
    }

    @GetMapping("/me")
    public ResponseEntity<InputStreamResource> find(@AuthenticationPrincipal AuthenticatedUser authenticatedUser) {
        return toResponse(findUserAvatarUseCase.execute(new Find(authenticatedUser, authenticatedUser.id())));
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public Void delete(@NonNull @PathVariable("id") UUID id, @AuthenticationPrincipal AuthenticatedUser authenticatedUser) {
        return deleteUserAvatarUseCase.execute(new Delete(authenticatedUser, id));
    }

    @DeleteMapping("/me")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public Void delete(@AuthenticationPrincipal AuthenticatedUser authenticatedUser) {
        return deleteUserAvatarUseCase.execute(new Delete(authenticatedUser, authenticatedUser.id()));
    }

    /**
     * @throws IllegalArgumentException if the file is empty
     * @throws UnsupportedPictureException if it is not a picture
     */
    private Void upload(AuthenticatedUser authenticatedUser, UUID id, MultipartFile file) {
        if (file.isEmpty()) {
            throw new IllegalArgumentException("image file cannot be empty");
        }

        try (InputStream inputStream = file.getInputStream()) {
            Image image = new Image(id, inputStream, file.getSize(), formatOf(file).contentType());
            return uploadUserAvatarUseCase.execute(new Upload(authenticatedUser, image));
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private static PictureFormat formatOf(MultipartFile file) throws IOException {
        try (InputStream start = file.getInputStream()) {
            return PictureFormat.of(start.readNBytes(PictureFormat.SIGNATURE_LENGTH));
        }
    }

    /**
     * Returns the bytes of the image with its Content-Type and Content-Length.
     * The InputStreamResource is closed when the response has been written.
     */
    private static ResponseEntity<InputStreamResource> toResponse(Image image) {

        ResponseEntity.BodyBuilder response = ResponseEntity.ok()
                .contentType(mediaTypeOf(image.contentType()))
                .cacheControl(CacheControl.noCache().cachePrivate());

        // A length of 0 means unknown: the header is not set so that the response is not truncated.
        if (image.contentLength() > 0) {
            response.contentLength(image.contentLength());
        }

        return response.body(new InputStreamResource(image.content()));

    }

    /** A stored Content-Type that is not valid must not prevent the image from being served. */
    private static MediaType mediaTypeOf(String contentType) {

        try {
            return MediaType.parseMediaType(contentType);
        } catch (InvalidMediaTypeException e) {
            return MediaType.APPLICATION_OCTET_STREAM;
        }

    }

}
