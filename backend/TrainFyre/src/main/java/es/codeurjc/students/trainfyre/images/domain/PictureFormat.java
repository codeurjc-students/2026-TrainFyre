package es.codeurjc.students.trainfyre.images.domain;

import org.jmolecules.ddd.annotation.ValueObject;

import java.nio.charset.StandardCharsets;
import java.util.Arrays;

/**
 * The formats that a picture can have. It is told by how the file begins, because what the request says of it can be false.
 */
@ValueObject
public enum PictureFormat {

    PNG("image/png", "\u0089PNG\r\n\u001a\n"),
    JPEG("image/jpeg", "\u00ff\u00d8\u00ff"),
    /** After the first four bytes comes the size of the file, which is different in each one. */
    WEBP("image/webp", "RIFF....WEBP");

    /** How many bytes are needed to tell the format. */
    public static final int SIGNATURE_LENGTH = 12;

    private static final byte ANY = '.';

    private final String contentType;
    private final byte[] signature;

    PictureFormat(String contentType, String signature) {
        this.contentType = contentType;
        this.signature = signature.getBytes(StandardCharsets.ISO_8859_1);
    }

    /**
     * @param firstBytes at least the first {@link #SIGNATURE_LENGTH} of the file, or all of them if it is shorter
     * @throws UnsupportedPictureException if the file is not a picture of any of these formats
     */
    public static PictureFormat of(byte[] firstBytes) {
        return Arrays.stream(values())
                .filter(format -> format.isStartOf(firstBytes))
                .findFirst()
                .orElseThrow(UnsupportedPictureException::new);
    }

    public String contentType() {
        return contentType;
    }

    private boolean isStartOf(byte[] file) {
        if (file.length < signature.length) return false;

        for (int i = 0; i < signature.length; i++) {
            if (signature[i] != ANY && signature[i] != file[i]) return false;
        }
        return true;
    }
}
