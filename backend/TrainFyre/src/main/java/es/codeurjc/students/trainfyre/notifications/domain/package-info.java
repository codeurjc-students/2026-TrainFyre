/**
 * What the notifications module sends. The event {@link es.codeurjc.students.trainfyre.notifications.domain.NotificationRequested}
 * and the values it carries are the only thing of this module that the others may use: they publish it to have a
 * message delivered, without knowing how.
 */
@NamedInterface("events")
package es.codeurjc.students.trainfyre.notifications.domain;

import org.springframework.modulith.NamedInterface;
