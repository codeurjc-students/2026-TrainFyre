package es.codeurjc.students.trainfyre.users.domain;

import es.codeurjc.students.trainfyre.common.domain.EmailAddress;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.time.Instant;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class EmailConfirmationTest {

    private static final EmailAddress EMAIL = new EmailAddress("pablo@trainfyre.test");
    private static final String HASH = EmailConfirmation.hashOf("secret-token");
    private static final Instant EXPIRES_AT = Instant.parse("2026-12-22T10:00:00Z");
    private static final EmailConfirmation CONFIRMATION = new EmailConfirmation(EMAIL, HASH, EXPIRES_AT);

    @ParameterizedTest(name = "{0} null")
    @MethodSource("nullValues")
    void shouldRejectNullValues(String value, EmailAddress email, String tokenHash, Instant expiresAt) {
        assertThatThrownBy(() -> new EmailConfirmation(email, tokenHash, expiresAt))
                .isInstanceOf(NullPointerException.class);
    }

    private static Stream<Arguments> nullValues() {
        return Stream.of(
                Arguments.of("email", null, HASH, EXPIRES_AT),
                Arguments.of("tokenHash", EMAIL, null, EXPIRES_AT),
                Arguments.of("expiresAt", EMAIL, HASH, null)
        );
    }

    @ParameterizedTest(name = "token hash ''{0}''")
    @ValueSource(strings = {"", "   "})
    void shouldRejectABlankTokenHash(String tokenHash) {
        assertThatThrownBy(() -> new EmailConfirmation(EMAIL, tokenHash, EXPIRES_AT))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void shouldHashATokenWithSha256InLowerCaseHexadecimal() {
        assertThat(EmailConfirmation.hashOf("abc"))
                .isEqualTo("ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad");
        assertThat(EmailConfirmation.hashOf("abd")).isNotEqualTo(EmailConfirmation.hashOf("abc"));
    }

    @Test
    void shouldRejectANullTokenToHash() {
        assertThatThrownBy(() -> EmailConfirmation.hashOf(null)).isInstanceOf(NullPointerException.class);
    }

    @ParameterizedTest(name = "token ''{0}''")
    @ValueSource(strings = {"", "  "})
    void shouldRejectABlankTokenToHash(String token) {
        assertThatThrownBy(() -> EmailConfirmation.hashOf(token)).isInstanceOf(IllegalArgumentException.class);
    }

    @ParameterizedTest(name = "at {0} expired={1}")
    @CsvSource({"2026-12-22T09:59:59Z, false", "2026-12-22T10:00:00Z, true", "2026-12-22T10:00:01Z, true"})
    void shouldExpireAtItsDeadline(String now, boolean expired) {
        assertThat(CONFIRMATION.isExpiredAt(Instant.parse(now))).isEqualTo(expired);
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("confirmationAttempts")
    void shouldBeConfirmedOnlyByItsTokenBeforeItExpires(String scenario, String tokenHash, String now,
                                                       boolean confirmed) {
        assertThat(CONFIRMATION.isConfirmedBy(tokenHash, Instant.parse(now))).isEqualTo(confirmed);
    }

    private static Stream<Arguments> confirmationAttempts() {
        return Stream.of(
                Arguments.of("its token in time", HASH, "2026-12-22T09:59:59Z", true),
                Arguments.of("another token", EmailConfirmation.hashOf("other-token"), "2026-12-22T09:00:00Z", false),
                Arguments.of("its token too late", HASH, "2026-12-22T10:00:00Z", false)
        );
    }

    @ParameterizedTest(name = "token hash {0}")
    @NullSource
    void shouldNotBeConfirmedByANullToken(String tokenHash) {
        assertThat(CONFIRMATION.isConfirmedBy(tokenHash, Instant.parse("2026-12-22T09:00:00Z"))).isFalse();
    }

    @Test
    void shouldKeepTheAddressAndTheDeadlineWhenTheTokenIsReplaced() {
        String newHash = EmailConfirmation.hashOf("new-token");

        assertThat(CONFIRMATION.withTokenHash(newHash)).isEqualTo(new EmailConfirmation(EMAIL, newHash, EXPIRES_AT));
    }
}
