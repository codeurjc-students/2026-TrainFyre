package es.codeurjc.students.trainfyre.users.application.service;

import es.codeurjc.students.trainfyre.common.domain.EmailAddress;
import es.codeurjc.students.trainfyre.security.domain.AttemptLimit;
import es.codeurjc.students.trainfyre.security.domain.AttemptLimiter;
import es.codeurjc.students.trainfyre.security.domain.ClientAddress;
import es.codeurjc.students.trainfyre.security.domain.TooManyAttemptsException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import java.time.Duration;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.function.BiConsumer;
import java.util.stream.Stream;

import static es.codeurjc.students.trainfyre.users.UserFixtures.CLIENT;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

class AccountAttemptLimitsTest {

    private static final EmailAddress PABLO = new EmailAddress("pablo@trainfyre.test");
    private static final UUID ACCOUNT = UUID.fromString("00000000-0000-0000-0000-000000000001");
    private static final ClientAddress ANOTHER_CLIENT = ClientAddress.of("203.0.113.8");
    private static final ClientAddress INTERNAL_CLIENT = ClientAddress.of("172.18.0.1");
    private static final Duration QUARTER_OF_AN_HOUR = Duration.ofMinutes(15);
    private static final Duration HOUR = Duration.ofHours(1);
    private static final Duration DAY = Duration.ofDays(1);

    private final AttemptLimiter limiter = new CountingLimiter();
    private final AccountAttemptLimits limits = new AccountAttemptLimits(limiter, 100);

    @ParameterizedTest(name = "{0}: {1} in {2}")
    @MethodSource("limitsOfEachOperation")
    void shouldAcceptEachOperationUpToItsLimit(String name, int accepted, Duration period, BiConsumer<AccountAttemptLimits, Integer> operation) {
        for (int time = 0; time < accepted; time++) operation.accept(limits, time);

        assertThatExceptionOfType(TooManyAttemptsException.class).isThrownBy(() -> operation.accept(limits, accepted))
                .satisfies(tooMany -> assertThat(tooMany.getRetryAfter()).isEqualTo(period));
    }

    private static Stream<Arguments> limitsOfEachOperation() {
        return Stream.of(
                limit("sign-ins to an account", 10, QUARTER_OF_AN_HOUR, (limits, time) -> limits.countFailedSignIn(PABLO, CLIENT)),
                limit("sign-ins to any account", 100, QUARTER_OF_AN_HOUR, (limits, time) -> limits.countFailedSignIn(address(time), CLIENT)),
                limit("sign-ins to an account, also the correct ones", 30, QUARTER_OF_AN_HOUR, (limits, time) -> limits.countSignIn(PABLO, CLIENT)),
                limit("emails of the accounts", 100, DAY, (limits, time) -> limits.countAccountEmail()),
                limit("links to confirm any address", 100, DAY, (limits, time) -> limits.countConfirmationTo(address(time))),
                limit("current passwords", 10, QUARTER_OF_AN_HOUR, (limits, time) -> limits.countWrongPassword(ACCOUNT)),
                limit("emails asked from a connection", 50, HOUR, (limits, time) -> limits.countEmailRequest(CLIENT)),
                limit("links to confirm an address", 3, HOUR, (limits, time) -> limits.countConfirmationTo(PABLO)),
                limit("links to recover an account", 3, HOUR, (limits, time) -> limits.countRecoveryOf(PABLO))
        );
    }

    @Test
    void shouldNotLetSignInOnceTheFailuresAreUsedUp() {
        for (int time = 0; time < 10; time++) {
            assertThatCode(() -> limits.assertCanSignIn(PABLO, CLIENT)).doesNotThrowAnyException();
            limits.countFailedSignIn(PABLO, CLIENT);
        }

        assertThatExceptionOfType(TooManyAttemptsException.class).isThrownBy(() -> limits.assertCanSignIn(PABLO, CLIENT));
    }

