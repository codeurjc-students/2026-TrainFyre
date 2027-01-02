package es.codeurjc.students.trainfyre.users.domain;

import es.codeurjc.students.trainfyre.common.domain.EmailAddress;
import es.codeurjc.students.trainfyre.security.domain.Role;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.MethodSource;

import java.time.Duration;
import java.time.Instant;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.LongStream;
import java.util.stream.Stream;
import java.util.Set;

import static es.codeurjc.students.trainfyre.users.AlertSubscriptionTestBuilder.anAlertSubscription;
import static es.codeurjc.students.trainfyre.users.UserFixtures.CONFIRMED;
import static es.codeurjc.students.trainfyre.users.UserFixtures.passwordOf;
import static org.junit.jupiter.api.Assertions.*;

class UserTest {

    private static final EmailAddress PABLO = new EmailAddress("pablo@trainfyre.test");

    @Test
    void shouldAddAlertSubscription() {
        var user = User.register(PABLO, "valid-password", TOKEN_HASH, NOW);
        var subscription = anAlertSubscription().build();

        user.addAlertSubscription(subscription);

        assertEquals(List.of(subscription), user.getAlertSubscriptions());
    }

    @Test
    void shouldRejectAnotherAlertWhenItHasTheMaximum() {
        User user = userWithAlerts(User.MAX_ALERT_SUBSCRIPTIONS);
        AlertSubscription another = anAlertSubscription().withLines(0L).build();

        assertThrows(IllegalArgumentException.class, () -> user.addAlertSubscription(another));

        assertEquals(User.MAX_ALERT_SUBSCRIPTIONS, user.getAlertSubscriptions().size());
    }

    @Test
    void shouldKeepTheAlertsOfAnAccountThatAlreadyHadMoreThanTheMaximum() {
        User user = userWithAlerts(User.MAX_ALERT_SUBSCRIPTIONS + 1);

        assertEquals(User.MAX_ALERT_SUBSCRIPTIONS + 1, user.getAlertSubscriptions().size());
    }

    @Test
    void shouldRejectAnAlertWithMoreLinesThanTheMaximum() {
        User user = userWithAlerts(0);
        AlertSubscription largest = anAlertSubscription().withLines(lines(AlertSubscription.MAX_LINES)).build();
        AlertSubscription tooLarge = anAlertSubscription().withLines(lines(AlertSubscription.MAX_LINES + 1)).build();

        user.addAlertSubscription(largest);
        assertThrows(IllegalArgumentException.class, () -> user.addAlertSubscription(tooLarge));

        assertEquals(List.of(largest), user.getAlertSubscriptions());
    }

    private static User userWithAlerts(int count) {
        List<AlertSubscription> alerts = Arrays.stream(lines(count)).map(line -> anAlertSubscription().withLines(line).build()).toList();

        return User.reconstitute(UUID.fromString("00000000-0000-0000-0000-000000000001"), 0L, PABLO, passwordOf("valid-password"),
                Set.of(Role.USER), alerts, CONFIRMED);
    }

    /** The lines from 1 to {@code count}. */
    private static Long[] lines(int count) {
        return LongStream.rangeClosed(1, count).boxed().toArray(Long[]::new);
    }

    @Test
    void shouldRejectNullSubscription() {
        var user = User.register(PABLO, "valid-password", TOKEN_HASH, NOW);

        assertThrows(
                NullPointerException.class,
                () -> user.addAlertSubscription(null)
        );

        assertTrue(user.getAlertSubscriptions().isEmpty());
    }

    @Test
    void changePasswordShouldThrowNullPointerExceptionWhenPasswordIsNull() {
        var user = User.register(PABLO, "valid-password", TOKEN_HASH, NOW);

        assertThrows(
                NullPointerException.class,
                () -> user.changePassword(null, LATER)
        );
    }

