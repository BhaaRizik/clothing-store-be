package com.clothingstore.clothing_store_be.constants;

import lombok.AccessLevel;
import lombok.NoArgsConstructor;

@NoArgsConstructor(access = AccessLevel.PRIVATE)
public final class AdminOrderConstants {

    public static final String ADMIN_ORDERS_PATH = SecurityConstants.ADMIN_PATH + "/orders";
    public static final String ADMIN_ORDER_PATH = "/{orderNumber}";
    public static final String ADMIN_ORDER_FULFILLMENT_STATUS_PATH = ADMIN_ORDER_PATH + "/fulfillment-status";
    public static final String CREATED_FROM_PARAMETER = "createdFrom";
    public static final String CREATED_TO_PARAMETER = "createdTo";
}
