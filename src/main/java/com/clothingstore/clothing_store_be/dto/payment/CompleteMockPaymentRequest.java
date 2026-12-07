package com.clothingstore.clothing_store_be.dto.payment;

import com.clothingstore.clothing_store_be.model.payment.PaymentOutcome;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;

public record CompleteMockPaymentRequest(
        @Schema(example = "SUCCEEDED") @NotNull PaymentOutcome outcome) {
}
