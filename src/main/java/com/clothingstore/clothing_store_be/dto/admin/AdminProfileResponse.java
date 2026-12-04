package com.clothingstore.clothing_store_be.dto.admin;

import io.swagger.v3.oas.annotations.media.Schema;

public record AdminProfileResponse(
        String id,
        String email,
        @Schema(example = "ADMIN")
        String role) {
}
