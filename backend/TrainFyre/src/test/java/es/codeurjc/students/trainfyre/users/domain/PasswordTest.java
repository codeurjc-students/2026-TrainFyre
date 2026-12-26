package es.codeurjc.students.trainfyre.users.domain;

import org.junit.jupiter.api.Test;

import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class PasswordTest {

    private static final Instant CHANGED_AT = Instant.parse("2026-12-21T10:00:00Z");

    @Test
    void shouldRejectNullValues() {
        assertThatThrownBy(() -> new Password(null, CHANGED_AT, null)).isInstanceOf(NullPointerException.class);
        assertThatThrownBy(() -> new Password("hash", null, null)).isInstanceOf(NullPointerException.class);
    }

    @Test
    void shouldHideTheHashWhenPrinted() {
        assertThat(Password.chosenAt(CHANGED_AT, "secret-hash"))
                .hasToString("Password[hash=****, changedAt=2026-12-21T10:00:00Z, recovery=null]");
    }
}
