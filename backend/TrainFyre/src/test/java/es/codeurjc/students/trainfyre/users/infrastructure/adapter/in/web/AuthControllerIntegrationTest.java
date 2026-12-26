package es.codeurjc.students.trainfyre.users.infrastructure.adapter.in.web;

import es.codeurjc.students.trainfyre.common.domain.EmailAddress;
import es.codeurjc.students.trainfyre.security.domain.AccessTokenIssuer;
import es.codeurjc.students.trainfyre.security.domain.AuthenticatedUser;
import es.codeurjc.students.trainfyre.security.domain.Role;
import es.codeurjc.students.trainfyre.security.infrastructure.adapter.in.jwt.AuthenticatedUserJwtConverter;
import es.codeurjc.students.trainfyre.security.infrastructure.adapter.out.jwt.NimbusAccessTokenIssuer;
import es.codeurjc.students.trainfyre.security.infrastructure.adapter.out.memory.CaffeineAttemptLimiter;
import es.codeurjc.students.trainfyre.security.infrastructure.config.JwtConfiguration;
import es.codeurjc.students.trainfyre.security.infrastructure.config.SecurityConfiguration;
import es.codeurjc.students.trainfyre.users.application.port.out.AccountMailPort;
import es.codeurjc.students.trainfyre.users.application.port.out.LinkTokenPort;
import es.codeurjc.students.trainfyre.users.application.port.out.UserPort;
import es.codeurjc.students.trainfyre.users.application.service.AccountAttemptLimits;
import es.codeurjc.students.trainfyre.users.application.service.LoginService;
import es.codeurjc.students.trainfyre.users.application.service.RenewSessionService;
import es.codeurjc.students.trainfyre.users.application.service.RequestPasswordRecoveryService;
import es.codeurjc.students.trainfyre.users.application.service.ResetPasswordService;
import es.codeurjc.students.trainfyre.users.domain.User;
import es.codeurjc.students.trainfyre.users.infrastructure.adapter.in.web.response.TokenResponse;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import tools.jackson.databind.json.JsonMapper;

import java.time.Duration;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import static es.codeurjc.students.trainfyre.users.UserFixtures.CONFIRMED;
import static es.codeurjc.students.trainfyre.users.UserFixtures.TOKEN;
import static es.codeurjc.students.trainfyre.users.UserFixtures.TOKEN_HASH;
import static es.codeurjc.students.trainfyre.users.UserFixtures.passwordOf;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;
import static org.hamcrest.Matchers.matchesPattern;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoMoreInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(AuthController.class)
@Import({
        AccountAttemptLimits.class,
        CaffeineAttemptLimiter.class,
        LoginService.class,
        RenewSessionService.class,
        RequestPasswordRecoveryService.class,
        ResetPasswordService.class,
        UserExceptionHandler.class,
        SecurityConfiguration.class,
        JwtConfiguration.class,
        NimbusAccessTokenIssuer.class,
        AuthenticatedUserJwtConverter.class
})
class AuthControllerIntegrationTest {

    private static final UUID ID = UUID.fromString("123e4567-e89b-12d3-a456-426614174000");
    private static final EmailAddress PABLO = new EmailAddress("pablo@trainfyre.test");
    private static final String PASSWORD = "test-password-123";
    private static final Instant AN_HOUR_AGO = Instant.now().minus(Duration.ofHours(1)).truncatedTo(ChronoUnit.SECONDS);

    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private JsonMapper jsonMapper;
    @Value("${trainfyre.security.cors.allowed-origins}")
    private List<String> corsOrigins;
    @Autowired
    private AccessTokenIssuer accessTokenIssuer;
    @Autowired
    private JwtDecoder jwtDecoder;
    @Autowired
    private PasswordEncoder passwordEncoder;
    @MockitoBean
    private UserPort userPort;
    @MockitoBean
    private LinkTokenPort tokenPort;
    @MockitoBean
    private AccountMailPort mailPort;

    @Test
    void loginShouldBeginASessionNow() throws Exception {
        when(userPort.findByEmail(PABLO)).thenReturn(Optional.of(account()));

        Jwt token = tokenOf(mockMvc.perform(post("/api/v2/auth/login").contentType(MediaType.APPLICATION_JSON).content("""
                {"email": "pablo@trainfyre.test", "password": "%s"}""".formatted(PASSWORD))));

        assertThat(token.getClaimAsInstant("auth_time")).isCloseTo(Instant.now(), within(30, ChronoUnit.SECONDS));
    }

