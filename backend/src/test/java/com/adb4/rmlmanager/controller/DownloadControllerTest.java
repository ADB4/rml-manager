package com.adb4.rmlmanager.controller;

import com.adb4.rmlmanager.dto.response.DownloadUrlResponse;
import com.adb4.rmlmanager.entity.AppUser;
import com.adb4.rmlmanager.enums.UserRole;
import com.adb4.rmlmanager.exception.ResourceNotFoundException;
import com.adb4.rmlmanager.repository.AppUserRepository;
import com.adb4.rmlmanager.security.AppUserPrincipal;
import com.adb4.rmlmanager.service.GeometryService;
import com.adb4.rmlmanager.service.TextureMapService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.restdocs.test.autoconfigure.AutoConfigureRestDocs;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.restdocs.mockmvc.RestDocumentationRequestBuilders;
import org.springframework.restdocs.payload.FieldDescriptor;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.Instant;
import java.util.UUID;

import static org.mockito.Mockito.when;
import static org.springframework.restdocs.mockmvc.MockMvcRestDocumentation.document;
import static org.springframework.restdocs.payload.PayloadDocumentation.fieldWithPath;
import static org.springframework.restdocs.payload.PayloadDocumentation.responseFields;
import static org.springframework.restdocs.request.RequestDocumentation.parameterWithName;
import static org.springframework.restdocs.request.RequestDocumentation.pathParameters;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(DownloadController.class)
@AutoConfigureRestDocs
@Import(com.adb4.rmlmanager.security.SecurityConfig.class)  // real chain: CSRF disabled, HTTP Basic entry point
class DownloadControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private GeometryService geometryService;

    @MockitoBean
    private TextureMapService textureMapService;

    @MockitoBean
    private AppUserRepository appUserRepository;

    private static final UUID FILE_ID = UUID.randomUUID();
    private static final Instant EXPIRES_AT = Instant.parse("2026-12-05T12:15:00Z");

    private AppUserPrincipal testPrincipal() {
        AppUser user = AppUser.builder()
                .id(UUID.randomUUID())
                .username("testuser")
                .password("encoded")
                .role(UserRole.USER)
                .build();
        return new AppUserPrincipal(user);
    }

    private DownloadUrlResponse sampleDownload(String key, String fileName) {
        String url = "http://localhost:9000/rml-assets/" + key
                + "?response-content-disposition=attachment&X-Amz-Expires=900&X-Amz-Signature=abc123";
        return new DownloadUrlResponse(url, fileName, EXPIRES_AT);
    }

    private FieldDescriptor[] downloadFields() {
        return new FieldDescriptor[] {
                fieldWithPath("url").description("Presigned S3 GET URL; fetch it directly, without credentials"),
                fieldWithPath("fileName").description("Original file name, which the store also sends as the Content-Disposition attachment name"),
                fieldWithPath("expiresAt").description("Instant after which the URL is rejected (TTL set by storage.s3.presigned-url-expiration)")
        };
    }

    // ---- GET /api/geometries/{id}/download ----

    @Test
    void downloadGeometry_returns200WithPresignedUrl() throws Exception {
        when(geometryService.presignDownload(FILE_ID))
                .thenReturn(sampleDownload("geometry/chair-01/lod0/v1/chair.glb", "chair.glb"));

        mockMvc.perform(RestDocumentationRequestBuilders.get("/api/geometries/{id}/download", FILE_ID)
                        .with(user(testPrincipal())))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.url").value(org.hamcrest.Matchers.containsString("X-Amz-Signature=")))
                .andExpect(jsonPath("$.fileName").value("chair.glb"))
                .andExpect(jsonPath("$.expiresAt").value("2026-12-05T12:15:00Z"))
                .andDo(document("geometry-download",
                        pathParameters(
                                parameterWithName("id").description("Geometry identifier (UUID); any version, not only the latest")
                        ),
                        responseFields(downloadFields())));
    }

    @Test
    void downloadGeometry_whenNotFound_returns404ProblemDetail() throws Exception {
        when(geometryService.presignDownload(FILE_ID))
                .thenThrow(new ResourceNotFoundException("Geometry", "id", FILE_ID));

        mockMvc.perform(get("/api/geometries/{id}/download", FILE_ID)
                        .with(user(testPrincipal())))
                .andExpect(status().isNotFound())
                .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.title").value("Resource Not Found"));
    }

    @Test
    void downloadGeometry_unauthenticated_returns401() throws Exception {
        mockMvc.perform(get("/api/geometries/{id}/download", FILE_ID))
                .andExpect(status().isUnauthorized());
    }

    // ---- GET /api/texture-maps/{id}/download ----

    @Test
    void downloadTextureMap_returns200WithPresignedUrl() throws Exception {
        when(textureMapService.presignDownload(FILE_ID))
                .thenReturn(sampleDownload("texture/chair-01/variant/oak/albedo/0123456789abcdef/albedo.png", "albedo.png"));

        mockMvc.perform(RestDocumentationRequestBuilders.get("/api/texture-maps/{id}/download", FILE_ID)
                        .with(user(testPrincipal())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.url").value(org.hamcrest.Matchers.containsString("X-Amz-Signature=")))
                .andExpect(jsonPath("$.fileName").value("albedo.png"))
                .andExpect(jsonPath("$.expiresAt").value("2026-12-05T12:15:00Z"))
                .andDo(document("texture-map-download",
                        pathParameters(
                                parameterWithName("id").description("Texture map identifier (UUID)")
                        ),
                        responseFields(downloadFields())));
    }

    @Test
    void downloadTextureMap_whenNotFound_returns404ProblemDetail() throws Exception {
        when(textureMapService.presignDownload(FILE_ID))
                .thenThrow(new ResourceNotFoundException("TextureMap", "id", FILE_ID));

        mockMvc.perform(get("/api/texture-maps/{id}/download", FILE_ID)
                        .with(user(testPrincipal())))
                .andExpect(status().isNotFound())
                .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.title").value("Resource Not Found"));
    }

    @Test
    void downloadTextureMap_unauthenticated_returns401() throws Exception {
        mockMvc.perform(get("/api/texture-maps/{id}/download", FILE_ID))
                .andExpect(status().isUnauthorized());
    }
}
