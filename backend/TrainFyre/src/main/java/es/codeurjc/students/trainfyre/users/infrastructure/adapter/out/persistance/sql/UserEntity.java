package es.codeurjc.students.trainfyre.users.infrastructure.adapter.out.persistance.sql;

import es.codeurjc.students.trainfyre.common.domain.EmailAddress;
import es.codeurjc.students.trainfyre.security.domain.Role;
import es.codeurjc.students.trainfyre.users.domain.EmailConfirmation;
import es.codeurjc.students.trainfyre.users.domain.EmailVerification;
import es.codeurjc.students.trainfyre.users.domain.LinkToken;
import es.codeurjc.students.trainfyre.users.domain.Password;
import es.codeurjc.students.trainfyre.users.domain.User;
import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

@Entity
@Table(
        name = "users",
        uniqueConstraints = {
                @UniqueConstraint(name = "uk_users_email", columnNames = "email"),
                @UniqueConstraint(name = "uk_users_pending_token_hash", columnNames = "pending_token_hash")
        },
        indexes = @Index(name = "idx_users_unconfirmed_registered_at", columnList = "email_confirmed, registered_at")
)
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class UserEntity {

    @Id
    @Column(nullable = false, updatable = false)
    private UUID id;

    @Version
    private Long version;

    @Setter
    @Column(nullable = false, length = 254)
    private String email;

    @Setter
    @Column(nullable = false)
    private String password;

    @Column(name = "password_changed_at", nullable = false)
    private Instant passwordChangedAt;

    @Column(name = "registered_at", nullable = false, updatable = false)
    private Instant registeredAt;

    @Column(name = "email_confirmed", nullable = false)
    private boolean emailConfirmed;

    @Column(name = "pending_email", length = 254)
    private String pendingEmail;

    @Column(name = "pending_token_hash", length = 64)
    private String pendingTokenHash;

    @Column(name = "pending_expires_at")
    private Instant pendingExpiresAt;

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(
            name = "user_roles",
            joinColumns = @JoinColumn(name = "user_id"),
            uniqueConstraints = @UniqueConstraint(
                    name = "uk_user_role",
                    columnNames = {"user_id", "role_name"}
            )
    )
    @Enumerated(EnumType.STRING)
    @Column(name = "role_name", nullable = false)
    private Set<Role> roles = new HashSet<>();

    @OneToMany(
            mappedBy = "user",
            cascade = CascadeType.ALL,
            orphanRemoval = true,
            fetch = FetchType.LAZY
    )
    @OrderColumn(name = "subscription_position")
    private List<AlertSubscriptionEntity> alertSubscriptions =
            new ArrayList<>();

    public UserEntity(User user) {
        this.id = user.getId();
        this.version = user.getVersion();
        this.email = user.getEmail().value();
        this.password = user.getPassword().hash();
        this.passwordChangedAt = user.getPassword().changedAt();
        this.roles = new HashSet<>(user.getRoles());
        setVerification(user.getVerification());

        user.getAlertSubscriptions().forEach(subscription ->
                alertSubscriptions.add(
                        new AlertSubscriptionEntity(subscription, this)
                )
        );
    }

    public User toDomain() {
        var subscriptions = alertSubscriptions.stream()
                .map(AlertSubscriptionEntity::toDomain)
                .collect(Collectors.toCollection(ArrayList::new));

        return User.reconstitute(
                id,
                version,
                new EmailAddress(email),
                new Password(password, passwordChangedAt, null),
                roles,
                subscriptions,
                verification()
        );
    }

    private void setVerification(EmailVerification verification) {
        this.registeredAt = verification.registeredAt();
        this.emailConfirmed = verification.confirmed();
        EmailConfirmation pending = verification.pending();
        this.pendingEmail = pending == null ? null : pending.email().value();
        this.pendingTokenHash = pending == null ? null : pending.token().hash();
        this.pendingExpiresAt = pending == null ? null : pending.token().expiresAt();
    }

    private EmailVerification verification() {
        EmailConfirmation pending = pendingEmail == null
                ? null
                : new EmailConfirmation(new EmailAddress(pendingEmail), new LinkToken(pendingTokenHash, pendingExpiresAt));
        return new EmailVerification(registeredAt, emailConfirmed, pending);
    }
}
