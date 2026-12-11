package com.clothingstore.clothing_store_be.dto.auth;

import io.swagger.v3.oas.annotations.media.Schema;

import java.time.Instant;

public record CustomerAuthResponse(
        @Schema(description = "Signed access token to send as Authorization: Bearer <token>")
        String accessToken,
        @Schema(example = "Bearer")
        String tokenType,
        @Schema(example = "2026-01-10T12:00:00Z", description = "ISO-8601 instant when the token expires")
        Instant expiresAt) {
}
