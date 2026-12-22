package es.codeurjc.students.trainfyre.notifications.infrastructure.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableAsync;

/**
 * Turns on the asynchronous event listeners, so notifications are emailed in another thread and a slow mail service
 * never delays whoever publishes the request.
 */
@Configuration
@EnableAsync
public class NotificationsConfiguration {
}
