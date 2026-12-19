package com.clothingstore.clothing_store_be.model.product;

public record AdminProductFilter(
        String searchTerm,
        String categoryId,
        Boolean active) {
}
