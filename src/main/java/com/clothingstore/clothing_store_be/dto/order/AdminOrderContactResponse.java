package com.clothingstore.clothing_store_be.dto.order;

public record AdminOrderContactResponse(
        String fullName,
        String email,
        String phone) {
}
