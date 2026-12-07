package com.clothingstore.clothing_store_be.dto.payment;

import io.swagger.v3.oas.annotations.media.Schema;

public record MockPaymentCompletionResponse(
        @Schema(description = "Storefront page the browser returns to") String returnUrl) {
}
