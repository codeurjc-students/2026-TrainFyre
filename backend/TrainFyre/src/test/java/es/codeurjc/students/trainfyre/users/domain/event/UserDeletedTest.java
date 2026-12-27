package es.codeurjc.students.trainfyre.users.domain.event;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThatThrownBy;

class UserDeletedTest {

    @Test
    void shouldRequireTheIdOfTheAccount() {
        assertThatThrownBy(() -> new UserDeleted(null)).isInstanceOf(NullPointerException.class);
    }
}
