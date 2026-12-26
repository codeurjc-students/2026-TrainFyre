package es.codeurjc.students.trainfyre.users.application.port.in.command;

import org.jmolecules.architecture.cqrs.Command;

import java.util.Objects;

/**
 * Changes a forgotten password with the token of a recovery link. Whoever has the link may use it, without signing in.
 *
 * @throws NullPointerException if any value is {@code null}
 * @throws IllegalArgumentException if {@code token} is blank
 */
@Command
public record ResetPasswordCommand(String token, String password) {

    public ResetPasswordCommand {
        Objects.requireNonNull(token, "token should not be null");
        Objects.requireNonNull(password, "password should not be null");
        if (token.isBlank()) throw new IllegalArgumentException("token should not be blank");
    }

    @Override
    public String toString() {
        return "ResetPasswordCommand[token=****, password=****]";
    }
}