    @Test
    void changePasswordShouldUpdatePassword() {
        var user = User.register(PABLO, "valid-password", TOKEN_HASH, NOW);

        user.changePassword("new-password", LATER);

        assertEquals(Password.chosenAt(LATER, "new-password"), user.getPassword());
    }

    @Test
    void deleteAlertSubscriptionShouldThrowNullPointerExceptionWhenSubscriptionIsNull() {
        var user = User.register(PABLO, "valid-password", TOKEN_HASH, NOW);

        assertThrows(
                NullPointerException.class,
                () -> user.deleteAlertSubscription(null)
        );
    }

    @Test
    void deleteAlertSubscriptionShouldRemoveSubscription() {
        var user = User.register(PABLO, "valid-password", TOKEN_HASH, NOW);
        var subscription = anAlertSubscription().build();
        user.addAlertSubscription(subscription);

        user.deleteAlertSubscription(subscription);

        assertTrue(user.getAlertSubscriptions().isEmpty());
    }

    @Test
    void deleteAlertSubscriptionShouldThrowIllegalArgumentExceptionWhenSubscriptionDoesNotExist() {
        var user = User.register(PABLO, "valid-password", TOKEN_HASH, NOW);
        var subscription = anAlertSubscription().build();

        assertThrows(
                IllegalArgumentException.class,
                () -> user.deleteAlertSubscription(subscription)
        );
    }

    @Test
    void addAlertSubscriptionShouldThrowIllegalArgumentExceptionWhenSubscriptionAlreadyExists() {
        var user = User.register(PABLO, "valid-password", TOKEN_HASH, NOW);
        var subscription = anAlertSubscription().build();
        var duplicate = anAlertSubscription().build();
        user.addAlertSubscription(subscription);

        assertThrows(
                IllegalArgumentException.class,
                () -> user.addAlertSubscription(duplicate)
        );

        assertEquals(List.of(subscription), user.getAlertSubscriptions());
    }

    @ParameterizedTest(name = "[{index}] {0}")
    @MethodSource("nullReconstitutionArguments")
    void reconstituteShouldThrowNullPointerExceptionWhenArgumentIsNull(
            String scenario,
            UUID id,
            EmailAddress email,
            String password,
            List<AlertSubscription> alertSubscriptions
    ) {
        assertThrows(
                NullPointerException.class,
                () -> User.reconstitute(id,0L, email, passwordOf(password), Set.of(Role.USER), alertSubscriptions, CONFIRMED)
        );
    }

    private static Stream<Arguments> nullReconstitutionArguments() {
        var id = UUID.fromString("00000000-0000-0000-0000-000000000001");
        List<AlertSubscription> subscriptions = List.of();

        return Stream.of(
                Arguments.of("id null", null, PABLO, "valid-password", subscriptions),
                Arguments.of("email null", id, null, "valid-password", subscriptions),
                Arguments.of("password null", id, PABLO, null, subscriptions),
                Arguments.of("alertSubscriptions null", id, PABLO, "valid-password", null)
        );
    }

    @Test
    void reconstituteShouldRestoreUserState() {
        var id = UUID.fromString("00000000-0000-0000-0000-000000000001");
        var email = PABLO;
        var password = "valid-password";
        var subscription = anAlertSubscription().build();
        var subscriptions = List.of(subscription);

        var user = User.reconstitute(id,0L, email, passwordOf(password), Set.of(Role.USER), subscriptions, CONFIRMED);

        assertNotNull(user);
        assertEquals(id, user.getId());
        assertEquals(email, user.getEmail());
        assertEquals(password, user.getPassword().hash());
        assertEquals(subscriptions, user.getAlertSubscriptions());
    }

