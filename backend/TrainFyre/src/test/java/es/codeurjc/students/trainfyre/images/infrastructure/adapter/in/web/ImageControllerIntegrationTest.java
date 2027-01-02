package es.codeurjc.students.trainfyre.images.infrastructure.adapter.in.web;

import es.codeurjc.students.trainfyre.images.application.port.out.AccountPort;
import es.codeurjc.students.trainfyre.images.application.port.out.ImagePort;
import es.codeurjc.students.trainfyre.images.application.service.DeleteUserAvatarService;
import es.codeurjc.students.trainfyre.images.application.service.FindUserAvatarService;
import es.codeurjc.students.trainfyre.images.application.service.UploadUserAvatarService;
import es.codeurjc.students.trainfyre.images.domain.Image;
import es.codeurjc.students.trainfyre.security.domain.AccessTokenIssuer;
import es.codeurjc.students.trainfyre.security.domain.AuthenticatedUser;
import es.codeurjc.students.trainfyre.security.domain.Role;
import es.codeurjc.students.trainfyre.security.infrastructure.adapter.in.jwt.AuthenticatedUserJwtConverter;
import es.codeurjc.students.trainfyre.security.infrastructure.adapter.out.jwt.NimbusAccessTokenIssuer;
import es.codeurjc.students.trainfyre.security.infrastructure.config.JwtConfiguration;
import es.codeurjc.students.trainfyre.security.infrastructure.config.SecurityConfiguration;
import jakarta.servlet.MultipartConfigElement;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.mockito.ArgumentCaptor;
import org.springframework.boot.autoconfigure.ImportAutoConfiguration;
import org.springframework.boot.servlet.autoconfigure.MultipartAutoConfiguration;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.util.unit.DataSize;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockMultipartHttpServletRequestBuilder;

import java.io.ByteArrayInputStream;
import java.time.Instant;
import java.util.Arrays;
import java.util.HexFormat;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;


