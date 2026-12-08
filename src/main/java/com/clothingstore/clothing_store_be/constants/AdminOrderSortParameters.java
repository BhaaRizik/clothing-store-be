package com.clothingstore.clothing_store_be.constants;

import lombok.AccessLevel;
import lombok.NoArgsConstructor;

@NoArgsConstructor(access = AccessLevel.PRIVATE)
public final class AdminOrderSortParameters {

    public static final String NEWEST = "newest";
    public static final String OLDEST = "oldest";
    public static final String TOTAL_DESC = "total_desc";
    public static final String TOTAL_ASC = "total_asc";
}
