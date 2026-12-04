package com.clothingstore.clothing_store_be.dto.auth;

import com.clothingstore.clothing_store_be.constants.ValidationConstants;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record AdminLoginRequest(
        @Schema(example = "admin@local.test", description = "Administrator email address")
        @NotBlank(message = ValidationConstants.EMAIL_REQUIRED_MESSAGE)
        @Email(message = ValidationConstants.EMAIL_FORMAT_MESSAGE)
        @Size(max = ValidationConstants.MAX_EMAIL_LENGTH, message = ValidationConstants.EMAIL_LENGTH_MESSAGE)
        String email,
        @Schema(description = "Administrator password", format = "password")
        @NotBlank(message = ValidationConstants.PASSWORD_REQUIRED_MESSAGE)
        @Size(max = ValidationConstants.MAX_PASSWORD_LENGTH, message = ValidationConstants.PASSWORD_LENGTH_MESSAGE)
        String password) {
}
