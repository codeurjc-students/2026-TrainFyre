package es.codeurjc.students.trainfyre.notifications.domain;

import org.jmolecules.event.annotation.DomainEvent;

import java.util.Set;

@DomainEvent
public record NotificationRequested(Set<EmailAddress> recipients, Message message) {
}
