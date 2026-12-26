package es.codeurjc.students.trainfyre.users.infrastructure.adapter.out.persistance.sql;

import es.codeurjc.students.trainfyre.users.domain.AlertSubscription;
import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.DayOfWeek;
import java.time.Instant;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

@Entity
@Table(
        name = "user_alert_subscriptions",
        indexes = {
                @Index(
                        name = "idx_user_alert_subscriptions_user",
                        columnList = "user_id"
                ),
                @Index(
                        name = "idx_user_alert_subscriptions_expiration",
                        columnList = "expiration"
                )
        }
)
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class AlertSubscriptionEntity {

    @Id
    @Column(nullable = false, updatable = false)
    private UUID id;

    @Version
    private Long version;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private UserEntity user;

    @ElementCollection(fetch = FetchType.LAZY)
    @CollectionTable(
            name = "user_alert_subscription_lines",
            joinColumns = @JoinColumn(name = "subscription_id"),
            uniqueConstraints = @UniqueConstraint(
                    name = "uk_subscription_line",
                    columnNames = {"subscription_id", "line_id"}
            )
    )
    @Column(name = "line_id", nullable = false)
    private Set<Long> lines = new HashSet<>();

    @Column(name = "start_time", nullable = false, secondPrecision = 6)
    private LocalTime startTime;

    @Column(name = "end_time", nullable = false, secondPrecision = 6)
    private LocalTime endTime;

    @Column(name = "zone_id", nullable = false)
    private String zoneId;

    @ElementCollection(fetch = FetchType.LAZY)
    @CollectionTable(
            name = "user_alert_subscription_days",
            joinColumns = @JoinColumn(name = "subscription_id"),
            uniqueConstraints = @UniqueConstraint(
                    name = "uk_subscription_day",
                    columnNames = {"subscription_id", "day_of_week"}
            )
    )
    @Enumerated(EnumType.STRING)
    @Column(name = "day_of_week", nullable = false)
    private Set<DayOfWeek> daysOfTheWeek = new HashSet<>();

    @Column(name = "expiration", nullable = false, secondPrecision = 6)
    private Instant expiration;

    public AlertSubscriptionEntity(
            AlertSubscription subscription,
            UserEntity user
    ) {
        this.id = UUID.randomUUID();
        this.user = user;
        this.lines = new HashSet<>(subscription.lines());
        this.startTime = subscription.startTime();
        this.endTime = subscription.endTime();
        this.zoneId = subscription.zone().getId();
        this.daysOfTheWeek =
                new HashSet<>(subscription.daysOfTheWeek());
        this.expiration = subscription.expiration();
    }

    boolean expiredBefore(Instant instant) {
        return expiration.isBefore(instant);
    }

    public AlertSubscription toDomain() {
        EnumSet<DayOfWeek> days = EnumSet.noneOf(DayOfWeek.class);
        days.addAll(daysOfTheWeek);

        return new AlertSubscription(
                new HashSet<>(lines),
                startTime,
                endTime,
                ZoneId.of(zoneId),
                days,
                expiration
        );
    }
}
