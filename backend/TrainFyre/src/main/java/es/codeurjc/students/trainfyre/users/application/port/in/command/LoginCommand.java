package es.codeurjc.students.trainfyre.users.application.port.in.command;

import es.codeurjc.students.trainfyre.common.domain.EmailAddress;
import org.jmolecules.architecture.cqrs.Command;

import java.util.Objects;

@Command
public record LoginCommand(EmailAddress email, String password) {

    public LoginCommand {
        Objects.requireNonNull(email, "email should not be null");
        Objects.requireNonNull(password, "password should not be null");
    }

    @Override
    public String toString() {
        return "LoginCommand[email=" + email.value() + ", password=****]";
    }
}
