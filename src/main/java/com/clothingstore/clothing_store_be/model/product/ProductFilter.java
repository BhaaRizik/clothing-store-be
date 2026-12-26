package com.clothingstore.clothing_store_be.model.product;

import java.math.BigDecimal;
import java.util.List;

public record ProductFilter(
        String searchTerm,
        BigDecimal minPrice,
        BigDecimal maxPrice,
        List<String> sizes,
        List<String> colors) {
}
