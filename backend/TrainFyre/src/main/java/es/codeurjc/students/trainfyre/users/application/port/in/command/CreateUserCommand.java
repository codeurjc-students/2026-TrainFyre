package es.codeurjc.students.trainfyre.users.application.port.in.command;

import es.codeurjc.students.trainfyre.common.domain.EmailAddress;
import org.jmolecules.architecture.cqrs.Command;

import java.util.Objects;

@Command
public record CreateUserCommand(EmailAddress email, String password) {

    public CreateUserCommand {
        Objects.requireNonNull(email, "email should not be null");
        Objects.requireNonNull(password, "password should not be null");
    }

    @Override
    public String toString() {
        return "CreateUserCommand[email=" + email.value() + ", password=****]";
    }
}
