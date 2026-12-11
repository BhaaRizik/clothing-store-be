package com.clothingstore.clothing_store_be.constants;

import lombok.AccessLevel;
import lombok.NoArgsConstructor;

import java.util.regex.Pattern;

@NoArgsConstructor(access = AccessLevel.PRIVATE)
public final class ValidationConstants {

    public static final String ORIGIN_PATTERN = "https?://[A-Za-z0-9.-]+(:\\d{1,5})?";
    public static final String ORIGIN_PATTERN_MESSAGE = "must be an explicit origin like https://shop.example.com[:port]";
    public static final String CURRENCY_CODE_PATTERN = "[A-Z]{3}";
    public static final String PRODUCT_SORT_PATTERN = ProductSortParameters.NEWEST + "|" + ProductSortParameters.NAME + "|"
            + ProductSortParameters.PRICE_ASC + "|" + ProductSortParameters.PRICE_DESC;
    public static final String PRODUCT_SORT_MESSAGE = "must be one of: " + ProductSortParameters.NEWEST + ", "
            + ProductSortParameters.NAME + ", " + ProductSortParameters.PRICE_ASC + ", " + ProductSortParameters.PRICE_DESC;
    public static final String CATALOG_SLUG_REGEX = "[a-z0-9]+(-[a-z0-9]+)*";
    public static final Pattern CATALOG_SLUG_PATTERN = Pattern.compile(CATALOG_SLUG_REGEX);
    public static final String CATALOG_SLUG_MESSAGE =
            "must be a lowercase kebab-case slug of at most the configured maximum length";
    public static final String CATALOG_SLUG_MESSAGE_FORMAT =
            "must be a lowercase kebab-case slug of at most %d characters";
    public static final String OBJECT_ID_REGEX = "[0-9a-fA-F]{24}";
    public static final String VARIANT_ID_FORMAT_MESSAGE = "must be a valid product variant id";
    public static final String MAX_VALUE_MESSAGE = "must be less than or equal to the configured maximum";
    public static final String MAX_VALUE_MESSAGE_FORMAT = "must be less than or equal to %d";
    public static final int MIN_CART_ITEM_QUANTITY = 1;
    public static final String CART_ITEM_QUANTITY_RANGE_MESSAGE = "Quantity must be between 1 and the configured maximum.";
    public static final String CART_ITEM_QUANTITY_RANGE_MESSAGE_FORMAT = "Quantity must be between %d and %d.";
    public static final String INVALID_TYPE_MESSAGE_PREFIX = "must be a valid ";
    public static final String UNKNOWN_TYPE_NAME = "value";
    public static final String COMPLETE_ERROR_PROBLEMS_MESSAGE =
            "every configured error code must have a problem definition with a title and detail";
    public static final String MISSING_ERROR_PROBLEM_MESSAGE_FORMAT =
            "error code %s must have a problem definition with a non-blank title and detail";
    public static final String ERROR_PROBLEMS_PROPERTY = "problems";
    public static final int MAX_EMAIL_LENGTH = 254;
    public static final int MAX_PASSWORD_LENGTH = 128;
    public static final String EMAIL_REQUIRED_MESSAGE = "must not be blank";
    public static final String EMAIL_FORMAT_MESSAGE = "must be a well-formed email address";
    public static final String EMAIL_LENGTH_MESSAGE = "must be at most 254 characters";
    public static final String PASSWORD_REQUIRED_MESSAGE = "must not be blank";
    public static final String PASSWORD_LENGTH_MESSAGE = "must be at most 128 characters";
    public static final int MIN_NEW_PASSWORD_LENGTH = 8;
    public static final String NEW_PASSWORD_LENGTH_MESSAGE = "must be between 8 and 128 characters";
    public static final long MIN_SECURITY_DURATION_SECONDS = 1;
    public static final long MIN_CLOCK_SKEW_SECONDS = 0;
    public static final String JWT_SECRET_LENGTH_MESSAGE = "must be at least 32 characters long";
    public static final int MIN_FULL_NAME_LENGTH = 2;
    public static final int MAX_FULL_NAME_LENGTH = 100;
    public static final String FULL_NAME_LENGTH_MESSAGE = "must be between 2 and 100 characters";
    public static final String PHONE_REGEX = "^\\+?[0-9 ()-]{7,20}$";
    public static final String PHONE_MESSAGE = "must be a valid phone number";
    public static final int MAX_CITY_LENGTH = 100;
    public static final String CITY_LENGTH_MESSAGE = "must be at most 100 characters";
    public static final int MAX_STREET_LENGTH = 150;
    public static final String STREET_LENGTH_MESSAGE = "must be at most 150 characters";
    public static final int MAX_HOUSE_NUMBER_LENGTH = 20;
    public static final String HOUSE_NUMBER_LENGTH_MESSAGE = "must be at most 20 characters";
    public static final int MAX_APARTMENT_LENGTH = 20;
    public static final String APARTMENT_LENGTH_MESSAGE = "must be at most 20 characters";
    public static final String POSTAL_CODE_REGEX = "^[0-9A-Za-z -]{3,10}$";
    public static final String POSTAL_CODE_MESSAGE = "must be 3 to 10 letters, digits, spaces or hyphens";
    public static final int MAX_ADDRESS_NOTES_LENGTH = 500;
    public static final String ADDRESS_NOTES_LENGTH_MESSAGE = "must be at most 500 characters";
    public static final String REQUIRED_MESSAGE = "must not be blank";
    public static final String ADDRESS_FIELD = "address";
    public static final String ADDRESS_REQUIRED_MESSAGE = "must be provided for delivery";
    public static final String FULFILLMENT_METHOD_MESSAGE = "must be one of the enabled fulfillment methods";
    public static final String FULFILLMENT_METHOD_MESSAGE_FORMAT = "must be one of: %s";
    public static final String FULFILLMENT_METHOD_SEPARATOR = ", ";
    public static final String MONEY_AMOUNT_REGEX = "^[0-9]{1,10}\\.[0-9]{2}$";
    public static final String MONEY_AMOUNT_MESSAGE = "must be a decimal amount with exactly 2 fraction digits";
    public static final String CURRENCY_CODE_MESSAGE = "must be a 3-letter ISO 4217 currency code";
    public static final String FEE_MINIMUM = "0.00";
    public static final int FEE_INTEGER_DIGITS = 8;
    public static final int FEE_FRACTION_DIGITS = 2;
    public static final long MIN_PAYMENT_TTL_SECONDS = 1;
    public static final String FULFILLMENT_METHOD_ENABLED_MESSAGE = "at least one fulfillment method must be enabled";
    public static final String FULFILLMENT_PROPERTY = "fulfillment";
    public static final String MOCK_WEBHOOK_SECRET_REGEX = "^$|^.{32,}$";
    public static final String MOCK_WEBHOOK_SECRET_LENGTH_MESSAGE = "must be empty or at least 32 characters long";
    public static final String ADMIN_ORDER_SORT_PATTERN = AdminOrderSortParameters.NEWEST + "|"
            + AdminOrderSortParameters.OLDEST + "|" + AdminOrderSortParameters.TOTAL_DESC + "|"
            + AdminOrderSortParameters.TOTAL_ASC;
    public static final String ADMIN_ORDER_SORT_MESSAGE = "must be one of: " + AdminOrderSortParameters.NEWEST + ", "
            + AdminOrderSortParameters.OLDEST + ", " + AdminOrderSortParameters.TOTAL_DESC + ", "
            + AdminOrderSortParameters.TOTAL_ASC;
    public static final String ORDER_NUMBER_MESSAGE = "must be an order number like CS-20261204-K7M2QX";
    public static final String CREATED_RANGE_MESSAGE = "must be earlier than createdTo";
    public static final String CREATED_RANGE_PARAMETERS_MISSING_MESSAGE =
            "the constrained method must declare createdFrom and createdTo parameters";
    public static final String SAME_STATUS_TRANSITIONS_MESSAGE = "a fulfillment status must not transition to itself";
    public static final String SAME_STATUS_TRANSITION_MESSAGE_FORMAT = "%s status %s must not transition to itself";
    public static final String FULFILLMENT_TRANSITIONS_PROPERTY = "fulfillmentTransitions";
}
