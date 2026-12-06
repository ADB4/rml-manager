package com.adb4.rmlmanager.controller;

import com.adb4.rmlmanager.dto.response.DownloadResponse;
import com.adb4.rmlmanager.exception.ResourceNotFoundException;
import com.adb4.rmlmanager.repository.AppUserRepository;
import com.adb4.rmlmanager.service.GeometryService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.restdocs.test.autoconfigure.AutoConfigureRestDocs;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.restdocs.mockmvc.RestDocumentationRequestBuilders;
import org.springframework.security.test.context.support.WithMockUser;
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
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(GeometryController.class)
@AutoConfigureRestDocs
@Import(com.adb4.rmlmanager.security.SecurityConfig.class)  // real chain: CSRF disabled, HTTP Basic entry point
class GeometryControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private GeometryService geometryService;

    @MockitoBean
    private AppUserRepository appUserRepository;

    private static final UUID GEOMETRY_ID = UUID.randomUUID();
    private static final String URL = "http://localhost:9000/rml-assets/geometry/chair-01/lod0/v1/chair.glb?X-Amz-Signature=abc";
    private static final Instant EXPIRES_AT = Instant.parse("2026-12-05T12:15:00Z");

    // ---- GET /api/geometries/{id}/download ----

    @Test
    @WithMockUser
    void download_returns200WithPresignedUrl() throws Exception {
        when(geometryService.download(GEOMETRY_ID)).thenReturn(new DownloadResponse(URL, EXPIRES_AT));

        mockMvc.perform(RestDocumentationRequestBuilders.get("/api/geometries/{id}/download", GEOMETRY_ID))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.url").value(URL))
                .andExpect(jsonPath("$.expiresAt").value("2026-12-05T12:15:00Z"))
                .andDo(document("geometry-download",
                        pathParameters(
                                parameterWithName("id").description("Geometry identifier (UUID); any version, not only the latest")
                        ),
                        responseFields(
                                fieldWithPath("url").description("Presigned S3 GET URL; the response is an attachment with the original file name"),
                                fieldWithPath("expiresAt").description("Instant after which the URL stops working (storage.s3.presigned-url-expiration)")
                        )));
    }

    @Test
    @WithMockUser
    void download_whenGeometryNotFound_returns404ProblemDetail() throws Exception {
        when(geometryService.download(GEOMETRY_ID))
                .thenThrow(new ResourceNotFoundException("Geometry", "id", GEOMETRY_ID));

        mockMvc.perform(get("/api/geometries/{id}/download", GEOMETRY_ID))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.title").value("Resource Not Found"));
    }

    @Test
    void download_unauthenticated_returns401() throws Exception {
        mockMvc.perform(get("/api/geometries/{id}/download", GEOMETRY_ID))
                .andExpect(status().isUnauthorized());
    }
}
