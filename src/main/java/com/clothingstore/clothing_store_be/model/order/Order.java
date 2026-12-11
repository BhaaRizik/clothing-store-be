package com.clothingstore.clothing_store_be.model.order;

import org.springframework.data.annotation.Id;
import org.springframework.data.annotation.Version;
import org.springframework.data.mongodb.core.index.CompoundIndex;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;
import org.springframework.data.mongodb.core.mapping.Field;
import org.springframework.data.mongodb.core.mapping.FieldType;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

@Document("orders")
@CompoundIndex(name = "ix_orders_created_at_id", def = "{'createdAt': -1, '_id': -1}")
@CompoundIndex(name = "ix_orders_fulfillment_status_created_at", def = "{'fulfillmentStatus': 1, 'createdAt': -1}")
@CompoundIndex(name = "ix_orders_customer_id_created_at_id", def = "{'customerId': 1, 'createdAt': -1, '_id': -1}")
public record Order(
        @Id String id,
        @Indexed(name = "uk_orders_order_number", unique = true) String orderNumber,
        @Indexed(name = "uk_orders_checkout_payment_id", unique = true) String checkoutPaymentId,
        @Field(targetType = FieldType.OBJECT_ID) String customerId,
        OrderContact contact,
        OrderFulfillment fulfillment,
        List<OrderItem> items,
        @Field(targetType = FieldType.DECIMAL128) BigDecimal subtotal,
        @Field(targetType = FieldType.DECIMAL128) BigDecimal discountTotal,
        @Field(targetType = FieldType.DECIMAL128) BigDecimal deliveryFee,
        @Field(targetType = FieldType.DECIMAL128) BigDecimal total,
        String currency,
        OrderPaymentStatus paymentStatus,
        OrderFulfillmentStatus fulfillmentStatus,
        String provider,
        String providerPaymentId,
        String accessTokenHash,
        Instant createdAt,
        Instant updatedAt,
        @Version Long version) {
}
