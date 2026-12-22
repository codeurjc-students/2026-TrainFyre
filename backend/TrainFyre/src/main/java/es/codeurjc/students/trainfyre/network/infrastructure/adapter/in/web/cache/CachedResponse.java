package es.codeurjc.students.trainfyre.network.infrastructure.adapter.in.web.cache;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.io.UncheckedIOException;
import java.util.zip.GZIPInputStream;
import java.util.zip.GZIPOutputStream;

import org.springframework.util.DigestUtils;

/**
 * A successful response ready to be sent again: its body is kept compressed, and the entity tag identifies its content.
 */
final class CachedResponse {

    private final String contentType;
    private final String entityTag;
    private final byte[] compressedBody;

    private CachedResponse(String contentType, String entityTag, byte[] compressedBody) {
        this.contentType = contentType;
        this.entityTag = entityTag;
        this.compressedBody = compressedBody;
    }

    static CachedResponse of(String contentType, byte[] body) {
        ByteArrayOutputStream compressed = new ByteArrayOutputStream();
        try (OutputStream gzip = new GZIPOutputStream(compressed)) {
            gzip.write(body);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }

        // The tag is weak because the compressed and the plain body share it.
        return new CachedResponse(contentType, "W/\"" + DigestUtils.md5DigestAsHex(body) + "\"", compressed.toByteArray());
    }

    String contentType() {
        return contentType;
    }

    String entityTag() {
        return entityTag;
    }

    int size() {
        return compressedBody.length;
    }

    void writeCompressedTo(OutputStream output) throws IOException {
        output.write(compressedBody);
    }

    void writePlainTo(OutputStream output) throws IOException {
        try (GZIPInputStream gzip = new GZIPInputStream(new ByteArrayInputStream(compressedBody))) {
            gzip.transferTo(output);
        }
    }
}
