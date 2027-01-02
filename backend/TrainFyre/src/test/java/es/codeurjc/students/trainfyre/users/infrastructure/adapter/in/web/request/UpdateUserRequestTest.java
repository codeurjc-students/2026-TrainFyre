package es.codeurjc.students.trainfyre.users.infrastructure.adapter.in.web.request;

import es.codeurjc.students.trainfyre.common.domain.EmailAddress;
import es.codeurjc.students.trainfyre.security.domain.AuthenticatedUser;
import es.codeurjc.students.trainfyre.security.domain.Role;
import es.codeurjc.students.trainfyre.users.application.port.in.command.UpdateUserCommand;
import es.codeurjc.students.trainfyre.users.domain.AlertSubscription;
import es.codeurjc.students.trainfyre.users.domain.User;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import java.time.DayOfWeek;
import java.util.Collections;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Stream;

import static es.codeurjc.students.trainfyre.users.UserFixtures.CLIENT;
import static es.codeurjc.students.trainfyre.users.UserFixtures.CURRENT_PASSWORD;
import static es.codeurjc.students.trainfyre.common.RequestValidation.violatedPaths;
import static es.codeurjc.students.trainfyre.users.AlertSubscriptionTestBuilder.anAlertSubscription;
import static es.codeurjc.students.trainfyre.users.infrastructure.adapter.in.web.request.UserConstraints.EMAIL_MAX_LENGTH;
import static es.codeurjc.students.trainfyre.users.infrastructure.adapter.in.web.request.UserConstraints.PASSWORD_MAX_LENGTH;
import static es.codeurjc.students.trainfyre.users.infrastructure.adapter.in.web.request.UserConstraints.PASSWORD_MIN_LENGTH;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class UpdateUserRequestTest {

    private static final UUID ID = UUID.fromString("123e4567-e89b-12d3-a456-426614174000");
    private static final AuthenticatedUser REQUESTER = new AuthenticatedUser(ID, Set.of(Role.USER));
    private static final String EMAIL = "new@trainfyre.test";
    private static final String PASSWORD = "a-long-enough-password";
    private static final AlertSubscription DOMAIN_SUBSCRIPTION = anAlertSubscription().build();
    private static final AlertSubscriptionRequest SUBSCRIPTION = new AlertSubscriptionRequest(
            DOMAIN_SUBSCRIPTION.lines(), DOMAIN_SUBSCRIPTION.startTime(), DOMAIN_SUBSCRIPTION.endTime(),
            DOMAIN_SUBSCRIPTION.zone(), Set.of(DayOfWeek.MONDAY), DOMAIN_SUBSCRIPTION.expiration());
    private static final String PRINTED_WITHOUT_SUBSCRIPTIONS =
            ", alertSubscriptionListToAdd=null, alertSubscriptionListToDelete=null]";

    @ParameterizedTest(name = "{0}")
    @MethodSource("requestsWithAModification")
    void shouldAcceptRequestWithAtLeastOneModification(String scenario, UpdateUserRequest request) {
        assertThat(violatedPaths(request)).isEmpty();
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("requestsWithoutModifications")
    void shouldRejectRequestWithoutModifications(String scenario, UpdateUserRequest request) {
        assertThat(violatedPaths(request)).containsExactly("modifying");
    }

    @Test
    void shouldRejectEmailLongerThanTheMaximum() {
        assertThat(violatedPaths(new UpdateUserRequest("a".repeat(EMAIL_MAX_LENGTH + 1), null, CURRENT_PASSWORD, null, null)))
                .containsExactly("email");
    }

    @Test
    void shouldRejectAMalformedEmailWhenBuildingTheCommand() {
        UpdateUserRequest request = new UpdateUserRequest("not-an-email", null, CURRENT_PASSWORD, null, null);

        assertThatThrownBy(() -> request.toCommand(REQUESTER, ID, CLIENT)).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void shouldRejectPasswordOutsideTheLength() {
        assertThat(violatedPaths(new UpdateUserRequest(null, "p".repeat(PASSWORD_MIN_LENGTH - 1), CURRENT_PASSWORD, null, null)))
                .containsExactly("password");
        assertThat(violatedPaths(new UpdateUserRequest(null, "p".repeat(PASSWORD_MAX_LENGTH + 1), CURRENT_PASSWORD, null, null)))
                .containsExactly("password");
    }

    @Test
    void shouldNeedTheCurrentPasswordToChangeTheEmailOrThePassword() {
        assertThat(violatedPaths(new UpdateUserRequest(EMAIL, null, null, null, null))).containsExactly("currentPasswordGiven");
        assertThat(violatedPaths(new UpdateUserRequest(null, PASSWORD, null, null, null)))
                .containsExactly("currentPasswordGiven");
    }

    @Test
    void shouldRejectACurrentPasswordLongerThanAnyPassword() {
        assertThat(violatedPaths(new UpdateUserRequest(EMAIL, null, "p".repeat(PASSWORD_MAX_LENGTH + 1), null, null)))
                .containsExactly("currentPassword");
    }

    @Test
    void shouldValidateEverySubscriptionToAddAndToDelete() {
        AlertSubscriptionRequest invalid = new AlertSubscriptionRequest(Set.of(), SUBSCRIPTION.startTime(),
                SUBSCRIPTION.endTime(), SUBSCRIPTION.zone(), SUBSCRIPTION.daysOfTheWeek(), SUBSCRIPTION.expiration());

        assertThat(violatedPaths(new UpdateUserRequest(null, null, null, List.of(invalid), List.of(invalid))))
                .containsExactlyInAnyOrder("alertSubscriptionListToAdd[0].lines",
                        "alertSubscriptionListToDelete[0].lines");
    }

    @Test
    void shouldRejectMoreAlertsAtOnceThanAnAccountCanHave() {
        List<AlertSubscriptionRequest> tooMany = Collections.nCopies(User.MAX_ALERT_SUBSCRIPTIONS + 1, SUBSCRIPTION);

        assertThat(violatedPaths(new UpdateUserRequest(null, null, null, tooMany, tooMany)))
                .containsExactlyInAnyOrder("alertSubscriptionListToAdd", "alertSubscriptionListToDelete");
    }

    @Test
    void shouldBuildTheCommandWithTheRequesterTheIdAndTheDomainSubscriptions() {
        UpdateUserRequest request = new UpdateUserRequest(EMAIL, PASSWORD, CURRENT_PASSWORD, List.of(SUBSCRIPTION),
                List.of(SUBSCRIPTION));

        assertThat(request.toCommand(REQUESTER, ID, CLIENT)).isEqualTo(new UpdateUserCommand(REQUESTER, ID, new EmailAddress(EMAIL), PASSWORD, CURRENT_PASSWORD,
                List.of(DOMAIN_SUBSCRIPTION), List.of(DOMAIN_SUBSCRIPTION), CLIENT));
    }

    @Test
    void shouldKeepAbsentSubscriptionListsAsNullInTheCommand() {
        UpdateUserCommand command = new UpdateUserRequest(EMAIL, null, CURRENT_PASSWORD, null, null).toCommand(REQUESTER, ID, CLIENT);

        assertThat(command.alertSubscriptionListToAdd()).isNull();
        assertThat(command.alertSubscriptionListToDelete()).isNull();
    }

    @Test
    void shouldHideThePasswordsWhenPrinted() {
        assertThat(new UpdateUserRequest(EMAIL, PASSWORD, CURRENT_PASSWORD, null, null))
                .hasToString("UpdateUserRequest[email=" + EMAIL + ", password=****, currentPassword=****"
                        + PRINTED_WITHOUT_SUBSCRIPTIONS);
    }

    @Test
    void shouldPrintAbsentPasswordAsNull() {
        assertThat(new UpdateUserRequest(EMAIL, null, CURRENT_PASSWORD, null, null))
                .hasToString("UpdateUserRequest[email=" + EMAIL + ", password=null, currentPassword=****"
                        + PRINTED_WITHOUT_SUBSCRIPTIONS);
    }

    private static Stream<Arguments> requestsWithAModification() {
        return Stream.of(
                Arguments.of("email", new UpdateUserRequest(EMAIL, null, CURRENT_PASSWORD, null, null)),
                Arguments.of("password", new UpdateUserRequest(null, PASSWORD, CURRENT_PASSWORD, null, null)),
                Arguments.of("subscription to add", new UpdateUserRequest(null, null, null, List.of(SUBSCRIPTION), null)),
                Arguments.of("subscription to delete", new UpdateUserRequest(null, null, null, null, List.of(SUBSCRIPTION)))
        );
    }

    private static Stream<Arguments> requestsWithoutModifications() {
        return Stream.of(
                Arguments.of("everything null", new UpdateUserRequest(null, null, null, null, null)),
                Arguments.of("empty subscription lists", new UpdateUserRequest(null, null, null, List.of(), List.of()))
        );
    }
}
