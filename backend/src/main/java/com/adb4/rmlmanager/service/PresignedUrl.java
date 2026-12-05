package com.adb4.rmlmanager.service;

import java.time.Instant;

/**
 * A presigned GET URL together with the instant it stops being accepted. The
 * expiry is read from the presigner's own result rather than recomputed from
 * the configured TTL, so the two cannot drift apart.
 */
public record PresignedUrl(String url, Instant expiresAt) {}
