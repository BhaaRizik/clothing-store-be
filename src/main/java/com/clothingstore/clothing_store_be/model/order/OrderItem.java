package com.clothingstore.clothing_store_be.model.order;

import com.clothingstore.clothing_store_be.model.product.ProductColor;
import com.clothingstore.clothing_store_be.model.product.ProductImage;
import org.springframework.data.mongodb.core.mapping.Field;
import org.springframework.data.mongodb.core.mapping.FieldType;

import java.math.BigDecimal;
import java.util.Map;

public record OrderItem(
        @Field(targetType = FieldType.OBJECT_ID) String productId,
        @Field(targetType = FieldType.OBJECT_ID) String variantId,
        String sku,
        Map<String, String> productName,
        String productSlug,
        ProductImage image,
        String size,
        ProductColor color,
        int quantity,
        @Field(targetType = FieldType.DECIMAL128) BigDecimal unitPrice,
        @Field(targetType = FieldType.DECIMAL128) BigDecimal lineTotal) {
}
