package com.clothingstore.clothing_store_be.model.category;

import org.springframework.data.annotation.Id;

public record CategoryProductCount(
        @Id String categoryId,
        long productCount,
        long activeProductCount) {
}
