package com.clothingstore.clothing_store_be.dto.checkout;

import com.clothingstore.clothing_store_be.dto.common.MoneyRequest;
import com.clothingstore.clothing_store_be.validation.AddressRequiredForDelivery;
import com.clothingstore.clothing_store_be.validation.EnabledFulfillmentMethod;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;

@AddressRequiredForDelivery
public record StartCheckoutPaymentRequest(
        @NotNull @Valid CheckoutContactRequest contact,
        @Schema(example = "DELIVERY", description = "One of the enabled methods from GET /checkout/options")
        @NotNull @EnabledFulfillmentMethod String fulfillmentMethod,
        @Schema(description = "Required for DELIVERY; not stored for PICKUP") @Valid CheckoutAddressRequest address,
        @Schema(description = "Total the customer saw in the quote; must equal the current server total")
        @NotNull @Valid MoneyRequest expectedTotal) {
}
