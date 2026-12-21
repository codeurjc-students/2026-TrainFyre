package es.codeurjc.students.trainfyre.notifications.domain;

import org.jmolecules.ddd.annotation.ValueObject;

@ValueObject
public record Message(String subject, String body) {
}
