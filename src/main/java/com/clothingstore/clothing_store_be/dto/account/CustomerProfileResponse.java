package com.clothingstore.clothing_store_be.dto.account;

import io.swagger.v3.oas.annotations.media.Schema;

public record CustomerProfileResponse(
        @Schema(example = "Dana Levi")
        String fullName,
        @Schema(example = "dana@example.com")
        String email,
        @Schema(example = "+972 50-123-4567", nullable = true)
        String phone) {
}