    @ParameterizedTest(name = "[{index}] {0}")
    @org.junit.jupiter.params.provider.ValueSource(strings = {
            "original list changes do not affect user",
            "returned list cannot be modified",
            "immutable input still allows aggregate operations"
    })
    void shouldProtectSubscriptionsFromExternalMutation(String scenario) {
        var subscription = anAlertSubscription().build();
        List<AlertSubscription> subscriptions =
                scenario.equals("immutable input still allows aggregate operations")
                        ? List.of(subscription)
                        : new java.util.ArrayList<>(List.of(subscription));

        var user = User.reconstitute(
                UUID.fromString("00000000-0000-0000-0000-000000000001"),
                0L,
                PABLO,
                passwordOf("valid-password"),
                Set.of(Role.USER),
                subscriptions,
                CONFIRMED
        );

        switch (scenario) {
            case "original list changes do not affect user" -> {
                subscriptions.clear();

                assertEquals(List.of(subscription), user.getAlertSubscriptions());

                user.deleteAlertSubscription(subscription);

                assertTrue(subscriptions.isEmpty());

                user.addAlertSubscription(subscription);

                assertTrue(subscriptions.isEmpty());
                assertEquals(List.of(subscription), user.getAlertSubscriptions());
            }
            case "returned list cannot be modified" -> {
                var exposedSubscriptions = user.getAlertSubscriptions();

                assertAll(
                        () -> assertThrows(
                                UnsupportedOperationException.class,
                                () -> exposedSubscriptions.add(subscription)
                        ),
                        () -> assertThrows(
                                UnsupportedOperationException.class,
                                () -> exposedSubscriptions.remove(0)
                        ),
                        () -> assertThrows(
                                UnsupportedOperationException.class,
                                () -> exposedSubscriptions.set(0, subscription)
                        ),
                        () -> assertThrows(
                                UnsupportedOperationException.class,
                                exposedSubscriptions::clear
                        )
                );

                assertEquals(List.of(subscription), user.getAlertSubscriptions());
            }
            case "immutable input still allows aggregate operations" -> {
                user.deleteAlertSubscription(subscription);

                assertTrue(user.getAlertSubscriptions().isEmpty());

                user.addAlertSubscription(subscription);

                assertEquals(List.of(subscription), user.getAlertSubscriptions());
                assertEquals(List.of(subscription), subscriptions);
            }
            default -> fail("Unexpected scenario: " + scenario);
        }
    }

    private static final EmailAddress NEW_EMAIL = new EmailAddress("new@trainfyre.test");
    private static final String TOKEN_HASH = LinkToken.hashOf("first-token");
    private static final String NEW_TOKEN_HASH = LinkToken.hashOf("second-token");
    private static final Instant NOW = Instant.parse("2026-12-21T10:00:00Z");

    @Test
    void registerShouldCreateAUserAccountWaitingForItsAddressToBeConfirmed() {
        var user = User.register(PABLO, "password-hash", TOKEN_HASH, NOW);

        assertAll(
                () -> assertNotNull(user.getId()),
                () -> assertNull(user.getVersion()),
                () -> assertEquals(PABLO, user.getEmail()),
                () -> assertEquals(Password.chosenAt(NOW, "password-hash"), user.getPassword()),
                () -> assertEquals(Set.of(Role.USER), user.getRoles()),
                () -> assertTrue(user.getAlertSubscriptions().isEmpty()),
                () -> assertEquals(EmailVerification.forNewAccount(PABLO, TOKEN_HASH, NOW), user.getVerification()),
                () -> assertFalse(user.canReceiveAlerts())
        );
    }

    @ParameterizedTest(name = "[{index}] {0}")
    @MethodSource("nullRegistrations")
    void registerShouldRejectNullArguments(String scenario, EmailAddress email, String password, String tokenHash,
                                           Instant now) {
        assertThrows(NullPointerException.class, () -> User.register(email, password, tokenHash, now));
    }

    private static Stream<Arguments> nullRegistrations() {
        return Stream.of(
                Arguments.of("email null", null, "password-hash", TOKEN_HASH, NOW),
                Arguments.of("password null", PABLO, null, TOKEN_HASH, NOW),
                Arguments.of("token hash null", PABLO, "password-hash", null, NOW),
                Arguments.of("now null", PABLO, "password-hash", TOKEN_HASH, null)
        );
    }

