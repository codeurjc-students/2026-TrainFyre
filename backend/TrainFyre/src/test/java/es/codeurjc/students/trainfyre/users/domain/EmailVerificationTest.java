package es.codeurjc.students.trainfyre.users.domain;

import es.codeurjc.students.trainfyre.common.domain.EmailAddress;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import java.time.Duration;
import java.time.Instant;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class EmailVerificationTest {

    private static final EmailAddress EMAIL = new EmailAddress("pablo@trainfyre.test");
    private static final EmailAddress NEW_EMAIL = new EmailAddress("new@trainfyre.test");
    private static final String HASH = LinkToken.hashOf("first-token");
    private static final String NEW_HASH = LinkToken.hashOf("second-token");
    private static final Instant REGISTERED_AT = Instant.parse("2026-12-21T10:00:00Z");
    private static final Instant DEADLINE = REGISTERED_AT.plus(Duration.ofHours(24));
    private static final Instant LATER = REGISTERED_AT.plus(Duration.ofHours(30));

    private static final EmailVerification NEW_ACCOUNT = EmailVerification.forNewAccount(EMAIL, HASH, REGISTERED_AT);
    private static final EmailVerification CONFIRMED = EmailVerification.confirmedSince(REGISTERED_AT);

    @Test
    void shouldGiveANewAccountTwentyFourHoursToConfirmItsAddress() {
        assertThat(NEW_ACCOUNT).isEqualTo(new EmailVerification(REGISTERED_AT, false,
                new EmailConfirmation(EMAIL, new LinkToken(HASH, DEADLINE))));
    }

    @Test
    void shouldLeaveNothingWaitingForAConfirmedAccount() {
        assertThat(CONFIRMED).isEqualTo(new EmailVerification(REGISTERED_AT, true, null));
    }

    @Test
    void shouldRejectANullRegistrationInstant() {
        assertThatThrownBy(() -> new EmailVerification(null, true, null)).isInstanceOf(NullPointerException.class);
    }

    @Test
    void shouldRejectAnAccountNotConfirmedWithNothingWaiting() {
        assertThatThrownBy(() -> new EmailVerification(REGISTERED_AT, false, null))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void shouldBeConfirmedWithItsTokenInTime() {
        assertThat(NEW_ACCOUNT.confirm(HASH, DEADLINE.minusSeconds(1))).isEqualTo(CONFIRMED);
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("invalidConfirmations")
    void shouldRejectAConfirmationThatIsNotWaitingWithThatTokenInTime(String scenario, EmailVerification verification,
                                                                    String tokenHash, Instant now) {
        assertThatThrownBy(() -> verification.confirm(tokenHash, now))
                .isInstanceOf(InvalidEmailConfirmationException.class);
    }

    private static Stream<Arguments> invalidConfirmations() {
        return Stream.of(
                Arguments.of("another token", NEW_ACCOUNT, NEW_HASH, REGISTERED_AT),
                Arguments.of("expired token", NEW_ACCOUNT, HASH, DEADLINE),
                Arguments.of("nothing waiting", CONFIRMED, HASH, REGISTERED_AT),
                Arguments.of("token replaced by a newer one", NEW_ACCOUNT.renew(NEW_HASH, REGISTERED_AT), HASH,
                        REGISTERED_AT)
        );
    }

    @Test
    void shouldGiveAChangeOfAConfirmedAccountItsOwnTwentyFourHours() {
        EmailVerification changing = CONFIRMED.requestChange(NEW_EMAIL, NEW_HASH, LATER);

        assertThat(changing).isEqualTo(new EmailVerification(REGISTERED_AT, true,
                new EmailConfirmation(NEW_EMAIL, new LinkToken(NEW_HASH, LATER.plus(Duration.ofHours(24))))));
    }

    @Test
    void shouldNotExtendTheDeadlineWhenAnAccountNotConfirmedChangesItsAddress() {
        EmailVerification changing = NEW_ACCOUNT.requestChange(NEW_EMAIL, NEW_HASH, REGISTERED_AT.plusSeconds(3600));

        assertThat(changing).isEqualTo(new EmailVerification(REGISTERED_AT, false,
                new EmailConfirmation(NEW_EMAIL, new LinkToken(NEW_HASH, DEADLINE))));
    }

    @Test
    void shouldReplaceTheTokenWithoutExtendingTheDeadlineWhenTheLinkIsSentAgain() {
        EmailVerification renewed = NEW_ACCOUNT.renew(NEW_HASH, REGISTERED_AT.plusSeconds(3600));

        assertThat(renewed).isEqualTo(new EmailVerification(REGISTERED_AT, false,
                new EmailConfirmation(EMAIL, new LinkToken(NEW_HASH, DEADLINE))));
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("invalidRenewals")
    void shouldRejectSendingTheLinkAgainWhenNothingWaitsInTime(String scenario, EmailVerification verification,
                                                               Instant now) {
        assertThatThrownBy(() -> verification.renew(NEW_HASH, now))
                .isInstanceOf(InvalidEmailConfirmationException.class);
    }

    private static Stream<Arguments> invalidRenewals() {
        return Stream.of(
                Arguments.of("nothing waiting", CONFIRMED, REGISTERED_AT),
                Arguments.of("expired", NEW_ACCOUNT, DEADLINE)
        );
    }

    @Test
    void shouldTellTheAddressAConfirmedAccountWaitsForUntilItExpires() {
        EmailVerification changing = CONFIRMED.requestChange(NEW_EMAIL, NEW_HASH, LATER);

        assertThat(changing.pendingChange(LATER)).contains(NEW_EMAIL);
        assertThat(changing.pendingChange(LATER.plus(Duration.ofHours(24)))).isEmpty();
    }

    @Test
    void shouldTellNoChangeWhenNothingWaitsOrTheAccountIsNotConfirmed() {
        assertThat(CONFIRMED.pendingChange(LATER)).isEmpty();
        assertThat(NEW_ACCOUNT.pendingChange(REGISTERED_AT)).isEmpty();
    }

    @Test
    void shouldRejectNullArguments() {
        assertThatThrownBy(() -> EmailVerification.forNewAccount(null, HASH, REGISTERED_AT))
                .isInstanceOf(NullPointerException.class);
        assertThatThrownBy(() -> CONFIRMED.requestChange(null, HASH, REGISTERED_AT))
                .isInstanceOf(NullPointerException.class);
        assertThatThrownBy(() -> NEW_ACCOUNT.confirm(HASH, null)).isInstanceOf(NullPointerException.class);
        assertThatThrownBy(() -> NEW_ACCOUNT.renew(HASH, null)).isInstanceOf(NullPointerException.class);
    }
}
