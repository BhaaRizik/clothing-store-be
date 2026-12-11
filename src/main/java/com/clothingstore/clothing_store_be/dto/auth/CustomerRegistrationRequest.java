package com.clothingstore.clothing_store_be.dto.auth;

import com.clothingstore.clothing_store_be.constants.ValidationConstants;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record CustomerRegistrationRequest(
        @Schema(example = "Dana Levi", description = "2..100 characters")
        @NotBlank(message = ValidationConstants.REQUIRED_MESSAGE)
        @Size(min = ValidationConstants.MIN_FULL_NAME_LENGTH, max = ValidationConstants.MAX_FULL_NAME_LENGTH,
                message = ValidationConstants.FULL_NAME_LENGTH_MESSAGE)
        String fullName,
        @Schema(example = "dana@example.com", description = "At most 254 characters; compared case-insensitively")
        @NotBlank(message = ValidationConstants.EMAIL_REQUIRED_MESSAGE)
        @Email(message = ValidationConstants.EMAIL_FORMAT_MESSAGE)
        @Size(max = ValidationConstants.MAX_EMAIL_LENGTH, message = ValidationConstants.EMAIL_LENGTH_MESSAGE)
        String email,
        @Schema(description = "8..128 characters, no composition rules", format = "password")
        @NotBlank(message = ValidationConstants.PASSWORD_REQUIRED_MESSAGE)
        @Size(min = ValidationConstants.MIN_NEW_PASSWORD_LENGTH, max = ValidationConstants.MAX_PASSWORD_LENGTH,
                message = ValidationConstants.NEW_PASSWORD_LENGTH_MESSAGE)
        String password,
        @Schema(example = "+972 50-123-4567", nullable = true,
                description = "Optional; 7..20 digits, spaces, parentheses or hyphens, optional leading +")
        @Pattern(regexp = ValidationConstants.PHONE_REGEX, message = ValidationConstants.PHONE_MESSAGE)
        String phone) {
}
