package es.codeurjc.students.trainfyre.users.infrastructure.adapter.in.startup;

import es.codeurjc.students.trainfyre.common.domain.EmailAddress;
import es.codeurjc.students.trainfyre.users.application.port.in.EnsureAdminAccountUseCase;
import es.codeurjc.students.trainfyre.users.application.port.in.command.EnsureAdminAccountCommand;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class AdminAccountOnStartupTest {

    private final EnsureAdminAccountUseCase useCase = mock(EnsureAdminAccountUseCase.class);

    @ParameterizedTest(name = "created={0}")
    @CsvSource({"true", "false"})
    void shouldEnsureTheConfiguredAdministrator(boolean created) {
        when(useCase.execute(any())).thenReturn(created);

        new AdminAccountOnStartup(useCase, "admin@trainfyre.test", "a-long-password").onApplicationReady();

        verify(useCase).execute(new EnsureAdminAccountCommand(new EmailAddress("admin@trainfyre.test"), "a-long-password"));
    }

    @Test
    void shouldDoNothingWhenNoAdministratorIsConfigured() {
        new AdminAccountOnStartup(useCase, "", "").onApplicationReady();

        verifyNoInteractions(useCase);
    }

    @ParameterizedTest(name = "email=\"{0}\", password=\"{1}\"")
    @CsvSource({"admin@trainfyre.test,''", "'',a-long-password", "not-an-email,a-long-password", "admin@trainfyre.test,short"})
    void shouldStopTheApplicationWhenTheConfigurationIsIncompleteOrInvalid(String email, String password) {
        AdminAccountOnStartup startup = new AdminAccountOnStartup(useCase, email, password);

        assertThatThrownBy(startup::onApplicationReady).isInstanceOf(IllegalArgumentException.class);
        verifyNoInteractions(useCase);
    }
}
