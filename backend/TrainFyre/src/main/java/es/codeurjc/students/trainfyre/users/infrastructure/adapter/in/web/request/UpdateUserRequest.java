package es.codeurjc.students.trainfyre.users.infrastructure.adapter.in.web.request;

import com.fasterxml.jackson.annotation.JsonIgnore;
import es.codeurjc.students.trainfyre.common.domain.EmailAddress;
import es.codeurjc.students.trainfyre.security.domain.AuthenticatedUser;
import es.codeurjc.students.trainfyre.security.domain.ClientAddress;
import es.codeurjc.students.trainfyre.users.application.port.in.command.UpdateUserCommand;
import es.codeurjc.students.trainfyre.users.domain.AlertSubscription;
import es.codeurjc.students.trainfyre.users.domain.User;
import jakarta.validation.Valid;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.List;
import java.util.UUID;

public record UpdateUserRequest(
        @Size(max = UserConstraints.EMAIL_MAX_LENGTH)
        String email,

        @Size(min = UserConstraints.PASSWORD_MIN_LENGTH, max = UserConstraints.PASSWORD_MAX_LENGTH)
        String password,

        @Size(max = UserConstraints.PASSWORD_MAX_LENGTH)
        String currentPassword,

        @Size(max = User.MAX_ALERT_SUBSCRIPTIONS)
        List<@NotNull @Valid AlertSubscriptionRequest> alertSubscriptionListToAdd,

        @Size(max = User.MAX_ALERT_SUBSCRIPTIONS)
        List<@NotNull @Valid AlertSubscriptionRequest> alertSubscriptionListToDelete
) {

    @JsonIgnore
    @AssertTrue(message = "At least one modification must be provided")
    public boolean isModifying() {
        return email != null
                || password != null
                || (alertSubscriptionListToAdd != null && !alertSubscriptionListToAdd.isEmpty())
                || (alertSubscriptionListToDelete != null && !alertSubscriptionListToDelete.isEmpty());
    }

    @JsonIgnore
    @AssertTrue(message = "The current password is required to change the email address or the password")
    public boolean isCurrentPasswordGiven() {
        return currentPassword != null || (email == null && password == null);
    }

    public UpdateUserCommand toCommand(AuthenticatedUser requester, UUID id, ClientAddress client) {
        return new UpdateUserCommand(
                requester,
                id,
                email == null ? null : new EmailAddress(email),
                password,
                currentPassword,
                toDomain(alertSubscriptionListToAdd),
                toDomain(alertSubscriptionListToDelete),
                client
        );
    }

    private static List<AlertSubscription> toDomain(List<AlertSubscriptionRequest> subscriptions) {
        return subscriptions == null ? null : subscriptions.stream().map(AlertSubscriptionRequest::toDomain).toList();
    }

    @Override
    public String toString() {
        return "UpdateUserRequest[email=" + email
                + ", password=" + (password == null ? null : "****")
                + ", currentPassword=" + (currentPassword == null ? null : "****")
                + ", alertSubscriptionListToAdd=" + alertSubscriptionListToAdd
                + ", alertSubscriptionListToDelete=" + alertSubscriptionListToDelete + "]";
    }
}
