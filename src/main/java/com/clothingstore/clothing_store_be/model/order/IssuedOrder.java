package com.clothingstore.clothing_store_be.model.order;

import java.util.Optional;

public record IssuedOrder(
        Order order,
        Optional<String> accessToken) {
}