@WebMvcTest(ImageController.class)
@ImportAutoConfiguration(MultipartAutoConfiguration.class)
@Import({
        DeleteUserAvatarService.class,
        FindUserAvatarService.class,
        UploadUserAvatarService.class,
        SecurityConfiguration.class,
        JwtConfiguration.class,
        NimbusAccessTokenIssuer.class,
        AuthenticatedUserJwtConverter.class
})
class ImageControllerIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private MultipartConfigElement multipart;

    @Autowired
    private AccessTokenIssuer accessTokenIssuer;

    @MockitoBean
    private ImagePort imagePort;

    @MockitoBean
    private AccountPort accountPort;

    @BeforeEach
    void givenThatTheAccountsExist() {
        when(accountPort.exists(any())).thenReturn(true);
    }

    private static final UUID USER_ID = UUID.fromString("00000000-0000-0000-0000-000000000001");
    private static final byte[] IMAGE_CONTENT = HexFormat.of().parseHex("89504E470D0A1A0A0000000D49484452");
    private static final String IMAGE_CONTENT_TYPE = "image/png";

    private String bearer(UUID userId) {
        var user = new AuthenticatedUser(userId, Set.of(Role.USER));
        return "Bearer " + accessTokenIssuer.issue(user, Instant.now()).value();
    }

    private String bearerAdmin(UUID userId) {
        var user = new AuthenticatedUser(userId, Set.of(Role.ADMIN));
        return "Bearer " + accessTokenIssuer.issue(user, Instant.now()).value();
    }

    private MockMultipartHttpServletRequestBuilder multipartPut(UUID imageId, MockMultipartFile file) {
        return multipart("/api/v2/avatars/{id}", imageId)
                .file(file)
                .with(request -> {
                    request.setMethod("PUT");
                    return request;
                });
    }

    private MockMultipartHttpServletRequestBuilder multipartPutMe(MockMultipartFile file) {
        return multipart("/api/v2/avatars/me")
                .file(file)
                .with(request -> {
                    request.setMethod("PUT");
                    return request;
                });
    }

    @Test
    void shouldUploadAvatarAndReturnNoContentWhenUserIsOwner() throws Exception {
        MockMultipartFile file = new MockMultipartFile(
                "file",
                "avatar.png",
                IMAGE_CONTENT_TYPE,
                IMAGE_CONTENT
        );

        mockMvc.perform(multipartPut(USER_ID, file)
                        .header(HttpHeaders.AUTHORIZATION, bearer(USER_ID)))
                .andExpect(status().isNoContent())
                .andExpect(content().string(""));

        ArgumentCaptor<Image> captor = ArgumentCaptor.forClass(Image.class);
        verify(imagePort).save(captor.capture());

        Image savedImage = captor.getValue();
        assertThat(savedImage.uuid()).isEqualTo(USER_ID);
        assertThat(savedImage.contentType()).isEqualTo(IMAGE_CONTENT_TYPE);
        assertThat(savedImage.contentLength()).isEqualTo(IMAGE_CONTENT.length);
    }

    @Test
    void shouldKeepTheTypeThatTheContentHasAndNotTheOneOfTheRequest() throws Exception {
        mockMvc.perform(multipartPut(USER_ID, new MockMultipartFile("file", "avatar.html", "text/html", IMAGE_CONTENT))
                        .header(HttpHeaders.AUTHORIZATION, bearer(USER_ID)))
                .andExpect(status().isNoContent());

        ArgumentCaptor<Image> captor = ArgumentCaptor.forClass(Image.class);
        verify(imagePort).save(captor.capture());
        assertThat(captor.getValue().contentType()).isEqualTo("image/png");
        assertThat(captor.getValue().content().readAllBytes()).isEqualTo(IMAGE_CONTENT);
    }

    @Test
    void shouldRejectAFileThatIsNotAPictureAlthoughItSaysThatItIs() throws Exception {
        mockMvc.perform(multipartPut(USER_ID, new MockMultipartFile("file", "avatar.png", "image/png", "<html></html>".getBytes()))
                        .header(HttpHeaders.AUTHORIZATION, bearer(USER_ID)))
                .andExpect(status().isUnsupportedMediaType())
                .andExpect(content().contentTypeCompatibleWith("application/problem+json"));

        verifyNoInteractions(imagePort);
    }

    /** The size that the web client announces; the whole request has some bytes more. */
    @Test
    void shouldAcceptFilesOfTwoMegabytes() {
        assertThat(DataSize.ofBytes(multipart.getMaxFileSize())).isEqualTo(DataSize.ofMegabytes(2));
        assertThat(multipart.getMaxRequestSize()).isGreaterThan(multipart.getMaxFileSize());
    }

    @Test
    void shouldUploadAvatarAndReturnNoContentWhenUserIsAdmin() throws Exception {
        UUID imageOwnerId = UUID.randomUUID();
        MockMultipartFile file = new MockMultipartFile(
                "file",
                "avatar.png",
                IMAGE_CONTENT_TYPE,
                IMAGE_CONTENT
        );

        mockMvc.perform(multipartPut(imageOwnerId, file)
                        .header(HttpHeaders.AUTHORIZATION, bearerAdmin(USER_ID)))
                .andExpect(status().isNoContent())
                .andExpect(content().string(""));

        ArgumentCaptor<Image> captor = ArgumentCaptor.forClass(Image.class);
        verify(imagePort).save(captor.capture());

        Image savedImage = captor.getValue();
        assertThat(savedImage.uuid()).isEqualTo(imageOwnerId);
    }

    @Test
    void shouldUploadOwnAvatarAndReturnNoContentWhenUsingMeEndpoint() throws Exception {
        MockMultipartFile file = new MockMultipartFile(
                "file",
                "avatar.png",
                IMAGE_CONTENT_TYPE,
                IMAGE_CONTENT
        );

        mockMvc.perform(multipartPutMe(file)
                        .header(HttpHeaders.AUTHORIZATION, bearer(USER_ID)))
                .andExpect(status().isNoContent())
                .andExpect(content().string(""));

        ArgumentCaptor<Image> captor = ArgumentCaptor.forClass(Image.class);
        verify(imagePort).save(captor.capture());

        Image savedImage = captor.getValue();
        assertThat(savedImage.uuid()).isEqualTo(USER_ID);
        assertThat(savedImage.contentType()).isEqualTo(IMAGE_CONTENT_TYPE);
        assertThat(savedImage.contentLength()).isEqualTo(IMAGE_CONTENT.length);
    }

    @Test
    void shouldRejectMeEndpointRequestWithoutToken() throws Exception {
        MockMultipartFile file = new MockMultipartFile(
                "file",
                "avatar.png",
                IMAGE_CONTENT_TYPE,
                IMAGE_CONTENT
        );

        mockMvc.perform(multipartPutMe(file))
                .andExpect(status().isUnauthorized());

        verifyNoInteractions(imagePort);
    }

    @Test
    void shouldRejectMeEndpointRequestWithMalformedToken() throws Exception {
        MockMultipartFile file = new MockMultipartFile(
                "file",
                "avatar.png",
                IMAGE_CONTENT_TYPE,
                IMAGE_CONTENT
        );

        mockMvc.perform(multipartPutMe(file)
                        .header(HttpHeaders.AUTHORIZATION, "******"))
                .andExpect(status().isUnauthorized());

        verifyNoInteractions(imagePort);
    }

    @Test
    void shouldRejectEmptyFileWithBadRequestForMeEndpoint() throws Exception {
        MockMultipartFile emptyFile = new MockMultipartFile(
                "file",
                "empty.png",
                IMAGE_CONTENT_TYPE,
                new byte[0]
        );

        mockMvc.perform(multipartPutMe(emptyFile)
                        .header(HttpHeaders.AUTHORIZATION, bearer(USER_ID)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").value("image file cannot be empty"));

        verifyNoInteractions(imagePort);
    }

    @Test
    void shouldRejectMissingFileParameterForMeEndpoint() throws Exception {
        mockMvc.perform(put("/api/v2/avatars/me")
                        .header(HttpHeaders.AUTHORIZATION, bearer(USER_ID)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").value("A file is required"));

        verifyNoInteractions(imagePort);
    }

    @Test
    void shouldPropagateExceptionWhenSavingMeAvatarFails() {
        doThrow(new RuntimeException("Storage failure")).when(imagePort).save(any(Image.class));

        MockMultipartFile file = new MockMultipartFile(
                "file",
                "avatar.png",
                IMAGE_CONTENT_TYPE,
                IMAGE_CONTENT
        );

        assertThatThrownBy(() -> mockMvc.perform(multipartPutMe(file)
                        .header(HttpHeaders.AUTHORIZATION, bearer(USER_ID))))
                .hasCause(new RuntimeException("Storage failure"));
    }

    @Test
    void shouldAnswerForbiddenWhenUserIsNotOwnerAndNotAdmin() throws Exception {
        UUID imageOwnerId = UUID.randomUUID();
        UUID attackerId = UUID.randomUUID();
        MockMultipartFile file = new MockMultipartFile(
                "file",
                "avatar.png",
                IMAGE_CONTENT_TYPE,
                IMAGE_CONTENT
        );

        mockMvc.perform(multipartPut(imageOwnerId, file)
                        .header(HttpHeaders.AUTHORIZATION, bearer(attackerId)))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.detail").value("Access denied"));

        verifyNoInteractions(imagePort);
    }

    @Test
    void shouldRejectRequestWithoutToken() throws Exception {
        MockMultipartFile file = new MockMultipartFile(
                "file",
                "avatar.png",
                IMAGE_CONTENT_TYPE,
                IMAGE_CONTENT
        );

        mockMvc.perform(multipartPut(USER_ID, file))
                .andExpect(status().isUnauthorized());

        verifyNoInteractions(imagePort);
    }

    @Test
    void shouldRejectRequestWithMalformedToken() throws Exception {
        MockMultipartFile file = new MockMultipartFile(
                "file",
                "avatar.png",
                IMAGE_CONTENT_TYPE,
                IMAGE_CONTENT
        );

        mockMvc.perform(multipartPut(USER_ID, file)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer not-a-jwt"))
                .andExpect(status().isUnauthorized());

        verifyNoInteractions(imagePort);
    }

    @Test
    void shouldRejectEmptyFileWithBadRequest() throws Exception {
        MockMultipartFile emptyFile = new MockMultipartFile(
                "file",
                "empty.png",
                IMAGE_CONTENT_TYPE,
                new byte[0]
        );

        mockMvc.perform(multipartPut(USER_ID, emptyFile)
                        .header(HttpHeaders.AUTHORIZATION, bearer(USER_ID)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").value("image file cannot be empty"));

        verifyNoInteractions(imagePort);
    }

    @Test
    void shouldRejectMissingFileParameter() throws Exception {
        mockMvc.perform(put("/api/v2/avatars/{id}", USER_ID)
                        .header(HttpHeaders.AUTHORIZATION, bearer(USER_ID)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").value("A file is required"));

        verifyNoInteractions(imagePort);
    }

    @ParameterizedTest(name = "[{index}] contentType={0}")
    @CsvSource({"image/jpeg, FFD8FFE000104A4649460001", "image/webp, 524946462400000057454250"})
    void shouldUploadAvatarWithDifferentImageFormats(String contentType, String firstBytes) throws Exception {
        MockMultipartFile file = new MockMultipartFile(
                "file",
                "avatar." + contentType.split("/")[1],
                contentType,
                HexFormat.of().parseHex(firstBytes)
        );

        mockMvc.perform(multipartPut(USER_ID, file)
                        .header(HttpHeaders.AUTHORIZATION, bearer(USER_ID)))
                .andExpect(status().isNoContent());

        ArgumentCaptor<Image> captor = ArgumentCaptor.forClass(Image.class);
        verify(imagePort).save(captor.capture());
        assertThat(captor.getValue().contentType()).isEqualTo(contentType);
    }

    @Test
    void shouldPropagateExceptionWhenSavingFails() {
        doThrow(new RuntimeException("Storage failure")).when(imagePort).save(any(Image.class));

        MockMultipartFile file = new MockMultipartFile(
                "file",
                "avatar.png",
                IMAGE_CONTENT_TYPE,
                IMAGE_CONTENT
        );

        assertThatThrownBy(() -> mockMvc.perform(multipartPut(USER_ID, file)
                        .header(HttpHeaders.AUTHORIZATION, bearer(USER_ID))))
                        .hasCause(new RuntimeException("Storage failure"));
    }

    @Test
    void shouldAnswerForbiddenWhenUploadingAnotherUsersAvatar() throws Exception {
        UUID imageOwnerId = UUID.randomUUID();
        UUID attackerId = UUID.randomUUID();

        MockMultipartFile file = new MockMultipartFile(
                "file",
                "avatar.png",
                IMAGE_CONTENT_TYPE,
                IMAGE_CONTENT
        );

        mockMvc.perform(multipartPut(imageOwnerId, file)
                        .header(HttpHeaders.AUTHORIZATION, bearer(attackerId)))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.detail").value("Access denied"));

        verifyNoInteractions(imagePort);
    }

    @Test
    void shouldUploadLargeFile() throws Exception {
        byte[] largeContent = Arrays.copyOf(IMAGE_CONTENT, 1024 * 1024); // 1 MB
        MockMultipartFile file = new MockMultipartFile(
                "file",
                "large_avatar.png",
                IMAGE_CONTENT_TYPE,
                largeContent
        );

        mockMvc.perform(multipartPut(USER_ID, file)
                        .header(HttpHeaders.AUTHORIZATION, bearer(USER_ID)))
                .andExpect(status().isNoContent());

        ArgumentCaptor<Image> captor = ArgumentCaptor.forClass(Image.class);
        verify(imagePort).save(captor.capture());
        assertThat(captor.getValue().contentLength()).isEqualTo(largeContent.length);
    }

    @Test
    void shouldUploadFileWithOriginalFilename() throws Exception {
        MockMultipartFile file = new MockMultipartFile(
                "file",
                "my-custom-avatar.jpg",
                "image/jpeg",
                IMAGE_CONTENT
        );

        mockMvc.perform(multipartPut(USER_ID, file)
                        .header(HttpHeaders.AUTHORIZATION, bearer(USER_ID)))
                .andExpect(status().isNoContent());

        verify(imagePort).save(any(Image.class));
    }

    @Test
    void shouldFindAvatarAndReturnItWhenUserIsOwner() throws Exception {
        Image image = image(USER_ID);
        when(imagePort.find(USER_ID)).thenReturn(Optional.of(image));

        mockMvc.perform(get("/api/v2/avatars/{id}", USER_ID)
                        .header(HttpHeaders.AUTHORIZATION, bearer(USER_ID)))
                .andExpect(status().isOk())
                .andExpect(content().contentType(IMAGE_CONTENT_TYPE))
                .andExpect(header().string(HttpHeaders.CONTENT_LENGTH, String.valueOf(IMAGE_CONTENT.length)))
                .andExpect(header().string(HttpHeaders.CACHE_CONTROL, "no-cache, private"))
                .andExpect(content().bytes(IMAGE_CONTENT));

        verify(imagePort).find(USER_ID);
    }

    @Test
    void shouldFindAvatarAndReturnItWhenUserIsAdmin() throws Exception {
        UUID imageOwnerId = UUID.randomUUID();
        when(imagePort.find(imageOwnerId)).thenReturn(Optional.of(image(imageOwnerId)));

        mockMvc.perform(get("/api/v2/avatars/{id}", imageOwnerId)
                        .header(HttpHeaders.AUTHORIZATION, bearerAdmin(USER_ID)))
                .andExpect(status().isOk())
                .andExpect(content().contentType(IMAGE_CONTENT_TYPE))
                .andExpect(content().bytes(IMAGE_CONTENT));

        verify(imagePort).find(imageOwnerId);
    }

    @Test
    void shouldFindOwnAvatarAndReturnItWhenUsingMeEndpoint() throws Exception {
        when(imagePort.find(USER_ID)).thenReturn(Optional.of(image(USER_ID)));

        mockMvc.perform(get("/api/v2/avatars/me")
                        .header(HttpHeaders.AUTHORIZATION, bearer(USER_ID)))
                .andExpect(status().isOk())
                .andExpect(content().contentType(IMAGE_CONTENT_TYPE))
                .andExpect(header().string(HttpHeaders.CONTENT_LENGTH, String.valueOf(IMAGE_CONTENT.length)))
                .andExpect(content().bytes(IMAGE_CONTENT));

        verify(imagePort).find(USER_ID);
    }

    @Test
    void shouldServeAvatarAsOctetStreamWhenStoredContentTypeIsNotValid() throws Exception {
        when(imagePort.find(USER_ID)).thenReturn(Optional.of(image(USER_ID, "not-a-media-type")));

        mockMvc.perform(get("/api/v2/avatars/{id}", USER_ID)
                        .header(HttpHeaders.AUTHORIZATION, bearer(USER_ID)))
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.APPLICATION_OCTET_STREAM))
                .andExpect(content().bytes(IMAGE_CONTENT));
    }

    @Test
    void shouldNotSetContentLengthWhenImageLengthIsUnknown() throws Exception {
        Image unknownLength = new Image(USER_ID, new ByteArrayInputStream(IMAGE_CONTENT), 0, IMAGE_CONTENT_TYPE);
        when(imagePort.find(USER_ID)).thenReturn(Optional.of(unknownLength));

        mockMvc.perform(get("/api/v2/avatars/{id}", USER_ID)
                        .header(HttpHeaders.AUTHORIZATION, bearer(USER_ID)))
                .andExpect(status().isOk())
                .andExpect(header().doesNotExist(HttpHeaders.CONTENT_LENGTH))
                .andExpect(content().bytes(IMAGE_CONTENT));
    }

    @Test
    void shouldRejectFindOwnAvatarRequestWithoutToken() throws Exception {
        mockMvc.perform(get("/api/v2/avatars/me"))
                .andExpect(status().isUnauthorized());

        verifyNoInteractions(imagePort);
    }

    @Test
    void shouldRejectFindOwnAvatarRequestWithMalformedToken() throws Exception {
        mockMvc.perform(get("/api/v2/avatars/me")
                        .header(HttpHeaders.AUTHORIZATION, "******"))
                .andExpect(status().isUnauthorized());

        verifyNoInteractions(imagePort);
    }

    @Test
    void shouldReturnNotFoundWhenOwnAvatarDoesNotExist() throws Exception {
        when(imagePort.find(USER_ID)).thenReturn(Optional.empty());

        mockMvc.perform(get("/api/v2/avatars/me")
                        .header(HttpHeaders.AUTHORIZATION, bearer(USER_ID)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.detail").value("Avatar not found"));

        verify(imagePort).find(USER_ID);
    }

    @Test
    void shouldPropagateExceptionWhenFindingOwnAvatarFails() {
        RuntimeException persistenceFailure = new RuntimeException("Could not find image");
        when(imagePort.find(USER_ID)).thenThrow(persistenceFailure);

        assertThatThrownBy(() -> mockMvc.perform(get("/api/v2/avatars/me")
                        .header(HttpHeaders.AUTHORIZATION, bearer(USER_ID))))
                .hasCause(persistenceFailure);

        verify(imagePort).find(USER_ID);
    }

    @Test
    void shouldAnswerForbiddenWhenFindingAnotherUsersAvatar() throws Exception {
        UUID imageOwnerId = UUID.randomUUID();

        mockMvc.perform(get("/api/v2/avatars/{id}", imageOwnerId)
                        .header(HttpHeaders.AUTHORIZATION, bearer(USER_ID)))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.detail").value("Access denied"));

        verifyNoInteractions(imagePort);
    }

    @Test
    void shouldRejectFindAvatarRequestWithoutToken() throws Exception {
        mockMvc.perform(get("/api/v2/avatars/{id}", USER_ID))
                .andExpect(status().isUnauthorized());

        verifyNoInteractions(imagePort);
    }

    @Test
    void shouldRejectFindAvatarRequestWithMalformedToken() throws Exception {
        mockMvc.perform(get("/api/v2/avatars/{id}", USER_ID)
                        .header(HttpHeaders.AUTHORIZATION, "******"))
                .andExpect(status().isUnauthorized());

        verifyNoInteractions(imagePort);
    }

    @Test
    void shouldRejectFindAvatarRequestWithMalformedImageId() throws Exception {
        mockMvc.perform(get("/api/v2/avatars/not-a-uuid")
                        .header(HttpHeaders.AUTHORIZATION, bearer(USER_ID)))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(imagePort);
    }

    @Test
    void shouldReturnNotFoundWhenAvatarDoesNotExist() throws Exception {
        when(imagePort.find(USER_ID)).thenReturn(Optional.empty());

        mockMvc.perform(get("/api/v2/avatars/{id}", USER_ID)
                        .header(HttpHeaders.AUTHORIZATION, bearer(USER_ID)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.detail").value("Avatar not found"));

        verify(imagePort).find(USER_ID);
    }

    @Test
    void shouldPropagateExceptionWhenFindingAvatarFails() {
        RuntimeException persistenceFailure = new RuntimeException("Could not find image");
        when(imagePort.find(USER_ID)).thenThrow(persistenceFailure);

        assertThatThrownBy(() -> mockMvc.perform(get("/api/v2/avatars/{id}", USER_ID)
                        .header(HttpHeaders.AUTHORIZATION, bearer(USER_ID))))
                .hasCause(persistenceFailure);
    }

    @Test
    void shouldDeleteAvatarAndReturnNoContentWhenUserIsOwner() throws Exception {
        mockMvc.perform(delete("/api/v2/avatars/{id}", USER_ID)
                        .header(HttpHeaders.AUTHORIZATION, bearer(USER_ID)))
                .andExpect(status().isNoContent())
                .andExpect(content().string(""));

        verify(imagePort).delete(USER_ID);
    }

    @Test
    void shouldDeleteAvatarAndReturnNoContentWhenUserIsAdmin() throws Exception {
        UUID imageOwnerId = UUID.randomUUID();

        mockMvc.perform(delete("/api/v2/avatars/{id}", imageOwnerId)
                        .header(HttpHeaders.AUTHORIZATION, bearerAdmin(USER_ID)))
                .andExpect(status().isNoContent())
                .andExpect(content().string(""));

        verify(imagePort).delete(imageOwnerId);
    }

    @Test
    void shouldAnswerForbiddenWhenDeletingAnotherUsersAvatar() throws Exception {
        UUID imageOwnerId = UUID.randomUUID();

        mockMvc.perform(delete("/api/v2/avatars/{id}", imageOwnerId)
                        .header(HttpHeaders.AUTHORIZATION, bearer(USER_ID)))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.detail").value("Access denied"));

        verifyNoInteractions(imagePort);
    }

    @Test
    void shouldRejectDeleteAvatarRequestWithoutToken() throws Exception {
        mockMvc.perform(delete("/api/v2/avatars/{id}", USER_ID))
                .andExpect(status().isUnauthorized());

        verifyNoInteractions(imagePort);
    }

    @Test
    void shouldRejectDeleteAvatarRequestWithMalformedToken() throws Exception {
        mockMvc.perform(delete("/api/v2/avatars/{id}", USER_ID)
                        .header(HttpHeaders.AUTHORIZATION, "******"))
                .andExpect(status().isUnauthorized());

        verifyNoInteractions(imagePort);
    }

    @Test
    void shouldRejectDeleteAvatarRequestWithMalformedImageId() throws Exception {
        mockMvc.perform(delete("/api/v2/avatars/not-a-uuid")
                        .header(HttpHeaders.AUTHORIZATION, bearer(USER_ID)))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(imagePort);
    }

    @Test
    void shouldPropagateExceptionWhenDeletingAvatarFails() {
        RuntimeException persistenceFailure = new RuntimeException("Could not delete image");
        doThrow(persistenceFailure).when(imagePort).delete(USER_ID);

        assertThatThrownBy(() -> mockMvc.perform(delete("/api/v2/avatars/{id}", USER_ID)
                        .header(HttpHeaders.AUTHORIZATION, bearer(USER_ID))))
                .hasCause(persistenceFailure);

        verify(imagePort).delete(USER_ID);
    }

    @Test
    void shouldDeleteOwnAvatarAndReturnNoContentWhenUsingMeEndpoint() throws Exception {
        mockMvc.perform(delete("/api/v2/avatars/me")
                        .header(HttpHeaders.AUTHORIZATION, bearer(USER_ID)))
                .andExpect(status().isNoContent())
                .andExpect(content().string(""));

        verify(imagePort).delete(USER_ID);
    }

    @Test
    void shouldRejectDeleteOwnAvatarRequestWithoutToken() throws Exception {
        mockMvc.perform(delete("/api/v2/avatars/me"))
                .andExpect(status().isUnauthorized());

        verifyNoInteractions(imagePort);
    }

    @Test
    void shouldRejectDeleteOwnAvatarRequestWithMalformedToken() throws Exception {
        mockMvc.perform(delete("/api/v2/avatars/me")
                        .header(HttpHeaders.AUTHORIZATION, "******"))
                .andExpect(status().isUnauthorized());

        verifyNoInteractions(imagePort);
    }

    @Test
    void shouldPropagateExceptionWhenDeletingOwnAvatarFails() {
        RuntimeException persistenceFailure = new RuntimeException("Could not delete image");
        doThrow(persistenceFailure).when(imagePort).delete(USER_ID);

        assertThatThrownBy(() -> mockMvc.perform(delete("/api/v2/avatars/me")
                        .header(HttpHeaders.AUTHORIZATION, bearer(USER_ID))))
                .hasCause(persistenceFailure);

        verify(imagePort).delete(USER_ID);
    }

    private Image image(UUID uuid) {
        return image(uuid, IMAGE_CONTENT_TYPE);
    }

    private Image image(UUID uuid, String contentType) {
        return new Image(
                uuid,
                new ByteArrayInputStream(IMAGE_CONTENT),
                IMAGE_CONTENT.length,
                contentType
        );
    }
}
