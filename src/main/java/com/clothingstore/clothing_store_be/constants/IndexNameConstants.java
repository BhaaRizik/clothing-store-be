package com.clothingstore.clothing_store_be.constants;

import lombok.AccessLevel;
import lombok.NoArgsConstructor;

@NoArgsConstructor(access = AccessLevel.PRIVATE)
public final class IndexNameConstants {

    public static final String PRODUCT_VARIANT_SKU_INDEX = "uk_product_variants_sku";
    public static final String PRODUCT_VARIANT_OPTIONS_INDEX = "uk_product_variants_product_size_color";
}
