package es.codeurjc.students.trainfyre.users.application.port.in.command;

import es.codeurjc.students.trainfyre.common.domain.EmailAddress;
import es.codeurjc.students.trainfyre.security.domain.AuthenticatedUser;
import es.codeurjc.students.trainfyre.security.domain.ClientAddress;
import es.codeurjc.students.trainfyre.users.domain.AlertSubscription;
import org.jmolecules.architecture.cqrs.Command;

import java.util.List;
import java.util.Objects;
import java.util.UUID;

/**
 * Changes what is given of the account {@code id} and leaves the rest, {@code null}, as it is.
 *
 * @throws NullPointerException if {@code requester}, {@code id} or {@code client} are {@code null}, if there is nothing
 *         to change, or if the email address or the password change without the {@code currentPassword}
 */
@Command
public record UpdateUserCommand(AuthenticatedUser requester, UUID id, EmailAddress email, String password,
                                String currentPassword, List<AlertSubscription> alertSubscriptionListToAdd,
                                List<AlertSubscription> alertSubscriptionListToDelete, ClientAddress client) {

    public UpdateUserCommand {
        Objects.requireNonNull(requester, "requester should not be null");
        Objects.requireNonNull(id, "id should not be null");
        Objects.requireNonNull(client, "client should not be null");
        if (email == null
                && password == null
                && (alertSubscriptionListToAdd == null || alertSubscriptionListToAdd.isEmpty())
                && (alertSubscriptionListToDelete == null || alertSubscriptionListToDelete.isEmpty())) {
            throw new NullPointerException("At least one modification must be provided");
        }
        if (email != null || password != null) {
            Objects.requireNonNull(currentPassword, "currentPassword should not be null");
        }
    }

    @Override
    public String toString() {
        return "UpdateUserCommand[requester=" + requester + ", id=" + id + ", email=" + (email == null ? null : email.value())
                + ", password=" + (password == null ? null : "****")
                + ", currentPassword=" + (currentPassword == null ? null : "****")
                + ", alertSubscriptionListToAdd=" + alertSubscriptionListToAdd
                + ", alertSubscriptionListToDelete=" + alertSubscriptionListToDelete
                + ", client=" + client + "]";
    }
}
