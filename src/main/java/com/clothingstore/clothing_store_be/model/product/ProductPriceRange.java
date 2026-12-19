package com.clothingstore.clothing_store_be.model.product;

import org.springframework.data.mongodb.core.mapping.Field;
import org.springframework.data.mongodb.core.mapping.FieldType;

import java.math.BigDecimal;

public record ProductPriceRange(
        @Field(targetType = FieldType.DECIMAL128) BigDecimal min,
        @Field(targetType = FieldType.DECIMAL128) BigDecimal max) {
}
