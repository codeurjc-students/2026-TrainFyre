package es.codeurjc.students.trainfyre.notifications.application.port.in;

import es.codeurjc.students.trainfyre.common.UseCase;
import es.codeurjc.students.trainfyre.notifications.domain.NotificationRequested;

/**
 * Delivers a requested notification by email, one email per recipient. A recipient whose email cannot be delivered
 * does not stop the others: the failure is logged and not retried, so a retry never sends the same email twice.
 *
 * @throws NullPointerException if the request is {@code null}
 */
public interface SendNotificationUseCase extends UseCase<NotificationRequested, Void> {
}
