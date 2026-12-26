package es.codeurjc.students.trainfyre.users.domain;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.time.Instant;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class LinkTokenTest {

    private static final String HASH = LinkToken.hashOf("secret-token");
    private static final Instant EXPIRES_AT = Instant.parse("2026-12-22T10:00:00Z");
    private static final LinkToken LINK_TOKEN = new LinkToken(HASH, EXPIRES_AT);

    @Test
    void shouldRejectNullValues() {
        assertThatThrownBy(() -> new LinkToken(null, EXPIRES_AT)).isInstanceOf(NullPointerException.class);
        assertThatThrownBy(() -> new LinkToken(HASH, null)).isInstanceOf(NullPointerException.class);
    }

    @ParameterizedTest(name = "hash ''{0}''")
    @ValueSource(strings = {"", "   "})
    void shouldRejectABlankHash(String hash) {
        assertThatThrownBy(() -> new LinkToken(hash, EXPIRES_AT)).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void shouldHashATokenWithSha256InLowerCaseHexadecimal() {
        assertThat(LinkToken.hashOf("abc"))
                .isEqualTo("ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad");
        assertThat(LinkToken.hashOf("abd")).isNotEqualTo(LinkToken.hashOf("abc"));
    }

    @Test
    void shouldRejectANullTokenToHash() {
        assertThatThrownBy(() -> LinkToken.hashOf(null)).isInstanceOf(NullPointerException.class);
    }

    @ParameterizedTest(name = "token ''{0}''")
    @ValueSource(strings = {"", "  "})
    void shouldRejectABlankTokenToHash(String token) {
        assertThatThrownBy(() -> LinkToken.hashOf(token)).isInstanceOf(IllegalArgumentException.class);
    }

    @ParameterizedTest(name = "at {0} expired={1}")
    @CsvSource({"2026-12-22T09:59:59Z, false", "2026-12-22T10:00:00Z, true", "2026-12-22T10:00:01Z, true"})
    void shouldExpireAtItsDeadline(String now, boolean expired) {
        assertThat(LINK_TOKEN.isExpiredAt(Instant.parse(now))).isEqualTo(expired);
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("attempts")
    void shouldBeOpenedOnlyByItsTokenBeforeItExpires(String scenario, String hash, String now, boolean opened) {
        assertThat(LINK_TOKEN.isOpenedBy(hash, Instant.parse(now))).isEqualTo(opened);
    }

    private static Stream<Arguments> attempts() {
        return Stream.of(
                Arguments.of("its token in time", HASH, "2026-12-22T09:59:59Z", true),
                Arguments.of("another token", LinkToken.hashOf("other-token"), "2026-12-22T09:00:00Z", false),
                Arguments.of("no token", null, "2026-12-22T09:00:00Z", false),
                Arguments.of("its token too late", HASH, "2026-12-22T10:00:00Z", false)
        );
    }
}
