package com.clothingstore.clothing_store_be.dto.common;

import com.clothingstore.clothing_store_be.constants.ValidationConstants;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

public record MoneyRequest(
        @Schema(example = "109.80", description = "Decimal string with exactly 2 fraction digits")
        @NotBlank(message = ValidationConstants.REQUIRED_MESSAGE)
        @Pattern(regexp = ValidationConstants.MONEY_AMOUNT_REGEX, message = ValidationConstants.MONEY_AMOUNT_MESSAGE)
        String amount,
        @Schema(example = "ILS", description = "ISO 4217 currency code")
        @NotBlank(message = ValidationConstants.REQUIRED_MESSAGE)
        @Pattern(regexp = ValidationConstants.CURRENCY_CODE_PATTERN, message = ValidationConstants.CURRENCY_CODE_MESSAGE)
        String currency) {
}
