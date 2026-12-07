package com.clothingstore.clothing_store_be.config;

import com.clothingstore.clothing_store_be.constants.ValidationConstants;
import jakarta.validation.constraints.Pattern;

public record MockPaymentProperties(
        @Pattern(regexp = ValidationConstants.MOCK_WEBHOOK_SECRET_REGEX,
                message = ValidationConstants.MOCK_WEBHOOK_SECRET_LENGTH_MESSAGE)
        String webhookSecret) {
}
