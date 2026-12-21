package es.codeurjc.students.trainfyre.users.application.port.in.command;

import org.jmolecules.architecture.cqrs.Command;

import java.util.Objects;

/**
 * Confirms the address waiting with the token of a confirmation link. Whoever has the link may use it, without
 * signing in.
 *
 * @throws NullPointerException if {@code token} is {@code null}
 * @throws IllegalArgumentException if {@code token} is blank
 */
@Command
public record ConfirmEmailCommand(String token) {

    public ConfirmEmailCommand {
        Objects.requireNonNull(token, "token should not be null");
        if (token.isBlank()) throw new IllegalArgumentException("token should not be blank");
    }

    @Override
    public String toString() {
        return "ConfirmEmailCommand[token=****]";
    }
}
