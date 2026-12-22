package es.codeurjc.students.trainfyre.security.infrastructure.config;

import org.springframework.security.crypto.password.PasswordEncoder;

/**
 * Limits how many passwords are hashed at once. Argon2 takes 16 MB and a whole core for each one, so a wave of sign-ins
 * could exhaust the memory of a small server; the rest wait for their turn, which costs no time because the cores are
 * busy anyway.
 */
public class ConcurrencyLimitedPasswordEncoder implements PasswordEncoder {

    /**
     * @throws IllegalArgumentException if {@code limit} is not positive
     */
    public ConcurrencyLimitedPasswordEncoder(PasswordEncoder delegate, int limit) {
        // Red phase: not implemented yet.
    }

    @Override
    public String encode(CharSequence rawPassword) {
        throw new UnsupportedOperationException();
    }

    @Override
    public boolean matches(CharSequence rawPassword, String encodedPassword) {
        throw new UnsupportedOperationException();
    }

    @Override
    public boolean upgradeEncoding(String encodedPassword) {
        throw new UnsupportedOperationException();
    }
}
