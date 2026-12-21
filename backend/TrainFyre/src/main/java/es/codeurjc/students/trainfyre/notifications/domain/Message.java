package es.codeurjc.students.trainfyre.notifications.domain;

import org.jmolecules.ddd.annotation.ValueObject;

import java.util.Objects;

/**
 * What a notification says: a one-line subject and a plain-text body, which may span several lines. The subject
 * cannot hold line breaks, since it becomes a mail header and a break would let it inject other headers.
 *
 * @throws NullPointerException if {@code subject} or {@code body} is {@code null}
 * @throws IllegalArgumentException if {@code subject} or {@code body} is blank, or {@code subject} has a line break
 */
@ValueObject
public record Message(String subject, String body) {

    public Message {
        Objects.requireNonNull(subject, "subject should not be null");
        Objects.requireNonNull(body, "body should not be null");
        if (subject.isBlank()) throw new IllegalArgumentException("subject should not be blank");
        if (body.isBlank()) throw new IllegalArgumentException("body should not be blank");
        if (subject.indexOf('\n') >= 0 || subject.indexOf('\r') >= 0) {
            throw new IllegalArgumentException("subject should not have line breaks");
        }
    }
}
