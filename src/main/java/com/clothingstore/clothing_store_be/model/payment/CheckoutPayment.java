package com.clothingstore.clothing_store_be.model.payment;

import com.clothingstore.clothing_store_be.model.order.OrderContact;
import com.clothingstore.clothing_store_be.model.order.OrderFulfillment;
import com.clothingstore.clothing_store_be.model.order.OrderItem;
import org.springframework.data.annotation.Id;
import org.springframework.data.annotation.Version;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;
import org.springframework.data.mongodb.core.mapping.Field;
import org.springframework.data.mongodb.core.mapping.FieldType;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

@Document("checkout_payments")
public record CheckoutPayment(
        @Id String id,
        String cartId,
        @Field(targetType = FieldType.OBJECT_ID) String customerId,
        CheckoutPaymentStatus status,
        String provider,
        @Indexed(name = "uk_checkout_payments_provider_payment_id", unique = true) String providerPaymentId,
        String redirectUrl,
        String accessTokenHash,
        OrderContact contact,
        OrderFulfillment fulfillment,
        List<OrderItem> items,
        @Field(targetType = FieldType.DECIMAL128) BigDecimal subtotal,
        @Field(targetType = FieldType.DECIMAL128) BigDecimal deliveryFee,
        @Field(targetType = FieldType.DECIMAL128) BigDecimal total,
        String currency,
        Instant expiresAt,
        @Field(targetType = FieldType.OBJECT_ID) String orderId,
        String orderNumber,
        String orderAccessToken,
        Instant createdAt,
        Instant updatedAt,
        @Version Long version) {
}
