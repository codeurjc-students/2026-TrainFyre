package es.codeurjc.students.trainfyre.users.infrastructure.adapter.in.web;

import es.codeurjc.students.trainfyre.common.domain.EmailAddress;
import es.codeurjc.students.trainfyre.security.domain.AccessTokenIssuer;
import es.codeurjc.students.trainfyre.security.domain.AuthenticatedUser;
import es.codeurjc.students.trainfyre.security.domain.Role;
import es.codeurjc.students.trainfyre.security.infrastructure.adapter.in.jwt.AuthenticatedUserJwtConverter;
import es.codeurjc.students.trainfyre.security.infrastructure.adapter.out.jwt.NimbusAccessTokenIssuer;
import es.codeurjc.students.trainfyre.security.infrastructure.config.JwtConfiguration;
import es.codeurjc.students.trainfyre.security.infrastructure.config.SecurityConfiguration;
import es.codeurjc.students.trainfyre.users.application.service.AccountAttemptLimits;
import es.codeurjc.students.trainfyre.users.infrastructure.adapter.in.web.request.AlertSubscriptionRequest;
import es.codeurjc.students.trainfyre.users.infrastructure.adapter.in.web.request.UpdateUserRequest;
import es.codeurjc.students.trainfyre.users.infrastructure.adapter.in.web.response.UserResponse;
import es.codeurjc.students.trainfyre.users.infrastructure.adapter.in.web.response.UserCreatedResponse;
import es.codeurjc.students.trainfyre.users.application.port.out.AccountMailPort;
import es.codeurjc.students.trainfyre.users.application.port.out.LinkTokenPort;
import es.codeurjc.students.trainfyre.users.application.port.out.UserDeletionPublisherPort;
import es.codeurjc.students.trainfyre.users.application.port.out.UserPort;
import es.codeurjc.students.trainfyre.users.application.port.out.AccountMailPort.ConfirmationPurpose;
import es.codeurjc.students.trainfyre.users.application.service.ConfirmEmailService;
import es.codeurjc.students.trainfyre.users.application.service.CreateUserService;
import es.codeurjc.students.trainfyre.users.application.service.ResendEmailConfirmationService;
import es.codeurjc.students.trainfyre.users.domain.LinkToken;
import es.codeurjc.students.trainfyre.users.application.service.GetUserByIdService;
import es.codeurjc.students.trainfyre.users.application.service.UpdateUserService;
import es.codeurjc.students.trainfyre.users.application.service.CurrentPasswordCheck;
import es.codeurjc.students.trainfyre.users.application.service.DeleteUserService;
import es.codeurjc.students.trainfyre.users.domain.AlertSubscription;
import es.codeurjc.students.trainfyre.users.domain.User;
import es.codeurjc.students.trainfyre.users.domain.UserDetails;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import tools.jackson.databind.json.JsonMapper;

import java.time.DayOfWeek;
import java.time.Instant;
import java.util.*;

import static es.codeurjc.students.trainfyre.users.AlertSubscriptionTestBuilder.anAlertSubscription;
import static es.codeurjc.students.trainfyre.users.UserFixtures.CONFIRMED;
import static es.codeurjc.students.trainfyre.users.UserFixtures.CURRENT_PASSWORD;
import static es.codeurjc.students.trainfyre.users.UserFixtures.passwordOf;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(UserController.class)
@Import({
        CreateUserService.class,
        ConfirmEmailService.class,
        ResendEmailConfirmationService.class,
        GetUserByIdService.class,
        UpdateUserService.class,
        DeleteUserService.class,
        CurrentPasswordCheck.class,
        UserExceptionHandler.class,
        SecurityConfiguration.class,
        JwtConfiguration.class,
        NimbusAccessTokenIssuer.class,
        AuthenticatedUserJwtConverter.class
})

class UserControllerIntegrationTest {

    private static final EmailAddress PABLO = new EmailAddress("pablo@trainfyre.test");
    private static final EmailAddress ORIGINAL_EMAIL = new EmailAddress("original@trainfyre.test");

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JsonMapper objectMapper;

    @Autowired
    private AccessTokenIssuer accessTokenIssuer;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @MockitoBean
    private AccountAttemptLimits limits;
    @MockitoBean
    private UserPort userPort;

    @MockitoBean
    private UserDeletionPublisherPort deletionPublisher;

    @MockitoBean
    private LinkTokenPort tokenPort;

    @MockitoBean
    private AccountMailPort mailPort;

