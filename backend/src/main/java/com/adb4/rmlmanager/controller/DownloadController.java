package com.adb4.rmlmanager.controller;

import com.adb4.rmlmanager.dto.response.DownloadUrlResponse;
import com.adb4.rmlmanager.service.GeometryService;
import com.adb4.rmlmanager.service.TextureMapService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

/**
 * Download endpoints for stored files. Each returns a JSON body holding a
 * short-lived presigned S3 GET URL rather than proxying the bytes or
 * redirecting: the client fetches the object straight from storage, and a
 * JSON body works the same for browsers and API clients (a 302 would be
 * followed by HTTP clients that forward the Basic credentials to the store).
 *
 * <p>These live apart from {@link GeometryController} and
 * {@link TextureMapController} because those are nested under their parent
 * resource, while downloads address a file by its own id. Authentication is
 * required (enforced globally by SecurityConfig); per-asset authorization
 * ({@code canView}) is layered on in KAN-27.
 */
@RestController
@RequestMapping("/api")
public class DownloadController {

    private final GeometryService geometryService;
    private final TextureMapService textureMapService;

    public DownloadController(GeometryService geometryService, TextureMapService textureMapService) {
        this.geometryService = geometryService;
        this.textureMapService = textureMapService;
    }

    /** Any geometry version can be downloaded by id, not only the latest. */
    @GetMapping("/geometries/{id}/download")
    public DownloadUrlResponse downloadGeometry(@PathVariable UUID id) {
        return geometryService.presignDownload(id);
    }

    @GetMapping("/texture-maps/{id}/download")
    public DownloadUrlResponse downloadTextureMap(@PathVariable UUID id) {
        return textureMapService.presignDownload(id);
    }
}
