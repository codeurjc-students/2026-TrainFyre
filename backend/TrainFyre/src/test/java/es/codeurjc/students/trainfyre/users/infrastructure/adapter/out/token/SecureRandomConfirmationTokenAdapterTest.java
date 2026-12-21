package es.codeurjc.students.trainfyre.users.infrastructure.adapter.out.token;

import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.Set;
import java.util.stream.IntStream;

import static org.assertj.core.api.Assertions.assertThat;

class SecureRandomConfirmationTokenAdapterTest {

    private static final int TOKENS = 1_000;

    private final SecureRandomConfirmationTokenAdapter adapter = new SecureRandomConfirmationTokenAdapter();

    @Test
    void shouldMakeTokensOf32BytesSafeToPutInAUrl() {
        assertThat(adapter.newToken()).matches("[A-Za-z0-9_-]{43}");
    }

    @Test
    void shouldNotRepeatTokens() {
        Set<String> tokens = new HashSet<>();
        IntStream.range(0, TOKENS).forEach(i -> tokens.add(adapter.newToken()));

        assertThat(tokens).hasSize(TOKENS);
    }
}
