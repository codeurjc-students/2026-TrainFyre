package es.codeurjc.students.trainfyre.users.infrastructure.adapter.out.token;

import es.codeurjc.students.trainfyre.users.application.port.out.ConfirmationTokenPort;
import org.jmolecules.architecture.hexagonal.SecondaryAdapter;
import org.springframework.stereotype.Component;

import java.security.SecureRandom;
import java.util.Base64;

/**
 * Tokens of 32 random bytes from a {@link SecureRandom}, in URL-safe Base64 without padding.
 */
@SecondaryAdapter
@Component
public class SecureRandomConfirmationTokenAdapter implements ConfirmationTokenPort {

    private static final int TOKEN_BYTES = 32;

    private final SecureRandom random = new SecureRandom();
    private final Base64.Encoder encoder = Base64.getUrlEncoder().withoutPadding();

    @Override
    public String newToken() {
        byte[] bytes = new byte[TOKEN_BYTES];
        random.nextBytes(bytes);
        return encoder.encodeToString(bytes);
    }
}