    @Test
    void reconstituteShouldRejectANullVerification() {
        var id = UUID.randomUUID();
        var roles = Set.of(Role.USER);
        List<AlertSubscription> subscriptions = List.of();

        assertThrows(NullPointerException.class,
                () -> User.reconstitute(id, 0L, PABLO, passwordOf("password-hash"), roles, subscriptions, null));
    }

    @Test
    void confirmEmailShouldLetANewAccountReceiveAlerts() {
        var user = User.register(PABLO, "password-hash", TOKEN_HASH, NOW);

        user.confirmEmail(TOKEN_HASH, NOW.plusSeconds(60));

        assertEquals(PABLO, user.getEmail());
        assertTrue(user.canReceiveAlerts());
        assertEquals(EmailVerification.confirmedSince(NOW), user.getVerification());
    }

    @Test
    void confirmEmailShouldRejectAnotherTokenAndKeepTheAccountAsItWas() {
        var user = User.register(PABLO, "password-hash", TOKEN_HASH, NOW);
        var before = user.getVerification();

        assertThrows(InvalidEmailConfirmationException.class, () -> user.confirmEmail(NEW_TOKEN_HASH, NOW));
        assertEquals(before, user.getVerification());
        assertFalse(user.canReceiveAlerts());
    }

    @Test
    void requestEmailChangeShouldKeepTheAddressOfAConfirmedAccountUntilTheNewOneIsConfirmed() {
        var user = confirmedUser();

        user.requestEmailChange(NEW_EMAIL, NEW_TOKEN_HASH, NOW);

        assertEquals(PABLO, user.getEmail());
        assertTrue(user.canReceiveAlerts());
        assertEquals(Optional.of(NEW_EMAIL), user.getVerification().pendingChange(NOW));

        user.confirmEmail(NEW_TOKEN_HASH, NOW.plusSeconds(60));

        assertEquals(NEW_EMAIL, user.getEmail());
        assertTrue(user.canReceiveAlerts());
        assertEquals(Optional.empty(), user.getVerification().pendingChange(NOW));
    }

    @Test
    void requestEmailChangeShouldGiveAnAccountNotConfirmedTheNewAddressAtOnce() {
        var user = User.register(PABLO, "password-hash", TOKEN_HASH, NOW);

        user.requestEmailChange(NEW_EMAIL, NEW_TOKEN_HASH, NOW.plusSeconds(60));

        assertEquals(NEW_EMAIL, user.getEmail());
        assertFalse(user.canReceiveAlerts());
        assertThrows(InvalidEmailConfirmationException.class, () -> user.confirmEmail(TOKEN_HASH, NOW));
    }

    @Test
    void requestEmailChangeShouldRejectTheAddressTheAccountAlreadyHas() {
        var user = confirmedUser();

        assertThrows(IllegalArgumentException.class, () -> user.requestEmailChange(PABLO, NEW_TOKEN_HASH, NOW));
    }

    @Test
    void requestEmailChangeShouldRejectNullArguments() {
        var user = confirmedUser();

        assertThrows(NullPointerException.class, () -> user.requestEmailChange(null, NEW_TOKEN_HASH, NOW));
        assertThrows(NullPointerException.class, () -> user.requestEmailChange(NEW_EMAIL, null, NOW));
        assertThrows(NullPointerException.class, () -> user.requestEmailChange(NEW_EMAIL, NEW_TOKEN_HASH, null));
    }

    @Test
    void renewEmailConfirmationShouldReplaceTheTokenAndTellWhereToSendIt() {
        var user = confirmedUser();
        user.requestEmailChange(NEW_EMAIL, TOKEN_HASH, NOW);

        assertEquals(NEW_EMAIL, user.renewEmailConfirmation(NEW_TOKEN_HASH, NOW.plusSeconds(60)));
        assertThrows(InvalidEmailConfirmationException.class, () -> user.confirmEmail(TOKEN_HASH, NOW));

        user.confirmEmail(NEW_TOKEN_HASH, NOW.plusSeconds(120));
        assertEquals(NEW_EMAIL, user.getEmail());
    }