    @BeforeEach
    void setUp() {
        when(tokenPort.newToken()).thenReturn("confirmation-token");
    }

    private String bearer(UUID userId) {
        var user = new AuthenticatedUser(userId, Set.of(Role.USER));
        return "Bearer " + accessTokenIssuer.issue(user, Instant.now()).value();
    }

    @Test
    void createShouldSaveUserAndReturnItsIdUsingRealService() throws Exception {
        String response = mockMvc.perform(post("/api/v2/users")
                        .contentType(MediaType.APPLICATION_JSON)
                        .accept(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "email": "pablo@trainfyre.test",
                                  "password": "test-password-123"
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(content().contentTypeCompatibleWith(
                        MediaType.APPLICATION_JSON
                ))
                .andReturn()
                .getResponse()
                .getContentAsString();

        UUID returnedId = objectMapper.readValue(response, UserCreatedResponse.class).id();

        var userCaptor = ArgumentCaptor.forClass(User.class);

        verify(userPort).save(userCaptor.capture());

        var savedUser = userCaptor.getValue();

        assertThat(returnedId).isNotNull();
        assertThat(savedUser.getId()).isEqualTo(returnedId);
        assertThat(savedUser.getEmail()).isEqualTo(PABLO);
        assertThat(passwordEncoder.matches("test-password-123", savedUser.getPassword().hash())).isTrue();
        assertThat(savedUser.getRoles()).containsExactly(Role.USER);
        assertThat(savedUser.getVersion()).isNull();
        assertThat(savedUser.getAlertSubscriptions()).isEmpty();
    }

    @ParameterizedTest(name = "[{index}] subscriptions={0}")
    @ValueSource(ints = {0, 1, 2})
    void getByIdShouldReturnUserDetailsUsingRealService(int subscriptionCount) throws Exception {
        UUID id = UUID.fromString("123e4567-e89b-12d3-a456-426614174000");

        var subscriptions = new ArrayList<AlertSubscription>();

        for (int i = 0; i < subscriptionCount; i++) {
            subscriptions.add(anAlertSubscription().withLines((long) i + 1, (long) i + 10).withDays(DayOfWeek.MONDAY, DayOfWeek.WEDNESDAY).build());
        }

        var user = User.reconstitute(
                id,
                3L,
                PABLO,
                passwordOf("encoded-password"),
                Set.of(Role.USER),
                subscriptions,
                CONFIRMED
        );

        when(userPort.findById(id, User.class)).thenReturn(user);

        String response = mockMvc.perform(get("/api/v2/users/{id}", id)
                        .header(HttpHeaders.AUTHORIZATION, bearer(id))
                        .accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(
                        MediaType.APPLICATION_JSON
                ))
                .andExpect(jsonPath("$.email").value("pablo@trainfyre.test"))
                .andExpect(jsonPath("$.alertSubscriptions").isArray())
                .andExpect(jsonPath("$.alertSubscriptions.length()")
                        .value(subscriptionCount))
                .andExpect(jsonPath("$.password").doesNotExist())
                .andExpect(jsonPath("$.id").doesNotExist())
                .andExpect(jsonPath("$.version").doesNotExist())
                .andReturn()
                .getResponse()
                .getContentAsString();

        var expectedDetails = new UserDetails(PABLO, subscriptions, Set.of(Role.USER), true, null);

        assertThat(objectMapper.readTree(response))
                .isEqualTo(objectMapper.readTree(
                        objectMapper.writeValueAsString(UserResponse.from(expectedDetails))
                ));

        verify(userPort).findById(id, User.class);
    }

    @ParameterizedTest(name = "[{index}] {0}")
    @ValueSource(strings = {
            "updated email",
            "updated password",
            "added subscriptions",
            "removed subscription",
            "removed all subscriptions",
            "combined changes",
            "updated email with empty subscription lists"
    })
    void updateShouldSaveExpectedChangesUsingRealService(
            String scenario
    ) throws Exception {
        UUID id = UUID.fromString("123e4567-e89b-12d3-a456-426614174000");

        var first = updateSubscription(1L);
        var second = updateSubscription(2L);
        var third = updateSubscription(3L);
        var fourth = updateSubscription(4L);

        var user = User.reconstitute(
                id,
                3L,
                ORIGINAL_EMAIL,
                passwordOf(passwordEncoder.encode(CURRENT_PASSWORD)),
                Set.of(Role.USER),
                List.of(first, second),
                CONFIRMED
        );

        String email = null;
        String password = null;
        List<AlertSubscription> subscriptionsToAdd = null;
        List<AlertSubscription> subscriptionsToDelete = null;

        String expectedEmail = "original@trainfyre.test";
        String expectedPassword = CURRENT_PASSWORD;
        List<AlertSubscription> expectedSubscriptions = List.of(first, second);

        switch (scenario) {
            case "updated email" -> {
                email = "updated@trainfyre.test";
            }
            case "updated password" -> {
                password = "updated-password-123";
                expectedPassword = password;
            }
            case "added subscriptions" -> {
                subscriptionsToAdd = List.of(third, fourth);
                expectedSubscriptions = List.of(first, second, third, fourth);
            }
            case "removed subscription" -> {
                subscriptionsToDelete = List.of(first);
                expectedSubscriptions = List.of(second);
            }
            case "removed all subscriptions" -> {
                subscriptionsToDelete = List.of(first, second);
                expectedSubscriptions = List.of();
            }
            case "combined changes" -> {
                email = "updated@trainfyre.test";
                password = "updated-password-123";
                subscriptionsToAdd = List.of(third, fourth);
                subscriptionsToDelete = List.of(first);
                expectedPassword = password;
                expectedSubscriptions = List.of(second, third, fourth);
            }
            case "updated email with empty subscription lists" -> {
                email = "updated@trainfyre.test";
                subscriptionsToAdd = List.of();
                subscriptionsToDelete = List.of();
            }
            default -> throw new AssertionError(
                    "Unexpected scenario: " + scenario
            );
        }

        var request = new UpdateUserRequest(
                email,
                password,
                email == null && password == null ? null : CURRENT_PASSWORD,
                toRequests(subscriptionsToAdd),
                toRequests(subscriptionsToDelete)
        );

        when(userPort.findById(id, User.class)).thenReturn(user);

        mockMvc.perform(put("/api/v2/users/{id}", id)
                        .header(HttpHeaders.AUTHORIZATION, bearer(id))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isNoContent())
                .andExpect(content().string(""));

        var userCaptor = ArgumentCaptor.forClass(User.class);

        verify(userPort).findById(id, User.class);
        verify(userPort).save(userCaptor.capture());

        var savedUser = userCaptor.getValue();

        assertThat(savedUser.getId()).isEqualTo(id);
        assertThat(savedUser.getVersion()).isEqualTo(3L);
        // A confirmed account keeps its address until the new one is confirmed.
        assertThat(savedUser.getEmail().value()).isEqualTo(expectedEmail);
        if (email != null) {
            assertThat(savedUser.getVerification().pending().email().value()).isEqualTo(email);
        }
        assertThat(passwordEncoder.matches(expectedPassword, savedUser.getPassword().hash())).isTrue();
        assertThat(savedUser.getAlertSubscriptions())
                .containsExactlyElementsOf(expectedSubscriptions);
    }

    private static List<AlertSubscriptionRequest> toRequests(List<AlertSubscription> subscriptions) {
        if (subscriptions == null) {
            return null;
        }
        return subscriptions.stream()
                .map(subscription -> new AlertSubscriptionRequest(
                        subscription.lines(),
                        subscription.startTime(),
                        subscription.endTime(),
                        subscription.zone(),
                        subscription.daysOfTheWeek(),
                        subscription.expiration()))
                .toList();
    }

    @ParameterizedTest(name = "{0}")
    @CsvSource(delimiter = '|', value = {
            "no lines                  | []  | 08:00 | 10:00 | Europe/Madrid",
            "window crossing midnight  | [1] | 22:00 | 02:00 | Europe/Madrid",
            "fixed offset as the zone  | [1] | 08:00 | 10:00 | +02:00",
            "unknown zone              | [1] | 08:00 | 10:00 | Mars/Olympus"
    })
    void updateWithInvalidSubscriptionIsABadRequest(String scenario, String lines, String start, String end,
                                                    String zone) throws Exception {
        UUID id = UUID.randomUUID();

        mockMvc.perform(put("/api/v2/users/{id}", id)
                        .header(HttpHeaders.AUTHORIZATION, bearer(id))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "alertSubscriptionListToAdd": [{
                                    "lines": %s,
                                    "startTime": "%s",
                                    "endTime": "%s",
                                    "zone": "%s",
                                    "daysOfTheWeek": ["MONDAY"],
                                    "expiration": "2026-11-19T08:00:00Z"
                                  }]
                                }
                                """.formatted(lines, start, end, zone)))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(userPort);
    }

    private AlertSubscription updateSubscription(long lineId) {
        return anAlertSubscription().withLines(lineId).withDays(DayOfWeek.MONDAY, DayOfWeek.WEDNESDAY).build();
    }

    @Test
    void deleteShouldDeleteUserAndReturnNoContentUsingRealService()
            throws Exception {
        UUID id = UUID.fromString(
                "123e4567-e89b-12d3-a456-426614174000"
        );

        givenAnAccountWithTheCurrentPassword(id);

        mockMvc.perform(delete("/api/v2/users/{id}", id)
                        .header(HttpHeaders.AUTHORIZATION, bearer(id))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"currentPassword": "current-password"}"""))
                .andExpect(status().isNoContent())
                .andExpect(content().string(""));

        verify(userPort).delete(id);
    }

