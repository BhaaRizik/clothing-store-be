package com.clothingstore.clothing_store_be.dto.order;

public record OrderAddressResponse(
        String city,
        String street,
        String houseNumber,
        String apartment,
        String postalCode,
        String notes) {
}
