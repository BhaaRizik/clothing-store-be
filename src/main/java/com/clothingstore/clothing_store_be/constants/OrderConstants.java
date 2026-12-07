package com.clothingstore.clothing_store_be.constants;

import lombok.AccessLevel;
import lombok.NoArgsConstructor;

import java.util.regex.Pattern;

@NoArgsConstructor(access = AccessLevel.PRIVATE)
public final class OrderConstants {

    public static final String ORDERS_PATH = "/api/v1/orders";
    public static final String ORDERS_CORS_PATH_PATTERN = ORDERS_PATH + "/**";
    public static final String ORDER_PATH = "/{orderNumber}";
    public static final String ORDER_TOKEN_HEADER = "X-Order-Token";
    public static final String ORDER_NUMBER_FORMAT = "CS-%s-%s";
    public static final String ORDER_NUMBER_DATE_PATTERN = "yyyyMMdd";
    public static final String ORDER_NUMBER_ALPHABET = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";
    public static final int ORDER_NUMBER_RANDOM_LENGTH = 6;
    public static final String ORDER_NUMBER_REGEX = "^CS-[0-9]{8}-[" + ORDER_NUMBER_ALPHABET + "]{6}$";
    public static final Pattern ORDER_NUMBER_PATTERN = Pattern.compile(ORDER_NUMBER_REGEX);
}
