package com.clothingstore.clothing_store_be.config;

import com.clothingstore.clothing_store_be.model.order.FulfillmentMethod;
import com.clothingstore.clothing_store_be.model.order.OrderFulfillmentStatus;
import com.clothingstore.clothing_store_be.validation.NoSameStatusFulfillmentTransitions;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

import java.util.List;
import java.util.Map;

@Validated
@NoSameStatusFulfillmentTransitions
@ConfigurationProperties("app.orders")
public record OrderFulfillmentTransitionProperties(
        @NotEmpty Map<@NotNull FulfillmentMethod,
                @NotEmpty Map<@NotNull OrderFulfillmentStatus, @NotEmpty List<@NotNull OrderFulfillmentStatus>>>
                fulfillmentTransitions) {
}
