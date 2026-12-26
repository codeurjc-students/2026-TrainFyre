package es.codeurjc.students.trainfyre.users.application.service;

import es.codeurjc.students.trainfyre.common.domain.EmailAddress;
import es.codeurjc.students.trainfyre.security.domain.AccessToken;
import es.codeurjc.students.trainfyre.security.domain.AccessTokenIssuer;
import es.codeurjc.students.trainfyre.security.domain.AuthenticatedUser;
import es.codeurjc.students.trainfyre.security.domain.Role;
import es.codeurjc.students.trainfyre.users.application.port.in.command.RenewSessionCommand;
import es.codeurjc.students.trainfyre.users.application.port.out.UserPort;
import es.codeurjc.students.trainfyre.users.domain.SessionNotRenewableException;
import es.codeurjc.students.trainfyre.users.domain.User;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.Set;
import java.util.UUID;

import static es.codeurjc.students.trainfyre.users.UserFixtures.CLOCK;
import static es.codeurjc.students.trainfyre.users.UserFixtures.CONFIRMED;
import static es.codeurjc.students.trainfyre.users.UserFixtures.NOW;
import static es.codeurjc.students.trainfyre.users.UserFixtures.passwordOf;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class RenewSessionServiceTest {

    private static final UUID ID = UUID.fromString("00000000-0000-0000-0000-000000000001");
    private static final AuthenticatedUser REQUESTER = new AuthenticatedUser(ID, Set.of(Role.USER));
    private static final Instant SIGNED_IN_AT = NOW.minus(Duration.ofHours(1));

    private final UserPort userPort = mock(UserPort.class);
    private final AccessTokenIssuer accessTokenIssuer = mock(AccessTokenIssuer.class);
    private final RenewSessionService service = new RenewSessionService(userPort, accessTokenIssuer, CLOCK);

    @Test
    void shouldIssueATokenWithTheRolesTheAccountHasNowForTheSessionThatAlreadyBegan() {
        AccessToken renewed = new AccessToken("renewed", Duration.ofMinutes(15));
        when(userPort.findById(ID, User.class)).thenReturn(accountWith(Role.ADMIN));
        when(accessTokenIssuer.issue(new AuthenticatedUser(ID, Set.of(Role.ADMIN)), SIGNED_IN_AT)).thenReturn(renewed);

        assertThat(service.execute(new RenewSessionCommand(REQUESTER, SIGNED_IN_AT))).isEqualTo(renewed);
    }

    @Test
    void shouldNotRenewASessionThatHasLastedAsLongAsItCan() {
        when(userPort.findById(ID, User.class)).thenReturn(accountWith(Role.USER));

        assertThatThrownBy(() -> service.execute(new RenewSessionCommand(REQUESTER, NOW.minus(User.SESSION_PERIOD))))
                .isInstanceOf(SessionNotRenewableException.class);
        verifyNoInteractions(accessTokenIssuer);
    }

    @Test
    void shouldNotRenewASessionThatSignedInBeforeThePasswordChanged() {
        User account = accountWith(Role.USER);
        account.changePassword("new-hash", SIGNED_IN_AT.plusSeconds(60));
        when(userPort.findById(ID, User.class)).thenReturn(account);

        assertThatThrownBy(() -> service.execute(new RenewSessionCommand(REQUESTER, SIGNED_IN_AT)))
                .isInstanceOf(SessionNotRenewableException.class);
        verifyNoInteractions(accessTokenIssuer);
    }

    @Test
    void shouldNotRenewTheSessionOfAnAccountThatNoLongerExists() {
        when(userPort.findById(ID, User.class)).thenThrow(new NoSuchElementException("User not found"));

        assertThatThrownBy(() -> service.execute(new RenewSessionCommand(REQUESTER, SIGNED_IN_AT)))
                .isInstanceOf(NoSuchElementException.class);
        verifyNoInteractions(accessTokenIssuer);
    }

    private static User accountWith(Role role) {
        return User.reconstitute(ID, 0L, new EmailAddress("pablo@trainfyre.test"), passwordOf("hash"), Set.of(role),
                List.of(), CONFIRMED);
    }
}
