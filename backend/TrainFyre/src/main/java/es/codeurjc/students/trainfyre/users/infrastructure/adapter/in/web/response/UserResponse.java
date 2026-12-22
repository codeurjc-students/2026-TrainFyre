package es.codeurjc.students.trainfyre.users.infrastructure.adapter.in.web.response;

import es.codeurjc.students.trainfyre.security.domain.Role;
import es.codeurjc.students.trainfyre.users.domain.UserDetails;

import java.util.List;
import java.util.Set;

/**
 * A user as the API shows it: never its id, password nor persistence version. {@code emailConfirmed} tells whether
 * the account receives alerts; {@code pendingEmail} is the new address waiting to be confirmed, or {@code null}.
 */
public record UserResponse(String email, List<AlertSubscriptionResponse> alertSubscriptions, Set<Role> roles,
                           boolean emailConfirmed, String pendingEmail) {

    public static UserResponse from(UserDetails details) {
        return new UserResponse(
                details.email().value(),
                details.alertSubscriptions().stream().map(AlertSubscriptionResponse::from).toList(),
                details.roles(),
                details.emailConfirmed(),
                details.pendingEmail() == null ? null : details.pendingEmail().value()
        );
    }
}
