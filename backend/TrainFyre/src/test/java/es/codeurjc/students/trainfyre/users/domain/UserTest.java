package es.codeurjc.students.trainfyre.users.domain;

import es.codeurjc.students.trainfyre.common.domain.EmailAddress;
import es.codeurjc.students.trainfyre.security.domain.Role;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Stream;
import java.util.Set;

import static es.codeurjc.students.trainfyre.users.AlertSubscriptionTestBuilder.anAlertSubscription;
import static es.codeurjc.students.trainfyre.users.UserFixtures.CONFIRMED;
import static org.junit.jupiter.api.Assertions.*;

class UserTest {

    private static final EmailAddress PABLO = new EmailAddress("pablo@trainfyre.test");

    @ParameterizedTest(name = "[{index}] {0}")
    @MethodSource("nullCredentials")
    void createUserShouldThrowNullPointerExceptionWhenCredentialsAreNull(
            String scenario,
            EmailAddress email,
            String password
    ) {
        assertThrows(NullPointerException.class, () -> User.createUser(email, password));
    }

    private static Stream<Arguments> nullCredentials() {
        return Stream.of(
                Arguments.of("email null", null, "valid-password"),
                Arguments.of("password null", PABLO, null),
                Arguments.of("ambos null", null, null)
        );
    }

    @Test
    void shouldAddAlertSubscription() {
        var user = User.createUser(PABLO, "valid-password");
        var subscription = anAlertSubscription().build();

        user.addAlertSubscription(subscription);

        assertEquals(List.of(subscription), user.getAlertSubscriptions());
    }

    @Test
    void shouldRejectNullSubscription() {
        var user = User.createUser(PABLO, "valid-password");

        assertThrows(
                NullPointerException.class,
                () -> user.addAlertSubscription(null)
        );

        assertTrue(user.getAlertSubscriptions().isEmpty());
    }

    @Test
    void changeEmailShouldThrowNullPointerExceptionWhenEmailIsNull() {
        var user = User.createUser(PABLO, "valid-password");

        assertThrows(
                NullPointerException.class,
                () -> user.changeEmail(null)
        );
    }

    @Test
    void changeEmailShouldUpdateEmail() {
        var user = User.createUser(PABLO, "valid-password");

        user.changeEmail(new EmailAddress("nuevo@trainfyre.test"));

        assertEquals(new EmailAddress("nuevo@trainfyre.test"), user.getEmail());
    }

    @Test
    void changePasswordShouldThrowNullPointerExceptionWhenPasswordIsNull() {
        var user = User.createUser(PABLO, "valid-password");

        assertThrows(
                NullPointerException.class,
                () -> user.changePassword(null)
        );
    }

    @Test
    void changePasswordShouldUpdatePassword() {
        var user = User.createUser(PABLO, "valid-password");

        user.changePassword("new-password");

        assertEquals("new-password", user.getPassword());
    }

    @Test
    void deleteAlertSubscriptionShouldThrowNullPointerExceptionWhenSubscriptionIsNull() {
        var user = User.createUser(PABLO, "valid-password");

        assertThrows(
                NullPointerException.class,
                () -> user.deleteAlertSubscription(null)
        );
    }

    @Test
    void deleteAlertSubscriptionShouldRemoveSubscription() {
        var user = User.createUser(PABLO, "valid-password");
        var subscription = anAlertSubscription().build();
        user.addAlertSubscription(subscription);

        user.deleteAlertSubscription(subscription);

        assertTrue(user.getAlertSubscriptions().isEmpty());
    }

    @Test
    void deleteAlertSubscriptionShouldThrowIllegalArgumentExceptionWhenSubscriptionDoesNotExist() {
        var user = User.createUser(PABLO, "valid-password");
        var subscription = anAlertSubscription().build();

        assertThrows(
                IllegalArgumentException.class,
                () -> user.deleteAlertSubscription(subscription)
        );
    }

    @Test
    void addAlertSubscriptionShouldThrowIllegalArgumentExceptionWhenSubscriptionAlreadyExists() {
        var user = User.createUser(PABLO, "valid-password");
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
                () -> User.reconstitute(id,0L, email, password, Set.of(Role.USER), alertSubscriptions, CONFIRMED)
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

        var user = User.reconstitute(id,0L, email, password, Set.of(Role.USER), subscriptions, CONFIRMED);

        assertNotNull(user);
        assertEquals(id, user.getId());
        assertEquals(email, user.getEmail());
        assertEquals(password, user.getPassword());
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
                "valid-password",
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
    private static final String TOKEN_HASH = EmailConfirmation.hashOf("first-token");
    private static final String NEW_TOKEN_HASH = EmailConfirmation.hashOf("second-token");
    private static final Instant NOW = Instant.parse("2026-12-21T10:00:00Z");

    @Test
    void registerShouldCreateAUserAccountWaitingForItsAddressToBeConfirmed() {
        var user = User.register(PABLO, "password-hash", TOKEN_HASH, NOW);

        assertAll(
                () -> assertNotNull(user.getId()),
                () -> assertNull(user.getVersion()),
                () -> assertEquals(PABLO, user.getEmail()),
                () -> assertEquals("password-hash", user.getPassword()),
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
                () -> User.reconstitute(id, 0L, PABLO, "password-hash", roles, subscriptions, null));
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
        return User.reconstitute(UUID.randomUUID(), 0L, PABLO, "password-hash", Set.of(Role.USER),
                List.of(), EmailVerification.confirmedSince(NOW.minusSeconds(86_400)));
    }
}
