package com.clothingstore.clothing_store_be.model.checkout;

import com.clothingstore.clothing_store_be.model.cart.PricedCartItem;

import java.math.BigDecimal;
import java.util.List;

public record CheckoutQuote(
        List<PricedCartItem> items,
        BigDecimal subtotal,
        BigDecimal deliveryFee,
        BigDecimal total,
        boolean canPay) {
}
