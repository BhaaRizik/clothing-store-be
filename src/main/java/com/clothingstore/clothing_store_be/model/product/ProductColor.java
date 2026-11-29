package com.clothingstore.clothing_store_be.model.product;

import java.util.Map;

public record ProductColor(String code, Map<String, String> name, String hexCode) {
}
