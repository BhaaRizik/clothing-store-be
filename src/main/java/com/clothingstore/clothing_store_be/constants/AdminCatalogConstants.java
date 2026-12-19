package com.clothingstore.clothing_store_be.constants;

import lombok.AccessLevel;
import lombok.NoArgsConstructor;

@NoArgsConstructor(access = AccessLevel.PRIVATE)
public final class AdminCatalogConstants {

    public static final String ADMIN_CATEGORIES_PATH = SecurityConstants.ADMIN_PATH + "/categories";
    public static final String ADMIN_CATEGORY_PATH = "/{categoryId}";
    public static final String ADMIN_CATEGORY_STATUS_PATH = ADMIN_CATEGORY_PATH + "/status";
    public static final String ADMIN_CATEGORY_LOCATION_FORMAT = ADMIN_CATEGORIES_PATH + "/%s";
}
