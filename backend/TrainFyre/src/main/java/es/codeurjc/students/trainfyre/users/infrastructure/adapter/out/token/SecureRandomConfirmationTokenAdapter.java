package es.codeurjc.students.trainfyre.users.infrastructure.adapter.out.token;

import es.codeurjc.students.trainfyre.users.application.port.out.ConfirmationTokenPort;
import org.jmolecules.architecture.hexagonal.SecondaryAdapter;
import org.springframework.stereotype.Component;

/**
 * Tokens of 32 random bytes from a {@link java.security.SecureRandom}, in URL-safe Base64 without padding.
 */
@SecondaryAdapter
@Component
public class SecureRandomConfirmationTokenAdapter implements ConfirmationTokenPort {

    @Override
    public String newToken() {
        throw new UnsupportedOperationException("not implemented yet");
    }
}
