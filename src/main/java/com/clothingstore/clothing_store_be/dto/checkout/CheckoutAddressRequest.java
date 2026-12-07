package com.clothingstore.clothing_store_be.dto.checkout;

import com.clothingstore.clothing_store_be.constants.ValidationConstants;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record CheckoutAddressRequest(
        @Schema(example = "Haifa")
        @NotBlank(message = ValidationConstants.REQUIRED_MESSAGE)
        @Size(max = ValidationConstants.MAX_CITY_LENGTH, message = ValidationConstants.CITY_LENGTH_MESSAGE)
        String city,
        @Schema(example = "Herzl")
        @NotBlank(message = ValidationConstants.REQUIRED_MESSAGE)
        @Size(max = ValidationConstants.MAX_STREET_LENGTH, message = ValidationConstants.STREET_LENGTH_MESSAGE)
        String street,
        @Schema(example = "12")
        @NotBlank(message = ValidationConstants.REQUIRED_MESSAGE)
        @Size(max = ValidationConstants.MAX_HOUSE_NUMBER_LENGTH, message = ValidationConstants.HOUSE_NUMBER_LENGTH_MESSAGE)
        String houseNumber,
        @Schema(example = "4")
        @Size(max = ValidationConstants.MAX_APARTMENT_LENGTH, message = ValidationConstants.APARTMENT_LENGTH_MESSAGE)
        String apartment,
        @Schema(example = "3303112")
        @Pattern(regexp = ValidationConstants.POSTAL_CODE_REGEX, message = ValidationConstants.POSTAL_CODE_MESSAGE)
        String postalCode,
        @Schema(example = "Ring twice")
        @Size(max = ValidationConstants.MAX_ADDRESS_NOTES_LENGTH, message = ValidationConstants.ADDRESS_NOTES_LENGTH_MESSAGE)
        String notes) {
}
