package com.adb4.rmlmanager.dto.response;

import java.time.Instant;

/**
 * A short-lived presigned URL for downloading a stored file directly from
 * object storage. The bytes never pass through this service: the client
 * follows {@code url} itself. The store serves the object as an attachment
 * named {@code fileName} (the name it was uploaded with), and rejects the URL
 * after {@code expiresAt}.
 */
public record DownloadUrlResponse(
        String url,
        String fileName,
        Instant expiresAt
) {}
