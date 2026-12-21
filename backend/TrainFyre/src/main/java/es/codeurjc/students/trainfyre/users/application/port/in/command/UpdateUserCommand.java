package es.codeurjc.students.trainfyre.users.application.port.in.command;

import es.codeurjc.students.trainfyre.common.domain.EmailAddress;
import es.codeurjc.students.trainfyre.security.domain.AuthenticatedUser;
import es.codeurjc.students.trainfyre.users.domain.AlertSubscription;
import org.jmolecules.architecture.cqrs.Command;

import java.util.List;
import java.util.Objects;
import java.util.UUID;

@Command
public record UpdateUserCommand(AuthenticatedUser requester, UUID id, EmailAddress email, String password, List<AlertSubscription> alertSubscriptionListToAdd, List<AlertSubscription> alertSubscriptionListToDelete) {

    public UpdateUserCommand {
        Objects.requireNonNull(requester, "requester should not be null");
        Objects.requireNonNull(id, "id should not be null");
        if (email == null
                && password == null
                && (alertSubscriptionListToAdd == null || alertSubscriptionListToAdd.isEmpty())
                && (alertSubscriptionListToDelete == null || alertSubscriptionListToDelete.isEmpty())) {
            throw new NullPointerException("At least one modification must be provided");
        }
    }

    @Override
    public String toString() {
        return "UpdateUserCommand[requester=" + requester + ", id=" + id + ", email=" + (email == null ? null : email.value())
                + ", password=" + (password == null ? null : "****")
                + ", alertSubscriptionListToAdd=" + alertSubscriptionListToAdd
                + ", alertSubscriptionListToDelete=" + alertSubscriptionListToDelete + "]";
    }
}
