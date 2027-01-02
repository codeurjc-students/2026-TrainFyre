package es.codeurjc.students.trainfyre.images.domain;

/** The file is not a picture, or its format is not one of {@link PictureFormat}. */
public class UnsupportedPictureException extends RuntimeException {

    public UnsupportedPictureException() {
        super("the file should be a PNG, JPEG or WebP picture");
    }
}