    @Test
    void deleteWithAnotherPasswordIsForbiddenAndKeepsTheAccount() throws Exception {
        UUID id = UUID.randomUUID();
        givenAnAccountWithTheCurrentPassword(id);

        mockMvc.perform(delete("/api/v2/users/{id}", id)
                        .header(HttpHeaders.AUTHORIZATION, bearer(id))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"currentPassword": "another-password"}"""))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.detail").value("The current password is not correct"));

        verify(userPort, never()).delete(any());
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "{}", "{\"currentPassword\": \" \"}"})
    void deleteWithoutThePasswordIsABadRequest(String body) throws Exception {
        UUID id = UUID.randomUUID();

        mockMvc.perform(delete("/api/v2/users/{id}", id)
                        .header(HttpHeaders.AUTHORIZATION, bearer(id))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(userPort);
    }

    private void givenAnAccountWithTheCurrentPassword(UUID id) {
        when(userPort.findById(id, User.class)).thenReturn(User.reconstitute(id, 3L, ORIGINAL_EMAIL,
                passwordOf(passwordEncoder.encode(CURRENT_PASSWORD)), Set.of(Role.USER), List.of(), CONFIRMED));
    }

    @Test
    void requestsWithoutTokenAreUnauthorized() throws Exception {
        UUID id = UUID.randomUUID();

        mockMvc.perform(get("/api/v2/users/{id}", id))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(delete("/api/v2/users/{id}", id))
                .andExpect(status().isUnauthorized());

        verifyNoInteractions(userPort);
    }

    @Test
    void requestsWithMalformedTokenAreUnauthorized() throws Exception {
        mockMvc.perform(get("/api/v2/users/{id}", UUID.randomUUID())
                        .header(HttpHeaders.AUTHORIZATION, "Bearer not-a-jwt"))
                .andExpect(status().isUnauthorized());

        verifyNoInteractions(userPort);
    }

    @Test
    void userCannotReadAnotherUser() throws Exception {
        UUID owner = UUID.randomUUID();
        UUID attacker = UUID.randomUUID();

        mockMvc.perform(get("/api/v2/users/{id}", owner)
                        .header(HttpHeaders.AUTHORIZATION, bearer(attacker)))
                .andExpect(status().isForbidden());

        verifyNoInteractions(userPort);
    }

    @Test
    void userCannotUpdateAnotherUser() throws Exception {
        UUID owner = UUID.randomUUID();
        UUID attacker = UUID.randomUUID();

        mockMvc.perform(put("/api/v2/users/{id}", owner)
                        .header(HttpHeaders.AUTHORIZATION, bearer(attacker))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "email": "hijacked@trainfyre.test",
                                  "currentPassword": "current-password"
                                }
                                """))
                .andExpect(status().isForbidden());

        verifyNoInteractions(userPort);
    }

    @Test
    void userCannotDeleteAnotherUser() throws Exception {
        UUID owner = UUID.randomUUID();
        UUID attacker = UUID.randomUUID();

        mockMvc.perform(delete("/api/v2/users/{id}", owner)
                        .header(HttpHeaders.AUTHORIZATION, bearer(attacker))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"currentPassword": "current-password"}"""))
                .andExpect(status().isForbidden());

        verifyNoInteractions(userPort);
    }

    @Test
    void updateWithoutModificationsIsABadRequest() throws Exception {
        UUID id = UUID.randomUUID();

        mockMvc.perform(put("/api/v2/users/{id}", id)
                        .header(HttpHeaders.AUTHORIZATION, bearer(id))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(userPort);
    }

    @Test
    void createRejectsWeakPassword() throws Exception {
        mockMvc.perform(post("/api/v2/users")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "email": "pablo@trainfyre.test",
                                  "password": "short"
                                }
                                """))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(userPort);
    }

    @ParameterizedTest(name = "[{index}] authenticatedUserId={0}")
    @ValueSource(strings = {
            "123e4567-e89b-12d3-a456-426614174000",
            "123e4567-e89b-12d3-a456-426614174001"
    })
    void updateMeShouldUpdateAuthenticatedUserUsingRealService(
            String authenticatedUserId
    ) throws Exception {
        UUID id = UUID.fromString(authenticatedUserId);

        var subscription = updateSubscription(1L);

        var user = User.reconstitute(
                id,
                3L,
                ORIGINAL_EMAIL,
                passwordOf(passwordEncoder.encode(CURRENT_PASSWORD)),
                Set.of(Role.USER),
                List.of(subscription),
                CONFIRMED
        );

        var request = new UpdateUserRequest(
                "updated@trainfyre.test",
                null,
                CURRENT_PASSWORD,
                null,
                null
        );

        when(userPort.findById(id, User.class)).thenReturn(user);

        mockMvc.perform(put("/api/v2/users/me")
                        .header(HttpHeaders.AUTHORIZATION, bearer(id))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isNoContent())
                .andExpect(content().string(""));

        var userCaptor = ArgumentCaptor.forClass(User.class);

        verify(userPort).findById(id, User.class);
        verify(userPort).save(userCaptor.capture());

        var savedUser = userCaptor.getValue();

        assertThat(savedUser.getId()).isEqualTo(id);
        assertThat(savedUser.getVersion()).isEqualTo(3L);
        assertThat(savedUser.getEmail()).isEqualTo(ORIGINAL_EMAIL);
        assertThat(savedUser.getVerification().pending().email().value()).isEqualTo("updated@trainfyre.test");
        assertThat(savedUser.getPassword()).isEqualTo(user.getPassword());
        assertThat(savedUser.getRoles()).containsExactly(Role.USER);
        assertThat(savedUser.getAlertSubscriptions())
                .containsExactly(subscription);
    }

    @Test
    void updateMeWithAnotherCurrentPasswordIsForbiddenAndChangesNothing() throws Exception {
        UUID id = UUID.randomUUID();
        givenAnAccountWithTheCurrentPassword(id);

        mockMvc.perform(put("/api/v2/users/me")
                        .header(HttpHeaders.AUTHORIZATION, bearer(id))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"password": "a-new-password-123", "currentPassword": "another-password"}"""))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.detail").value("The current password is not correct"));

        verify(userPort, never()).save(any(User.class));
    }

    @Test
    void updateMeWithoutTokenIsUnauthorized() throws Exception {
        var request = new UpdateUserRequest(
                "updated@trainfyre.test",
                null,
                CURRENT_PASSWORD,
                null,
                null
        );

        mockMvc.perform(put("/api/v2/users/me")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isUnauthorized());

        verifyNoInteractions(userPort);
    }

    @Test
    void updateMeWithMalformedTokenIsUnauthorized() throws Exception {
        var request = new UpdateUserRequest(
                "updated@trainfyre.test",
                null,
                CURRENT_PASSWORD,
                null,
                null
        );

        mockMvc.perform(put("/api/v2/users/me")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer not-a-jwt")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isUnauthorized());

        verifyNoInteractions(userPort);
    }

    @Test
    void updateMeWithoutModificationsIsABadRequest() throws Exception {
        UUID id = UUID.fromString("123e4567-e89b-12d3-a456-426614174000");

        mockMvc.perform(put("/api/v2/users/me")
                        .header(HttpHeaders.AUTHORIZATION, bearer(id))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(userPort);
    }

    @ParameterizedTest(name = "[{index}] authenticatedUserId={0}")
    @ValueSource(strings = {
            "123e4567-e89b-12d3-a456-426614174000",
            "123e4567-e89b-12d3-a456-426614174001"
    })
    void getMeShouldReturnAuthenticatedUserDetailsUsingRealService(
            String authenticatedUserId
    ) throws Exception {
        UUID id = UUID.fromString(authenticatedUserId);

        var subscriptions = List.of(updateSubscription(1L));

        var user = User.reconstitute(
                id,
                3L,
                PABLO,
                passwordOf("encoded-password"),
                Set.of(Role.USER),
                subscriptions,
                CONFIRMED
        );

        when(userPort.findById(id, User.class)).thenReturn(user);

        String response = mockMvc.perform(get("/api/v2/users/me")
                        .header(HttpHeaders.AUTHORIZATION, bearer(id))
                        .accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(
                        MediaType.APPLICATION_JSON
                ))
                .andExpect(jsonPath("$.email").value("pablo@trainfyre.test"))
                .andExpect(jsonPath("$.alertSubscriptions").isArray())
                .andExpect(jsonPath("$.alertSubscriptions.length()").value(1))
                .andExpect(jsonPath("$.password").doesNotExist())
                .andExpect(jsonPath("$.roles").isArray())
                .andExpect(jsonPath("$.id").doesNotExist())
                .andExpect(jsonPath("$.version").doesNotExist())
                .andReturn()
                .getResponse()
                .getContentAsString();

        var expectedDetails = new UserDetails(PABLO, subscriptions, Set.of(Role.USER), true, null);

        assertThat(objectMapper.readTree(response))
                .isEqualTo(objectMapper.readTree(
                        objectMapper.writeValueAsString(UserResponse.from(expectedDetails))
                ));

        verify(userPort).findById(id, User.class);
    }

    @Test
    void getMeWithoutTokenIsUnauthorized() throws Exception {
        mockMvc.perform(get("/api/v2/users/me")
                        .accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isUnauthorized());

        verifyNoInteractions(userPort);
    }

    @Test
    void getMeWithMalformedTokenIsUnauthorized() throws Exception {
        mockMvc.perform(get("/api/v2/users/me")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer not-a-jwt")
                        .accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isUnauthorized());

        verifyNoInteractions(userPort);
    }


    @Test
    void confirmEmailWithoutSessionLetsTheAccountReceiveAlerts() throws Exception {
        var user = User.register(PABLO, "encoded-password", LinkToken.hashOf("link-token"),
                Instant.now().minusSeconds(60));
        when(userPort.findByPendingTokenHash(LinkToken.hashOf("link-token"))).thenReturn(Optional.of(user));

        mockMvc.perform(post("/api/v2/users/email-confirmation")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"token": "link-token"}
                                """))
                .andExpect(status().isNoContent());

        verify(userPort).save(user);
        assertThat(user.canReceiveAlerts()).isTrue();
    }

    @Test
    void confirmEmailWithAnUnknownTokenIsABadRequest() throws Exception {
        when(userPort.findByPendingTokenHash(any())).thenReturn(Optional.empty());

        mockMvc.perform(post("/api/v2/users/email-confirmation")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"token": "unknown-token"}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").value("The confirmation link is not valid or has expired"));
    }

    @Test
    void createWithAnEmailAnotherAccountHasIsAConflict() throws Exception {
        when(userPort.existsByEmail(PABLO)).thenReturn(true);

        mockMvc.perform(post("/api/v2/users")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "email": "pablo@trainfyre.test",
                                  "password": "test-password-123"
                                }
                                """))
                .andExpect(status().isConflict());

        verifyNoInteractions(mailPort);
    }

    @Test
    void resendConfirmationEmailForMeSendsANewLink() throws Exception {
        var user = User.register(PABLO, "encoded-password", LinkToken.hashOf("old-token"),
                Instant.now().minusSeconds(60));
        when(userPort.findById(user.getId(), User.class)).thenReturn(user);

        mockMvc.perform(post("/api/v2/users/me/confirmation-email")
                        .header(HttpHeaders.AUTHORIZATION, bearer(user.getId())))
                .andExpect(status().isAccepted());

        verify(mailPort).sendEmailConfirmation(PABLO, "confirmation-token", ConfirmationPurpose.NEW_ACCOUNT);
    }

    @Test
    void resendConfirmationEmailOfAnotherUserIsForbidden() throws Exception {
        mockMvc.perform(post("/api/v2/users/{id}/confirmation-email", UUID.randomUUID())
                        .header(HttpHeaders.AUTHORIZATION, bearer(UUID.randomUUID())))
                .andExpect(status().isForbidden());

        verifyNoInteractions(mailPort);
    }

    @Test
    void getShowsWhetherTheEmailIsConfirmed() throws Exception {
        var user = User.register(PABLO, "encoded-password", LinkToken.hashOf("token"), Instant.now());
        when(userPort.findById(user.getId(), User.class)).thenReturn(user);

        mockMvc.perform(get("/api/v2/users/me").header(HttpHeaders.AUTHORIZATION, bearer(user.getId())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.emailConfirmed").value(false))
                .andExpect(jsonPath("$.pendingEmail").isEmpty());
    }

}
