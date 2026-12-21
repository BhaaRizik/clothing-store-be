package com.clothingstore.clothing_store_be.model.category;

import java.time.Instant;
import java.util.Map;

public record CategoryDetailsUpdate(
        Map<String, String> name,
        Map<String, String> description,
        String imageUrl,
        int displayOrder,
        Instant updatedAt) {
}
