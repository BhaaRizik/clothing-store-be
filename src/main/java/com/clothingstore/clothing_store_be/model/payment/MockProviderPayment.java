package com.clothingstore.clothing_store_be.model.payment;

import org.springframework.data.annotation.Id;
import org.springframework.data.annotation.Version;
import org.springframework.data.mongodb.core.mapping.Document;
import org.springframework.data.mongodb.core.mapping.Field;
import org.springframework.data.mongodb.core.mapping.FieldType;

import java.math.BigDecimal;
import java.time.Instant;

@Document("mock_provider_payments")
public record MockProviderPayment(
        @Id String id,
        String checkoutPaymentId,
        @Field(targetType = FieldType.DECIMAL128) BigDecimal amount,
        String currency,
        ProviderPaymentStatus status,
        String returnUrl,
        Instant expiresAt,
        Instant createdAt,
        Instant updatedAt,
        @Version Long version) {
}
