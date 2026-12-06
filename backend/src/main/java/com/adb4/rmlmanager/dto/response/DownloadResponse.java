package com.adb4.rmlmanager.dto.response;

import java.time.Instant;

/**
 * A short-lived presigned S3 GET URL for a stored file. Fetching {@code url}
 * needs no credentials until {@code expiresAt}; the response carries the
 * original file name in its Content-Disposition header.
 */
public record DownloadResponse(String url, Instant expiresAt) {}
