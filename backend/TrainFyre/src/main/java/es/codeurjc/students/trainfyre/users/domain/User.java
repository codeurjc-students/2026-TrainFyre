package es.codeurjc.students.trainfyre.users.domain;

import es.codeurjc.students.trainfyre.common.domain.EmailAddress;
import es.codeurjc.students.trainfyre.security.domain.Role;
import lombok.Getter;
import org.jmolecules.ddd.annotation.AggregateRoot;
import org.jmolecules.ddd.annotation.Identity;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

@AggregateRoot
@Getter
public class User {

    /** How long a session can be renewed since the account signed in. */
    public static final Duration SESSION_PERIOD = Duration.ofHours(12);
    public static final int MAX_ALERT_SUBSCRIPTIONS = 20;

    @Identity
    private final UUID id;
    private final Long version;
    private EmailAddress email;
    private Password password;
    private final Set<Role> roles;
    private final List<AlertSubscription> alertSubscriptions;
    private EmailVerification verification;


    private User(UUID id, Long version, EmailAddress email, Password password, Set<Role> roles, List<AlertSubscription> alertSubscriptions, EmailVerification verification){

        this.id = id;
        this.version = version;
        this.email = email;
        this.password = password;
        this.roles = Set.copyOf(roles);
        this.alertSubscriptions = new ArrayList<>(alertSubscriptions);
        this.verification = verification;

    }

    /**
     * A new account with the role {@code USER}, registered at {@code now}, waiting for {@code email} to be confirmed
     * with the token of {@code tokenHash}.
     *
     * @throws NullPointerException if any argument is {@code null}
     */
    public static User register(EmailAddress email, String passwordHash, String tokenHash, Instant now) {
        Objects.requireNonNull(email, "email should not be null");
        Objects.requireNonNull(tokenHash, "tokenHash should not be null");
        Objects.requireNonNull(now, "now should not be null");

        return new User(UUID.randomUUID(), null, email, Password.chosenAt(now, passwordHash), Set.of(Role.USER), new ArrayList<>(),
                EmailVerification.forNewAccount(email, tokenHash, now));
    }

    /**
     * A new administrator, created at {@code now} by whoever runs the system, so its address needs no confirmation.
     *
     * @throws NullPointerException if any argument is {@code null}
     */
    public static User createAdministrator(EmailAddress email, String passwordHash, Instant now) {
        return reconstitute(UUID.randomUUID(), null, email, Password.chosenAt(now, passwordHash), Set.of(Role.ADMIN), List.of(),
                EmailVerification.confirmedSince(now));
    }

    public static User reconstitute(UUID id, Long version, EmailAddress email, Password password, Set<Role> roles, List<AlertSubscription> alertSubscriptions, EmailVerification verification){

        Objects.requireNonNull(id, "id should not be null");
        Objects.requireNonNull(email, "email should not be null");
        Objects.requireNonNull(password, "password should not be null");
        Objects.requireNonNull(roles, "roles should not be null");
        Objects.requireNonNull(alertSubscriptions, "alertSubscriptions should not be null");
        Objects.requireNonNull(verification, "verification should not be null");

        if (roles.isEmpty()) {
            throw new IllegalArgumentException("A user must have at least one role");
        }

        return new User(id, version, email, password, roles, alertSubscriptions, verification);
    }


    /**
     * The limits are checked here and not when the account is rebuilt, so the accounts that were over them keep working.
     *
     * @throws IllegalArgumentException if the account already has this alert or {@link #MAX_ALERT_SUBSCRIPTIONS} of them,
     *                                  or this one has more than {@link AlertSubscription#MAX_LINES} lines
     */
    public void addAlertSubscription(AlertSubscription subscription){
        Objects.requireNonNull(subscription, "Subscription should not be null");

        if (subscription.lines().size() > AlertSubscription.MAX_LINES) {
            throw new IllegalArgumentException("An alert has at most " + AlertSubscription.MAX_LINES + " lines");
        }
        if (alertSubscriptions.size() >= MAX_ALERT_SUBSCRIPTIONS) {
            throw new IllegalArgumentException("An account has at most " + MAX_ALERT_SUBSCRIPTIONS + " alerts");
        }
        if (alertSubscriptions.contains(subscription)) {
            throw new IllegalArgumentException(
                    "Subscription already exists for this user"
            );
        }

        alertSubscriptions.add(subscription);
    }

