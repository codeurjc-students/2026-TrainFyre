package es.codeurjc.students.trainfyre.images.domain;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.HexFormat;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class PictureFormatTest {

    @ParameterizedTest(name = "{0}")
    @CsvSource({
            "PNG, image/png, 89504E470D0A1A0A0000000D",
            "JPEG, image/jpeg, FFD8FFE000104A4649460001",
            "WEBP, image/webp, 524946462400000057454250"
    })
    void shouldTellTheFormatByTheFirstBytes(PictureFormat format, String contentType, String firstBytes) {
        assertThat(PictureFormat.of(HexFormat.of().parseHex(firstBytes))).isEqualTo(format);
        assertThat(format.contentType()).isEqualTo(contentType);
    }

    @ParameterizedTest(name = "{0}")
    @ValueSource(strings = {"<html><script>", "GIF89a0000000", "RIFF0000WAVE", "RIFF", "\u0089PN"})
    void shouldRejectAnythingElse(String content) {
        byte[] bytes = content.getBytes(java.nio.charset.StandardCharsets.ISO_8859_1);

        assertThatThrownBy(() -> PictureFormat.of(bytes)).isInstanceOf(UnsupportedPictureException.class);
    }

    @Test
    void shouldRejectAnEmptyFile() {
        assertThatThrownBy(() -> PictureFormat.of(new byte[0])).isInstanceOf(UnsupportedPictureException.class);
    }
}
