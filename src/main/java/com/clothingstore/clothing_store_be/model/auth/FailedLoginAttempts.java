package com.clothingstore.clothing_store_be.model.auth;

import java.time.Instant;

public record FailedLoginAttempts(
        int failureCount,
        Instant expiresAt) {
}
