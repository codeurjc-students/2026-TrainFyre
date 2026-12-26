package es.codeurjc.students.trainfyre.users.domain;

import es.codeurjc.students.trainfyre.common.domain.EmailAddress;
import org.junit.jupiter.api.Test;

import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThatThrownBy;

class EmailConfirmationTest {

    private static final EmailAddress EMAIL = new EmailAddress("pablo@trainfyre.test");
    private static final LinkToken TOKEN = new LinkToken(LinkToken.hashOf("secret-token"), Instant.parse("2026-12-22T10:00:00Z"));

    @Test
    void shouldRejectNullValues() {
        assertThatThrownBy(() -> new EmailConfirmation(null, TOKEN)).isInstanceOf(NullPointerException.class);
        assertThatThrownBy(() -> new EmailConfirmation(EMAIL, null)).isInstanceOf(NullPointerException.class);
    }
}