    @Test
    void renewEmailConfirmationShouldRejectAnAccountWithNothingWaiting() {
        var user = confirmedUser();

        assertThrows(InvalidEmailConfirmationException.class, () -> user.renewEmailConfirmation(NEW_TOKEN_HASH, NOW));
    }

    private static User confirmedUser() {
        return User.reconstitute(UUID.randomUUID(), 0L, PABLO, passwordOf("password-hash"), Set.of(Role.USER),
                List.of(), EmailVerification.confirmedSince(NOW.minusSeconds(86_400)));
    }

    private static final Instant LATER = NOW.plusSeconds(3600);

    @ParameterizedTest(name = "[{index}] {0}")
    @CsvSource({
            "just signed in,                                       2026-12-21T10:00:00Z, 2026-12-21T10:00:00Z, true",
            "just before the 12 hours,                             2026-12-21T10:00:00Z, 2026-12-21T21:59:59Z, true",
            "12 hours after signing in,                            2026-12-21T10:00:00Z, 2026-12-21T22:00:00Z, false",
            "signed in before the password changed,                2026-12-21T09:59:59Z, 2026-12-21T10:05:00Z, false",
            "signed in after the password changed,                 2026-12-21T10:00:01Z, 2026-12-21T10:05:00Z, true"
    })
    void shouldRenewASessionFor12HoursUnlessThePasswordChangedSinceItSignedIn(String scenario, Instant signedInAt, Instant now,
                                                                             boolean renewable) {
        var user = accountWithThePasswordChangedAt(NOW);

        assertEquals(renewable, user.canRenewSession(signedInAt, now));
    }

    /** The token of a session only knows the second it signed in. */
    @Test
    void shouldRenewASessionThatSignedInTheSameSecondThePasswordChanged() {
        var user = accountWithThePasswordChangedAt(NOW.plusMillis(700));

        assertTrue(user.canRenewSession(NOW, LATER));
    }

    @Test
    void shouldRejectNullInstantsWhenAskedToRenewASession() {
        var user = accountWithThePasswordChangedAt(NOW);

        assertAll(
                () -> assertThrows(NullPointerException.class, () -> user.canRenewSession(null, NOW)),
                () -> assertThrows(NullPointerException.class, () -> user.canRenewSession(NOW, null))
        );
    }

    private static User accountWithThePasswordChangedAt(Instant changedAt) {
        var user = User.register(PABLO, "password-hash", TOKEN_HASH, NOW.minus(Duration.ofDays(1)));
        user.changePassword("new-password", changedAt);
        return user;
    }

