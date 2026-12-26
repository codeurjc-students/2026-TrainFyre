package es.codeurjc.students.trainfyre.users.domain;

import org.jmolecules.ddd.annotation.ValueObject;

import java.util.Objects;

/**
 * The password of an account, of which only the {@code hash} is known.
 *
 * @throws NullPointerException if {@code hash} is {@code null}
 */
@ValueObject
public record Password(String hash) {

    public Password {
        Objects.requireNonNull(hash, "hash should not be null");
    }

    @Override
    public String toString() {
        return "Password[hash=****]";
    }
}
