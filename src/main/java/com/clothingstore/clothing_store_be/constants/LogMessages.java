package com.clothingstore.clothing_store_be.constants;

import lombok.AccessLevel;
import lombok.NoArgsConstructor;

@NoArgsConstructor(access = AccessLevel.PRIVATE)
public final class LogMessages {

    public static final String APPLICATION_STARTED = "Clothing Store backend started successfully with active profiles: {}";
    public static final String CART_CREATED = "Guest cart created";
    public static final String CART_CONCURRENT_MODIFICATION = "Concurrent cart modification rejected";
    public static final String CART_EXPIRY_INDEX_CREATED = "Cart expiry index created with expiry {}";
    public static final String CART_EXPIRY_INDEX_UPDATED = "Cart expiry index updated to expiry {}";
    public static final String ADMIN_LOGIN_SUCCEEDED = "Admin login succeeded";
    public static final String ADMIN_LOGIN_FAILED = "Admin login failed";
    public static final String ADMIN_LOGIN_THROTTLED = "Admin login rejected after too many failed attempts";
    public static final String ADMIN_ACCESS_REVOKED =
            "Admin access token rejected: user {} no longer exists, is inactive or is not an admin";
    public static final String CUSTOMER_REGISTERED = "Customer account registered";
    public static final String CUSTOMER_REGISTRATION_REJECTED = "Customer registration rejected: email already registered";
    public static final String CUSTOMER_LOGIN_SUCCEEDED = "Customer login succeeded";
    public static final String CUSTOMER_LOGIN_FAILED = "Customer login failed";
    public static final String CUSTOMER_LOGIN_THROTTLED = "Customer login rejected after too many failed attempts";
    public static final String ACCOUNT_ACCESS_REVOKED =
            "Account access token rejected: user {} no longer exists or is inactive";
    public static final String UNHANDLED_REQUEST_EXCEPTION = "Unhandled exception while processing request";
    public static final String FRAMEWORK_SERVER_ERROR = "Server error while processing request";
    public static final String DATA_STORE_UNAVAILABLE = "Data store unavailable while processing request: {} caused by {}";
    public static final String ERROR_FALLBACK_SERVER_ERROR = "Server error forwarded to the error fallback endpoint";
    public static final String CONTAINER_ERROR_REPORT_FAILED = "Could not write the container error response: {}";
    public static final String CHECKOUT_PAYMENT_STARTED = "Checkout payment {} started with provider {} as {}";
    public static final String CHECKOUT_PAYMENT_EXPIRED = "Checkout payment {} expired";
    public static final String CHECKOUT_PAYMENT_TRANSITIONED = "Checkout payment {} moved from {} to {}";
    public static final String CHECKOUT_PAYMENT_SUCCEEDED = "Checkout payment {} succeeded with order {}";
    public static final String CHECKOUT_PAYMENT_REFUNDED = "Checkout payment {} refunded because stock for variant {} ran out";
    public static final String CHECKOUT_PAYMENT_NOT_CONFIRMED_BY_PROVIDER =
            "Checkout payment {} was reported succeeded but the provider status is {}; left pending";
    public static final String DUPLICATE_PAYMENT_OUTCOME_IGNORED = "Outcome {} for checkout payment {} ignored; status is {}";
    public static final String UNKNOWN_PROVIDER_PAYMENT_IGNORED = "Payment outcome for unknown provider payment {} ignored";
    public static final String EXISTING_ORDER_REUSED = "Checkout payment {} already has order {}; reusing it";
    public static final String PAYMENT_WEBHOOK_RECEIVED = "Verified payment event {} for provider payment {} with outcome {}";
    public static final String PAYMENT_WEBHOOK_REJECTED = "Payment webhook rejected: signature verification failed";
    public static final String ORDER_CREATED = "Order {} created for checkout payment {}";
    public static final String ORDER_NUMBER_COLLISION = "Order number collision on attempt {}; retrying";
    public static final String ORDER_FULFILLMENT_STATUS_UPDATED = "Order {} fulfillment status changed from {} to {} by admin {}";
    public static final String ORDER_FULFILLMENT_STATUS_CONFLICT =
            "Fulfillment status update of order {} by admin {} rejected: the order was changed concurrently";
    public static final String ORDER_FULFILLMENT_TRANSITION_REJECTED =
            "Fulfillment status update of order {} by admin {} rejected: {} to {} is not allowed";
    public static final String MOCK_PAYMENT_PER_BOOT_KEY =
            "No mock payment webhook secret configured; using a random per-boot signing key";
    public static final String ADMIN_CATEGORY_CREATED = "Category {} created by admin {}";
    public static final String ADMIN_CATEGORY_UPDATED = "Category {} updated by admin {}";
    public static final String ADMIN_CATEGORY_STATUS_CHANGED = "Category {} active set to {} by admin {}";
    public static final String ADMIN_CATEGORY_SLUG_REJECTED =
            "Category creation by admin {} rejected: the slug already exists";
    public static final String ADMIN_CATEGORY_DEACTIVATION_REJECTED =
            "Deactivation of category {} by admin {} rejected: it still has active products";
    public static final String ADMIN_PRODUCT_CREATED = "Product {} created by admin {}";
    public static final String ADMIN_PRODUCT_UPDATED = "Product {} updated by admin {}";
    public static final String ADMIN_PRODUCT_STATUS_CHANGED = "Product {} active set to {} by admin {}";
    public static final String ADMIN_PRODUCT_SLUG_REJECTED =
            "Product creation by admin {} rejected: the slug already exists";
    public static final String ADMIN_PRODUCT_ACTIVATION_REJECTED =
            "Activation of product {} by admin {} rejected: inactive category or no active variant";
    public static final String ADMIN_PRODUCT_CATEGORY_CHANGE_REJECTED =
            "Update of active product {} by admin {} rejected: the target category is inactive";
    public static final String ADMIN_VARIANT_CREATED = "Variant {} of product {} created by admin {}";
    public static final String ADMIN_VARIANT_UPDATED = "Variant {} of product {} updated by admin {}";
    public static final String ADMIN_VARIANT_STATUS_CHANGED = "Variant {} of product {} active set to {} by admin {}";
    public static final String ADMIN_VARIANT_OPTIONS_REJECTED =
            "Variant change on product {} by admin {} rejected: the size and color already exist";
    public static final String ADMIN_VARIANT_SKU_REJECTED =
            "Variant change on product {} by admin {} rejected: the SKU already exists";
    public static final String ADMIN_VARIANT_STOCK_UPDATED =
            "Stock of variant {} of product {} changed from {} to {} by admin {}";
    public static final String ADMIN_VARIANT_STOCK_CONFLICT =
            "Stock update of variant {} of product {} by admin {} rejected: expected {} but the stock is {}";
    public static final String MOCK_PAYMENTS_ACTIVE =
            "Mock payment provider is active: payments are simulated and nothing is charged";
    public static final String CHECKOUT_PAYMENT_AMOUNT_MISMATCH =
            "Checkout payment {} was not confirmed: provider payment {} amount or currency differs from the checkout total";
    public static final String LATE_SUCCESS_REFUNDED =
            "Checkout payment {} was already {} when provider payment {} succeeded; refunded";
    public static final String PAYMENT_CONFIRMATION_STEP_FAILED =
            "Payment confirmation step {} failed for checkout payment {}; completed steps undone and payment returned to pending";
    public static final String UNKNOWN_PROVIDER_STATUS = "UNKNOWN";
    public static final String MOCK_PAYMENT_COMPLETED = "Mock provider payment {} completed with outcome {}";
}
