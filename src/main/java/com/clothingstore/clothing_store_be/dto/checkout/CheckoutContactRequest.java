package com.clothingstore.clothing_store_be.dto.checkout;

import com.clothingstore.clothing_store_be.constants.ValidationConstants;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record CheckoutContactRequest(
        @Schema(example = "Dana Levi", description = "2..100 characters")
        @NotBlank(message = ValidationConstants.REQUIRED_MESSAGE)
        @Size(min = ValidationConstants.MIN_FULL_NAME_LENGTH, max = ValidationConstants.MAX_FULL_NAME_LENGTH,
                message = ValidationConstants.FULL_NAME_LENGTH_MESSAGE)
        String fullName,
        @Schema(example = "dana@example.com", description = "At most 254 characters")
        @NotBlank(message = ValidationConstants.REQUIRED_MESSAGE)
        @Email(message = ValidationConstants.EMAIL_FORMAT_MESSAGE)
        @Size(max = ValidationConstants.MAX_EMAIL_LENGTH, message = ValidationConstants.EMAIL_LENGTH_MESSAGE)
        String email,
        @Schema(example = "+972 50-123-4567", description = "7..20 digits, spaces, parentheses or hyphens, optional leading +")
        @NotBlank(message = ValidationConstants.REQUIRED_MESSAGE)
        @Pattern(regexp = ValidationConstants.PHONE_REGEX, message = ValidationConstants.PHONE_MESSAGE)
        String phone) {
}
