package com.clothingstore.clothing_store_be.dto.checkout;

import com.clothingstore.clothing_store_be.model.cart.CartItemStatus;

public record UnavailableCheckoutItemResponse(
        String variantId,
        CartItemStatus status) {
}
