package com.clothingstore.clothing_store_be.config;

import com.clothingstore.clothing_store_be.constants.SecurityConstants;
import com.clothingstore.clothing_store_be.constants.ValidationConstants;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import org.hibernate.validator.constraints.time.DurationMin;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

import java.time.Duration;

@Validated
@ConfigurationProperties("app.security.jwt")
public record JwtProperties(
        @NotBlank
        @Size(min = SecurityConstants.MIN_JWT_SECRET_LENGTH, message = ValidationConstants.JWT_SECRET_LENGTH_MESSAGE)
        String secret,
        @NotBlank String issuer,
        @NotNull @DurationMin(seconds = ValidationConstants.MIN_SECURITY_DURATION_SECONDS) Duration accessTokenTtl,
        @NotNull @DurationMin(seconds = ValidationConstants.MIN_SECURITY_DURATION_SECONDS) Duration customerAccessTokenTtl,
        @NotNull @DurationMin(seconds = ValidationConstants.MIN_CLOCK_SKEW_SECONDS) Duration clockSkew) {
}
