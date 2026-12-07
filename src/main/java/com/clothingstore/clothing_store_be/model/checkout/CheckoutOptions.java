package com.clothingstore.clothing_store_be.model.checkout;

import java.util.List;

public record CheckoutOptions(
        List<FulfillmentOption> fulfillmentMethods,
        String currency,
        String paymentProvider) {
}
