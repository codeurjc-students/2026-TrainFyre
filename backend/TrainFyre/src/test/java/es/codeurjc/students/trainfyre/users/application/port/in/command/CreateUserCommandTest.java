package es.codeurjc.students.trainfyre.users.application.port.in.command;

import es.codeurjc.students.trainfyre.common.domain.EmailAddress;
import java.util.stream.Stream;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import static es.codeurjc.students.trainfyre.users.UserFixtures.CLIENT;
import static org.junit.jupiter.api.Assertions.assertThrows;

class CreateUserCommandTest {

    private static final EmailAddress PABLO = new EmailAddress("pablo@trainfyre.test");

    @ParameterizedTest(name = "[{index}] email={0}, password={1}")
    @MethodSource("nullAttributes")
    void shouldThrowNullPointerExceptionWhenAnyAttributeIsNull(
            EmailAddress email,
            String password
    ) {
        assertThrows(
                NullPointerException.class,
                () -> new CreateUserCommand(email, password, CLIENT)
        );
    }

    private static Stream<Arguments> nullAttributes() {
        return Stream.of(
                Arguments.of(null, "valid-password"),
                Arguments.of(PABLO, null),
                Arguments.of(null, null)
        );
    }
}
