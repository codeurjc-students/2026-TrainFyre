package es.codeurjc.students.trainfyre.users.application.service;

import es.codeurjc.students.trainfyre.common.domain.EmailAddress;
import es.codeurjc.students.trainfyre.security.domain.Role;
import es.codeurjc.students.trainfyre.security.domain.TooManyAttemptsException;
import es.codeurjc.students.trainfyre.users.application.port.in.command.RequestPasswordRecoveryCommand;
import es.codeurjc.students.trainfyre.users.application.port.out.AccountMailPort;
import es.codeurjc.students.trainfyre.users.application.port.out.LinkTokenPort;
import es.codeurjc.students.trainfyre.users.application.port.out.UserPort;
import es.codeurjc.students.trainfyre.users.domain.LinkToken;
import es.codeurjc.students.trainfyre.users.domain.Password;
import es.codeurjc.students.trainfyre.users.domain.User;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.api.Test;
import org.mockito.InOrder;

import java.time.Duration;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.function.Consumer;
import java.util.stream.Stream;

import static es.codeurjc.students.trainfyre.users.UserFixtures.CLIENT;
import static es.codeurjc.students.trainfyre.users.UserFixtures.CLOCK;
import static es.codeurjc.students.trainfyre.users.UserFixtures.CONFIRMED;
import static es.codeurjc.students.trainfyre.users.UserFixtures.NOW;
import static es.codeurjc.students.trainfyre.users.UserFixtures.TOKEN;
import static es.codeurjc.students.trainfyre.users.UserFixtures.TOKEN_HASH;
import static es.codeurjc.students.trainfyre.users.UserFixtures.passwordOf;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class RequestPasswordRecoveryServiceTest {

    private static final EmailAddress PABLO = new EmailAddress("pablo@trainfyre.test");
    private static final RequestPasswordRecoveryCommand COMMAND = new RequestPasswordRecoveryCommand(PABLO, CLIENT);

    private final UserPort userPort = mock(UserPort.class);
    private final LinkTokenPort tokenPort = mock(LinkTokenPort.class);
    private final AccountMailPort mailPort = mock(AccountMailPort.class);
    private final AccountAttemptLimits limits = mock(AccountAttemptLimits.class);
    private final RequestPasswordRecoveryService service =
            new RequestPasswordRecoveryService(userPort, tokenPort, mailPort, limits, CLOCK);

    @Test
    void shouldKeepTheHashOfTheTokenAndThenEmailTheLinkToTheAddressOfTheAccount() {
        User user = User.reconstitute(UUID.randomUUID(), 0L, PABLO, passwordOf("hash"), Set.of(Role.USER), List.of(), CONFIRMED);
        when(userPort.findByEmail(PABLO)).thenReturn(Optional.of(user));
        when(tokenPort.newToken()).thenReturn(TOKEN);

        service.execute(COMMAND);

        assertThat(user.getPassword().recovery()).isEqualTo(new LinkToken(TOKEN_HASH, NOW.plus(Password.RECOVERY_PERIOD)));
        InOrder order = inOrder(userPort, mailPort);
        order.verify(userPort).save(user);
        order.verify(mailPort).sendPasswordRecovery(PABLO, TOKEN);
        verify(limits).countAccountEmail();
    }

    /** Failing would tell whoever asks which addresses have an account. */
    @Test
    void shouldDoNothingAndSayNothingWhenNoAccountHasTheAddress() {
        when(userPort.findByEmail(PABLO)).thenReturn(Optional.empty());

        assertThatCode(() -> service.execute(COMMAND)).doesNotThrowAnyException();

        verify(userPort, never()).save(any(User.class));
        verifyNoInteractions(mailPort);
        verify(limits).countEmailRequest(CLIENT);
        verify(limits).countRecoveryOf(PABLO);
        verify(limits, never()).countAccountEmail();
    }

    /** Looking for the account first would answer differently for the addresses that have one. */
    @ParameterizedTest
    @MethodSource("exceededLimits")
    void shouldNotLookForTheAccountWhenItIsAskedTooManyTimes(Consumer<AccountAttemptLimits> exceeded) {
        TooManyAttemptsException tooMany = new TooManyAttemptsException(Duration.ofMinutes(5));
        exceeded.accept(doThrow(tooMany).when(limits));

        assertThatThrownBy(() -> service.execute(COMMAND)).isSameAs(tooMany);

        verifyNoInteractions(userPort, mailPort);
    }

    private static Stream<Consumer<AccountAttemptLimits>> exceededLimits() {
        return Stream.of(limits -> limits.countEmailRequest(CLIENT), limits -> limits.countRecoveryOf(PABLO));
    }
}
