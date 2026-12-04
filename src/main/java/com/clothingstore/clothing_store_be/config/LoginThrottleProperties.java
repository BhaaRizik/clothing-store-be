package com.clothingstore.clothing_store_be.config;

import com.clothingstore.clothing_store_be.constants.ValidationConstants;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import org.hibernate.validator.constraints.time.DurationMin;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

import java.time.Duration;

@Validated
@ConfigurationProperties("app.security.login")
public record LoginThrottleProperties(
        @Positive int maxFailedAttempts,
        @NotNull @DurationMin(seconds = ValidationConstants.MIN_SECURITY_DURATION_SECONDS) Duration lockoutWindow) {
}
