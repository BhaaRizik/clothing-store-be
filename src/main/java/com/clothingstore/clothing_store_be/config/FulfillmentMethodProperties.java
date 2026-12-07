package com.clothingstore.clothing_store_be.config;

import com.clothingstore.clothing_store_be.constants.ValidationConstants;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;

import java.math.BigDecimal;
import java.util.Map;

public record FulfillmentMethodProperties(
        boolean enabled,
        @DecimalMin(ValidationConstants.FEE_MINIMUM)
        @Digits(integer = ValidationConstants.FEE_INTEGER_DIGITS, fraction = ValidationConstants.FEE_FRACTION_DIGITS)
        BigDecimal fee,
        Map<String, String> instructions) {
}
