package com.clothingstore.clothing_store_be.model.product;

import java.util.Map;

public record ProductImage(String url, Map<String, String> alt, String color) {
}
