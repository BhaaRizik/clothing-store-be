package com.clothingstore.clothing_store_be.constants;

import lombok.AccessLevel;
import lombok.NoArgsConstructor;

import java.util.regex.Pattern;

@NoArgsConstructor(access = AccessLevel.PRIVATE)
public final class CheckoutConstants {

    public static final String CHECKOUT_PATH = "/api/v1/checkout";
    public static final String CHECKOUT_CORS_PATH_PATTERN = CHECKOUT_PATH + "/**";
    public static final String OPTIONS_PATH = "/options";
    public static final String QUOTE_PATH = "/quote";
    public static final String PAYMENTS_PATH = "/payments";
    public static final String PAYMENT_PATH = "/payments/{paymentId}";
    public static final String PAYMENT_LOCATION_FORMAT = CHECKOUT_PATH + PAYMENTS_PATH + "/%s";
    public static final String CHECKOUT_TOKEN_HEADER = "X-Checkout-Token";
    public static final String RETURN_URL_FORMAT = "%s/checkout/result/%s";
    public static final String PAYMENT_ID_REGEX = "^[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}$";
    public static final Pattern PAYMENT_ID_PATTERN = Pattern.compile(PAYMENT_ID_REGEX);
    public static final String UNAVAILABLE_ITEMS_PROPERTY = "items";
    public static final String TOTAL_PROPERTY = "total";
}
