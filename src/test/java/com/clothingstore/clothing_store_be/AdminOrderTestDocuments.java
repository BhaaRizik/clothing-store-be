package com.clothingstore.clothing_store_be;

import com.clothingstore.clothing_store_be.model.order.FulfillmentMethod;
import com.clothingstore.clothing_store_be.model.order.Order;
import com.clothingstore.clothing_store_be.model.order.OrderAddress;
import com.clothingstore.clothing_store_be.model.order.OrderContact;
import com.clothingstore.clothing_store_be.model.order.OrderFulfillment;
import com.clothingstore.clothing_store_be.model.order.OrderFulfillmentStatus;
import com.clothingstore.clothing_store_be.model.order.OrderItem;
import com.clothingstore.clothing_store_be.model.order.OrderPaymentStatus;
import com.clothingstore.clothing_store_be.model.product.ProductColor;
import com.clothingstore.clothing_store_be.model.product.ProductImage;
import lombok.AccessLevel;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@NoArgsConstructor(access = AccessLevel.PRIVATE)
public final class AdminOrderTestDocuments {

    public static final String SHIRT_PRODUCT_ID = "650000000000000000000b01";
    public static final String SHIRT_VARIANT_ID = "650000000000000000000c01";
    public static final String SCARF_PRODUCT_ID = "650000000000000000000b02";
    public static final String SCARF_VARIANT_ID = "650000000000000000000c02";

    public static Order order(String orderNumber, FulfillmentMethod method, OrderFulfillmentStatus status,
            Instant createdAt, String total, Long version) {
        BigDecimal deliveryFee = method == FulfillmentMethod.DELIVERY ? new BigDecimal("30.00") : new BigDecimal("0.00");
        BigDecimal orderTotal = new BigDecimal(total);
        OrderFulfillment fulfillment = method == FulfillmentMethod.DELIVERY
                ? new OrderFulfillment(method, new OrderAddress("Tel Aviv", "Dizengoff", "10", "4", "6100000", "Ring twice"),
                        deliveryFee, null)
                : new OrderFulfillment(method, null, deliveryFee,
                        Map.of("en", "Pick up at Sarona", "he", "איסוף משרונה"));
        List<OrderItem> items = List.of(
                new OrderItem(SHIRT_PRODUCT_ID, SHIRT_VARIANT_ID, "SHIRT-M-BLUE",
                        Map.of("en", "Oxford Shirt", "he", "חולצת אוקספורד"), "oxford-shirt",
                        new ProductImage("/img/shirt-blue.svg", Map.of("en", "Blue shirt", "he", "חולצה כחולה"), "blue"),
                        "M", new ProductColor("blue", Map.of("en", "Blue", "he", "כחול"), "#0000FF"), 2,
                        new BigDecimal("40.00"), new BigDecimal("80.00")),
                new OrderItem(SCARF_PRODUCT_ID, SCARF_VARIANT_ID, "SCARF-OS-RED",
                        Map.of("en", "Wool Scarf"), "wool-scarf",
                        new ProductImage("/img/scarf-red.svg", Map.of("en", "Red scarf"), "red"),
                        "ONE", new ProductColor("red", Map.of("en", "Red"), "#FF0000"), 1,
                        new BigDecimal("20.00"), new BigDecimal("20.00")));
        return new Order(null, orderNumber, "checkout-" + UUID.randomUUID(), null,
                new OrderContact("Dana Levi", "dana@example.test", "+972501234567"), fulfillment, items,
                orderTotal.subtract(deliveryFee), new BigDecimal("0.00"), deliveryFee, orderTotal, "ILS",
                OrderPaymentStatus.PAID, status, "mock", "mock-payment-" + orderNumber, "secret-access-token-hash",
                createdAt, createdAt, version);
    }
}
