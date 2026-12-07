package com.clothingstore.clothing_store_be.dto.checkout;

import com.clothingstore.clothing_store_be.dto.common.Money;
import io.swagger.v3.oas.annotations.media.Schema;

import java.util.List;

public record CheckoutQuoteResponse(
        @Schema(description = "Cart lines priced with current catalog prices and stock") List<CheckoutQuoteItemResponse> items,
        @Schema(description = "Sum of lineTotal over lines that are not UNAVAILABLE") Money subtotal,
        @Schema(description = "Fee of the selected fulfillment method") Money deliveryFee,
        @Schema(description = "subtotal plus deliveryFee") Money total,
        @Schema(description = "True when every line is AVAILABLE") boolean canPay) {
}
