package es.codeurjc.students.trainfyre.security.infrastructure.adapter.out.memory;

import es.codeurjc.students.trainfyre.security.domain.AttemptLimit;
import es.codeurjc.students.trainfyre.security.domain.AttemptLimiter;
import lombok.RequiredArgsConstructor;
import org.jmolecules.architecture.hexagonal.SecondaryAdapter;
import org.springframework.stereotype.Component;

import java.time.Clock;

/**
 * Keeps the counters in the memory of the application, which is a single instance: they begin again when it restarts.
 * There is a maximum of them, so that trying from many places does not fill the memory.
 */
@SecondaryAdapter
@Component
@RequiredArgsConstructor
public class CaffeineAttemptLimiter implements AttemptLimiter {

    private final Clock clock;

    @Override
    public void assertAllowed(AttemptLimit limit, String subject) {
        throw new UnsupportedOperationException();
    }

    @Override
    public void count(AttemptLimit limit, String subject) {
        throw new UnsupportedOperationException();
    }
}
