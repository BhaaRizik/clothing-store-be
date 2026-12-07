package com.clothingstore.clothing_store_be.dto.order;

import com.clothingstore.clothing_store_be.dto.common.ImageResponse;
import com.clothingstore.clothing_store_be.dto.common.Money;
import com.clothingstore.clothing_store_be.dto.product.ProductColorResponse;

public record OrderItemResponse(
        String variantId,
        String productId,
        String productSlug,
        String productName,
        ImageResponse image,
        String size,
        ProductColorResponse color,
        int quantity,
        Money unitPrice,
        Money lineTotal) {
}
