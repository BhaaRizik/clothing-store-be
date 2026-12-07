package com.clothingstore.clothing_store_be.config;

import com.clothingstore.clothing_store_be.constants.ValidationConstants;
import com.clothingstore.clothing_store_be.model.order.FulfillmentMethod;
import com.clothingstore.clothing_store_be.validation.AtLeastOneFulfillmentMethodEnabled;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import org.hibernate.validator.constraints.time.DurationMin;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

import java.time.Duration;
import java.util.Map;

@Validated
@AtLeastOneFulfillmentMethodEnabled
@ConfigurationProperties("app.checkout")
public record CheckoutProperties(
        @NotNull @DurationMin(seconds = ValidationConstants.MIN_PAYMENT_TTL_SECONDS) Duration paymentTtl,
        @Positive int orderNumberMaxAttempts,
        @NotEmpty Map<FulfillmentMethod, @NotNull @Valid FulfillmentMethodProperties> fulfillment) {
}
