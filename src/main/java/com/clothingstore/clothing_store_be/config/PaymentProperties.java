package com.clothingstore.clothing_store_be.config;

import com.clothingstore.clothing_store_be.constants.ValidationConstants;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;
import org.springframework.validation.annotation.Validated;

@Validated
@ConfigurationProperties("app.payment")
public record PaymentProperties(
        @NotBlank String provider,
        @NotBlank
        @Pattern(regexp = ValidationConstants.ORIGIN_PATTERN, message = ValidationConstants.ORIGIN_PATTERN_MESSAGE)
        String returnBaseUrl,
        @Valid @DefaultValue MockPaymentProperties mock) {
}