    @Test
    void refreshShouldGiveANewTokenOfTheSameSession() throws Exception {
        when(userPort.findById(ID, User.class)).thenReturn(account());

        Jwt token = tokenOf(refresh(AN_HOUR_AGO));

        assertThat(token.getSubject()).isEqualTo(ID.toString());
        assertThat(token.getClaimAsInstant("auth_time")).isEqualTo(AN_HOUR_AGO);
        assertThat(token.getExpiresAt()).isAfter(Instant.now().plus(Duration.ofMinutes(14)));
    }

    @Test
    void refreshShouldEndTheSessionsThatSignedInBeforeThePasswordChanged() throws Exception {
        User account = account();
        account.changePassword("new-hash", AN_HOUR_AGO.plusSeconds(60));
        when(userPort.findById(ID, User.class)).thenReturn(account);

        refresh(AN_HOUR_AGO)
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.detail").value("The session can no longer be renewed"));
    }

    @Test
    void refreshShouldNeedASession() throws Exception {
        mockMvc.perform(post("/api/v2/auth/refresh")).andExpect(status().isUnauthorized());
    }

    @Test
    void passwordRecoveryShouldAnswerTheSameWhetherTheAddressHasAnAccountOrNot() throws Exception {
        when(tokenPort.newToken()).thenReturn(TOKEN);
        when(userPort.findByEmail(PABLO)).thenReturn(Optional.of(account()));

        for (String email : List.of(PABLO.value(), "nobody@trainfyre.test")) {
            send("password-recovery", "{\"email\": \"" + email + "\"}")
                    .andExpect(status().isAccepted())
                    .andExpect(content().string(""));
        }

        verify(mailPort).sendPasswordRecovery(PABLO, TOKEN);
        verifyNoMoreInteractions(mailPort);
    }

    @Test
    void passwordResetShouldChangeThePasswordWithTheTokenOfTheLink() throws Exception {
        User account = account();
        account.requestPasswordRecovery(TOKEN_HASH, Instant.now());
        when(userPort.findByRecoveryTokenHash(TOKEN_HASH)).thenReturn(Optional.of(account));

        send("password-reset", "{\"token\": \"" + TOKEN + "\", \"password\": \"a-new-password-123\"}")
                .andExpect(status().isNoContent());

        verify(userPort).save(account);
        assertThat(passwordEncoder.matches("a-new-password-123", account.getPassword().hash())).isTrue();
    }

    @Test
    void passwordResetWithAnUnknownTokenShouldBeABadRequest() throws Exception {
        send("password-reset", "{\"token\": \"unknown\", \"password\": \"a-new-password-123\"}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").value("The recovery link is not valid or has expired"));
    }

    @Test
    void tooManyFailedSignInsShouldBeToldWithTheTimeToWait() throws Exception {
        String wrong = "{\"email\": \"tried@trainfyre.test\", \"password\": \"wrong\"}";
        for (int time = 0; time < 10; time++) send("login", wrong).andExpect(status().isUnauthorized());

        send("login", wrong)
                .andExpect(status().isTooManyRequests())
                .andExpect(header().string(HttpHeaders.RETRY_AFTER, matchesPattern("[1-9]\\d*")))
                .andExpect(jsonPath("$.detail").value("Too many attempts"));
    }

    /** A browser hides the headers of another origin, as the one of the development client, unless they are exposed. */
    @Test
    void theTimeToWaitShouldBeReadableFromTheClientOfAnotherOrigin() throws Exception {
        String origin = corsOrigins.getFirst();

        mockMvc.perform(post("/api/v2/auth/refresh").header(HttpHeaders.ORIGIN, origin))
                .andExpect(header().string(HttpHeaders.ACCESS_CONTROL_EXPOSE_HEADERS, HttpHeaders.RETRY_AFTER));
    }

    private ResultActions send(String action, String body) throws Exception {
        return mockMvc.perform(post("/api/v2/auth/" + action).contentType(MediaType.APPLICATION_JSON).content(body));
    }

    private ResultActions refresh(Instant signedInAt) throws Exception {
        String token = accessTokenIssuer.issue(new AuthenticatedUser(ID, Set.of(Role.USER)), signedInAt).value();
        return mockMvc.perform(post("/api/v2/auth/refresh").header(HttpHeaders.AUTHORIZATION, "Bearer " + token));
    }

    private Jwt tokenOf(ResultActions answer) throws Exception {
        String body = answer.andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        return jwtDecoder.decode(jsonMapper.readValue(body, TokenResponse.class).accessToken());
    }

    private User account() {
        return User.reconstitute(ID, 0L, PABLO, passwordOf(passwordEncoder.encode(PASSWORD)), Set.of(Role.USER), List.of(),
                CONFIRMED);
    }
}
