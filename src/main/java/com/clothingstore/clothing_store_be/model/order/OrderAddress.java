package com.clothingstore.clothing_store_be.model.order;

public record OrderAddress(
        String city,
        String street,
        String houseNumber,
        String apartment,
        String postalCode,
        String notes) {
}