    public void deleteAlertSubscription(AlertSubscription subscription){
        Objects.requireNonNull(subscription, "subscription should not be null");
        if (!alertSubscriptions.remove(subscription)) {
            throw new IllegalArgumentException(
                    "Subscription does not belong to this user"
            );
        }
    }

    /** Any new address that waited is forgotten: whoever knew the earlier password may have asked for it. */
    public void changePassword(String newPasswordHash, Instant now){
        password = Password.chosenAt(now, newPasswordHash);
        verification = verification.withoutChange();
    }

    /** Lets whoever has the link with the token of {@code tokenHash} choose another password. */
    public void requestPasswordRecovery(String tokenHash, Instant now) {
        password = password.recoverableWith(tokenHash, now);
    }

    /**
     * Changes the password with the token of {@code tokenHash}, the one of the last link sent. The link arrived at the
     * address of the account, which is then confirmed, and any other address waiting is forgotten: whoever took the
     * account over may have asked for it.
     *
     * @throws InvalidPasswordRecoveryException if no link was asked for, the token is another or it has expired
     */
    public void recoverPassword(String tokenHash, String newPasswordHash, Instant now) {
        password = password.recoverWith(tokenHash, newPasswordHash, now);
        verification = EmailVerification.confirmedSince(verification.registeredAt());
    }

    /**
     * Whether a session that signed in at {@code signedInAt} can go on at {@code now} without asking for the password:
     * during {@link #SESSION_PERIOD}, unless the password has changed since.
     *
     * @throws NullPointerException if any argument is {@code null}
     */
    public boolean canRenewSession(Instant signedInAt, Instant now) {
        Objects.requireNonNull(signedInAt, "signedInAt should not be null");
        Objects.requireNonNull(now, "now should not be null");

        return now.isBefore(signedInAt.plus(SESSION_PERIOD)) && !password.isChangedAfter(signedInAt);
    }


    public List<AlertSubscription> getAlertSubscriptions() {
        return List.copyOf(alertSubscriptions);
    }



    /**
     * Confirms the address waiting with the token of {@code tokenHash}: it becomes the address of the account.
     *
     * @throws InvalidEmailConfirmationException if nothing waits, the token is another or it has expired
     */
    public void confirmEmail(String tokenHash, Instant now) {
        EmailVerification confirmed = verification.confirm(tokenHash, now);
        email = verification.pending().email();
        verification = confirmed;
    }

    /**
     * Waits for {@code newEmail} to be confirmed with the token of {@code tokenHash}. A confirmed account keeps its
     * address until then; one that is not confirmed takes the new address at once, still without confirming it.
     *
     * @throws NullPointerException if any argument is {@code null}
     * @throws IllegalArgumentException if {@code newEmail} is already the address of the account
     */
    public void requestEmailChange(EmailAddress newEmail, String tokenHash, Instant now) {
        Objects.requireNonNull(newEmail, "newEmail should not be null");
        Objects.requireNonNull(tokenHash, "tokenHash should not be null");
        if (newEmail.equals(email)) throw new IllegalArgumentException("the account already has that address");

        verification = verification.requestChange(newEmail, tokenHash, now);
        if (!verification.confirmed()) email = newEmail;
    }

    /**
     * Replaces the token of the address waiting, to send the link again, and tells where to send it.
     *
     * @throws InvalidEmailConfirmationException if nothing waits or it has expired
     */
    public EmailAddress renewEmailConfirmation(String tokenHash, Instant now) {
        verification = verification.renew(tokenHash, now);
        return verification.pending().email();
    }

    /** Only an account whose address has been confirmed receives alerts. */
    public boolean canReceiveAlerts() {
        return verification.confirmed();
    }

}