    @Test
    void shouldNotLetSignInToAnyAccountOnceTheConnectionHasUsedUpItsFailures() {
        for (int time = 0; time < 100; time++) limits.countFailedSignIn(address(time), CLIENT);

        assertThatExceptionOfType(TooManyAttemptsException.class).isThrownBy(() -> limits.assertCanSignIn(PABLO, CLIENT));
    }

    /** Otherwise anyone could lock the owner of an account out by failing on purpose. */
    @Test
    void shouldStillLetTheOwnerSignInFromAnotherConnection() {
        for (int time = 0; time < 10; time++) limits.countFailedSignIn(PABLO, CLIENT);

        assertThatCode(() -> limits.assertCanSignIn(PABLO, ANOTHER_CLIENT)).doesNotThrowAnyException();
    }

    @Test
    void shouldNotCheckTheCurrentPasswordOnceTheWrongOnesAreUsedUp() {
        for (int time = 0; time < 10; time++) {
            assertThatCode(() -> limits.assertCanCheckPassword(ACCOUNT)).doesNotThrowAnyException();
            limits.countWrongPassword(ACCOUNT);
        }

        assertThatExceptionOfType(TooManyAttemptsException.class).isThrownBy(() -> limits.assertCanCheckPassword(ACCOUNT));
    }

    /** It is told before looking for the account, and so to everybody: otherwise it would tell which addresses have one. */
    @Test
    void shouldNotAcceptRequestsOfEmailsOnceTheOnesOfTheDayAreUsedUp() {
        for (int time = 0; time < 100; time++) {
            assertThatCode(() -> limits.countEmailRequest(INTERNAL_CLIENT)).doesNotThrowAnyException();
            limits.countAccountEmail();
        }

        assertThatExceptionOfType(TooManyAttemptsException.class).isThrownBy(() -> limits.countEmailRequest(INTERNAL_CLIENT));
        assertThatExceptionOfType(TooManyAttemptsException.class).isThrownBy(() -> limits.countEmailRequest(ANOTHER_CLIENT));
    }

    @Test
    void shouldStillLetTheOwnerSignInFromAnotherConnectionOnceTheSignInsOfOneAreUsedUp() {
        for (int time = 0; time < 30; time++) limits.countSignIn(PABLO, CLIENT);

        assertThatCode(() -> limits.countSignIn(PABLO, ANOTHER_CLIENT)).doesNotThrowAnyException();
    }

    /** Behind an internal address there can be any number of people: one of them would close the door to the rest. */
    @Test
    void shouldNotLimitAConnectionThatCannotBeToldFromOthers() {
        for (int time = 0; time < 120; time++) {
            limits.countFailedSignIn(address(time), INTERNAL_CLIENT);
            limits.countSignIn(PABLO, INTERNAL_CLIENT);
            limits.countEmailRequest(INTERNAL_CLIENT);
        }

        assertThatCode(() -> limits.assertCanSignIn(PABLO, INTERNAL_CLIENT)).doesNotThrowAnyException();
    }

    private static Arguments limit(String name, int accepted, Duration period, BiConsumer<AccountAttemptLimits, Integer> operation) {
        return Arguments.of(name, accepted, period, operation);
    }

    private static EmailAddress address(int number) {
        return new EmailAddress("user" + number + "@trainfyre.test");
    }

    /** Counts without forgetting, and says that the whole period is left. */
    private static class CountingLimiter implements AttemptLimiter {

        private final Map<String, Integer> counted = new HashMap<>();

        @Override
        public void assertAllowed(AttemptLimit limit, String subject) {
            if (counted.getOrDefault(limit.name() + subject, 0) >= limit.maxAttempts()) throw new TooManyAttemptsException(limit.period());
        }

        @Override
        public void count(AttemptLimit limit, String subject) {
            assertAllowed(limit, subject);
            counted.merge(limit.name() + subject, 1, Integer::sum);
        }
    }
}
