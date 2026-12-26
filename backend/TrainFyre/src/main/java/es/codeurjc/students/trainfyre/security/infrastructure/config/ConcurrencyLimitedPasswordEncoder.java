package es.codeurjc.students.trainfyre.security.infrastructure.config;

import es.codeurjc.students.trainfyre.security.domain.PasswordChecksBusyException;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.concurrent.Semaphore;
import java.util.function.Supplier;

/**
 * Limits how many passwords are hashed at once. Argon2 takes 16 MB and a whole core for each one, so a wave of sign-ins
 * could exhaust the memory of a small server; the rest wait for their turn, which costs no time because the cores are
 * busy anyway. Each one that waits keeps a thread of the server, so only some can: the others are rejected at once.
 */
public class ConcurrencyLimitedPasswordEncoder implements PasswordEncoder {

    private final PasswordEncoder delegate;
    private final Semaphore places;
    private final Semaphore admissions;

    /**
     * @param limit how many passwords are hashed at once
     * @param maxWaiting how many more can wait for their turn
     * @throws IllegalArgumentException if {@code limit} is not positive or {@code maxWaiting} is negative
     */
    public ConcurrencyLimitedPasswordEncoder(PasswordEncoder delegate, int limit, int maxWaiting) {
        if (limit <= 0) throw new IllegalArgumentException("limit should be positive");
        if (maxWaiting < 0) throw new IllegalArgumentException("maxWaiting should not be negative");
        this.delegate = delegate;
        this.places = new Semaphore(limit);
        this.admissions = new Semaphore(limit + maxWaiting);
    }

    @Override
    public String encode(CharSequence rawPassword) {
        return inTurn(() -> delegate.encode(rawPassword));
    }

    @Override
    public boolean matches(CharSequence rawPassword, String encodedPassword) {
        return inTurn(() -> delegate.matches(rawPassword, encodedPassword));
    }

    @Override
    public boolean upgradeEncoding(String encodedPassword) {
        return delegate.upgradeEncoding(encodedPassword);
    }

    private <T> T inTurn(Supplier<T> hashing) {
        if (!admissions.tryAcquire()) throw new PasswordChecksBusyException();

        places.acquireUninterruptibly();
        try {
            return hashing.get();
        } finally {
            places.release();
            admissions.release();
        }
    }
}
