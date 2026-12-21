package es.codeurjc.students.trainfyre.notifications.domain;

import org.jmolecules.ddd.annotation.ValueObject;

@ValueObject
public record Email(EmailAddress to, Message message) {
}
