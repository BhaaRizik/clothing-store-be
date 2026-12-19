package com.clothingstore.clothing_store_be.constants;

import lombok.AccessLevel;
import lombok.NoArgsConstructor;

@NoArgsConstructor(access = AccessLevel.PRIVATE)
public final class AdminCatalogConstants {

    public static final String ADMIN_CATEGORIES_PATH = SecurityConstants.ADMIN_PATH + "/categories";
    public static final String ADMIN_CATEGORY_PATH = "/{categoryId}";
    public static final String ADMIN_CATEGORY_STATUS_PATH = ADMIN_CATEGORY_PATH + "/status";
    public static final String ADMIN_CATEGORY_LOCATION_FORMAT = ADMIN_CATEGORIES_PATH + "/%s";
    public static final String ADMIN_PRODUCTS_PATH = SecurityConstants.ADMIN_PATH + "/products";
    public static final String ADMIN_PRODUCT_PATH = "/{productId}";
    public static final String ADMIN_PRODUCT_STATUS_PATH = ADMIN_PRODUCT_PATH + "/status";
    public static final String ADMIN_PRODUCT_LOCATION_FORMAT = ADMIN_PRODUCTS_PATH + "/%s";
    public static final String ADMIN_PRODUCT_VARIANTS_PATH = ADMIN_PRODUCTS_PATH + ADMIN_PRODUCT_PATH + "/variants";
    public static final String ADMIN_PRODUCT_VARIANT_PATH = "/{variantId}";
    public static final String ADMIN_PRODUCT_VARIANT_STATUS_PATH = ADMIN_PRODUCT_VARIANT_PATH + "/status";
    public static final String ADMIN_PRODUCT_VARIANT_STOCK_PATH = ADMIN_PRODUCT_VARIANT_PATH + "/stock";
    public static final String ADMIN_PRODUCT_VARIANT_LOCATION_FORMAT = ADMIN_PRODUCTS_PATH + "/%s/variants/%s";
}
