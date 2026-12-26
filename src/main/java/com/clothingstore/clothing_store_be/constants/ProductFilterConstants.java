package com.clothingstore.clothing_store_be.constants;

import lombok.AccessLevel;
import lombok.NoArgsConstructor;

import java.util.regex.Pattern;

@NoArgsConstructor(access = AccessLevel.PRIVATE)
public final class ProductFilterConstants {

    public static final String PRODUCT_FILTERS_PATH = "/filters";
    public static final String MIN_PRICE_PARAMETER = "minPrice";
    public static final String MAX_PRICE_PARAMETER = "maxPrice";
    public static final String EFFECTIVE_PRICE_FIELD = ProductSortConstants.EFFECTIVE_PRICE_PROPERTY;
    public static final String TOTAL_COUNT_FIELD = "totalCount";
    public static final String MIN_PRICE_RANGE_FIELD = "min";
    public static final String MAX_PRICE_RANGE_FIELD = "max";
    public static final String CASE_INSENSITIVE_REGEX_OPTIONS = "i";
    public static final Pattern NUMERIC_SIZE_PATTERN = Pattern.compile("\\d+(\\.\\d+)?");
}
