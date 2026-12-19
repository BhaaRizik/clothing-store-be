package com.clothingstore.clothing_store_be.dto.common;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;

public record UpdateActiveStatusRequest(
        @Schema(description = "true to activate, false to deactivate") @NotNull Boolean active) {
}