    @Test
    void shouldChangeAForgottenPasswordWithTheTokenOfTheLinkOnlyOnce() {
        var user = accountRecoveringItsPassword(TOKEN_HASH);

        user.recoverPassword(TOKEN_HASH, "new-hash", LAST_SECOND);

        assertEquals(Password.chosenAt(LAST_SECOND, "new-hash"), user.getPassword());
        assertThrows(InvalidPasswordRecoveryException.class, () -> user.recoverPassword(TOKEN_HASH, "other-hash", LAST_SECOND));
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("invalidRecoveries")
    void shouldNotChangeThePasswordWithATokenThatIsNotTheLastOneOrHasExpired(String scenario, String tokenHash, Instant now) {
        var user = accountRecoveringItsPassword(TOKEN_HASH);
        user.requestPasswordRecovery(NEW_TOKEN_HASH, NOW);

        assertThrows(InvalidPasswordRecoveryException.class, () -> user.recoverPassword(tokenHash, "new-hash", now));
        assertEquals("password-hash", user.getPassword().hash());
    }

    private static Stream<Arguments> invalidRecoveries() {
        return Stream.of(
                Arguments.of("the token of an earlier link", TOKEN_HASH, NOW),
                Arguments.of("a token never sent", LinkToken.hashOf("invented"), NOW),
                Arguments.of("30 minutes later", NEW_TOKEN_HASH, NOW.plus(Duration.ofMinutes(30)))
        );
    }

    @Test
    void shouldRecoverThePasswordUntilTheLastSecondOfTheLink() {
        var user = accountRecoveringItsPassword(TOKEN_HASH);

        user.recoverPassword(TOKEN_HASH, "new-hash", LAST_SECOND);

        assertEquals("new-hash", user.getPassword().hash());
    }

    @Test
    void shouldNotRecoverThePasswordOfAnAccountThatDidNotAskForIt() {
        var user = accountWithThePasswordChangedAt(NOW);

        assertThrows(InvalidPasswordRecoveryException.class, () -> user.recoverPassword(TOKEN_HASH, "new-hash", NOW));
    }

    @Test
    void shouldForgetTheRecoveryLinkWhenThePasswordChangesInAnotherWay() {
        var user = accountRecoveringItsPassword(TOKEN_HASH);

        user.changePassword("new-hash", NOW);

        assertThrows(InvalidPasswordRecoveryException.class, () -> user.recoverPassword(TOKEN_HASH, "other-hash", NOW));
    }

    /** The link arrived at the address of the account, so whoever uses it can read that address. */
    @Test
    void shouldConfirmTheAddressOfTheAccountThatRecoversItsPassword() {
        var user = User.register(PABLO, "password-hash", NEW_TOKEN_HASH, NOW);
        user.requestPasswordRecovery(TOKEN_HASH, NOW);

        user.recoverPassword(TOKEN_HASH, "new-hash", LAST_SECOND);

        assertTrue(user.canReceiveAlerts());
        assertEquals(EmailVerification.confirmedSince(NOW), user.getVerification());
    }

    /** It may have been asked by whoever knew the earlier password. */
    @Test
    void shouldForgetTheChangeOfAddressThatWaitedWhenThePasswordChanges() {
        var user = User.reconstitute(UUID.randomUUID(), 0L, PABLO, passwordOf("password-hash"), Set.of(Role.USER), List.of(), CONFIRMED);
        user.requestEmailChange(NEW_EMAIL, NEW_TOKEN_HASH, NOW);

        user.changePassword("new-hash", LATER);

        assertEquals(PABLO, user.getEmail());
        assertEquals(CONFIRMED, user.getVerification());
    }

    /** It waits for its own address, and without it the account could never be confirmed. */
    @Test
    void shouldGoOnWaitingForTheAddressOfANewAccountWhenThePasswordChanges() {
        var user = User.register(PABLO, "password-hash", TOKEN_HASH, NOW);
        var waiting = user.getVerification();

        user.changePassword("new-hash", LATER);

        assertEquals(waiting, user.getVerification());
    }

    /** It may have been asked by whoever took the account over. */
    @Test
    void shouldForgetTheChangeOfAddressThatWaitedWhenThePasswordIsRecovered() {
        var user = accountRecoveringItsPassword(TOKEN_HASH);
        user.requestEmailChange(NEW_EMAIL, NEW_TOKEN_HASH, NOW);

        user.recoverPassword(TOKEN_HASH, "new-hash", LAST_SECOND);

        assertEquals(PABLO, user.getEmail());
        assertEquals(CONFIRMED, user.getVerification());
    }

    private static final Instant LAST_SECOND = NOW.plus(Duration.ofMinutes(30)).minusSeconds(1);

    private static User accountRecoveringItsPassword(String tokenHash) {
        var user = User.reconstitute(UUID.randomUUID(), 0L, PABLO, passwordOf("password-hash"), Set.of(Role.USER), List.of(),
                CONFIRMED);
        user.requestPasswordRecovery(tokenHash, NOW);
        return user;
    }
}
