package com.clothingstore.clothing_store_be.constants;

import lombok.AccessLevel;
import lombok.NoArgsConstructor;

import java.net.URI;

@NoArgsConstructor(access = AccessLevel.PRIVATE)
public final class ErrorMessages {

    public static final URI DEFAULT_PROBLEM_TYPE = URI.create("about:blank");
    public static final String ERROR_PATH_PLACEHOLDER = "${server.error.path}";
    public static final String MISSING_ERROR_PROBLEM_FORMAT = "No problem definition is configured for error code %s";
    public static final String CODE_PROPERTY = "code";
    public static final String ERRORS_PROPERTY = "errors";
    public static final String RESOURCE_NOT_FOUND_TITLE = "Resource not found";
    public static final String CATEGORY_NOT_FOUND_DETAIL = "Category not found.";
    public static final String PRODUCT_NOT_FOUND_DETAIL = "Product not found.";
    public static final String CART_NOT_FOUND_DETAIL = "Cart not found.";
    public static final String CART_ITEM_NOT_FOUND_DETAIL = "Cart item not found.";
    public static final String CONFLICT_TITLE = "Conflict";
    public static final String VARIANT_UNAVAILABLE_DETAIL = "The selected product variant is not available.";
    public static final String INSUFFICIENT_STOCK_DETAIL = "Not enough stock is available for the requested quantity.";
    public static final String CART_ITEM_LIMIT_EXCEEDED_DETAIL =
            "The requested quantity exceeds the maximum allowed for one cart item.";
    public static final String CART_CONFLICT_DETAIL = "The cart was modified concurrently. Please reload it and try again.";
    public static final String AUTHENTICATION_REQUIRED_TITLE = "Authentication required";
    public static final String AUTHENTICATION_REQUIRED_DETAIL = "A valid access token is required to access this resource.";
    public static final String ADMIN_ACCESS_REVOKED_DETAIL = "The access token does not belong to an active administrator.";
    public static final String ACCOUNT_ACCESS_REVOKED_DETAIL = "The access token does not belong to an active account.";
    public static final String EMAIL_ALREADY_REGISTERED_DETAIL = "An account with this email address already exists.";
    public static final String ACCESS_DENIED_TITLE = "Access denied";
    public static final String ACCESS_DENIED_DETAIL = "You do not have permission to access this resource.";
    public static final String INVALID_CREDENTIALS_TITLE = "Invalid credentials";
    public static final String INVALID_CREDENTIALS_DETAIL = "The email or password is incorrect.";
    public static final String TOO_MANY_LOGIN_ATTEMPTS_TITLE = "Too many login attempts";
    public static final String TOO_MANY_LOGIN_ATTEMPTS_DETAIL = "Too many failed login attempts. Please try again later.";
    public static final String MISSING_HEADER_MESSAGE = "must be provided";
    public static final String MALFORMED_REQUEST_BODY_MESSAGE = "request body is missing or malformed";
    public static final String MISSING_PRODUCT_CATEGORY_FORMAT =
            "Data integrity error: product %s references a missing category";
    public static final String CART_EMPTY_DETAIL = "The cart is empty.";
    public static final String CHECKOUT_ITEMS_UNAVAILABLE_DETAIL =
            "Some cart items are no longer available in the requested quantity.";
    public static final String CHECKOUT_TOTAL_CHANGED_DETAIL = "The order total has changed. Please review the new total.";
    public static final String PAYMENT_NOT_FOUND_DETAIL = "Payment not found.";
    public static final String PAYMENT_EXPIRED_DETAIL = "The payment session has expired.";
    public static final String ORDER_NOT_FOUND_DETAIL = "Order not found.";
    public static final String ORDER_STATUS_TRANSITION_NOT_ALLOWED_DETAIL =
            "The order cannot move from its current fulfillment status to the requested status.";
    public static final String ORDER_CONFLICT_DETAIL =
            "The order was changed by someone else. Please reload it and try again.";
    public static final String CATEGORY_SLUG_EXISTS_DETAIL = "A category with this slug already exists.";
    public static final String CATEGORY_HAS_ACTIVE_PRODUCTS_DETAIL =
            "The category still has active products. Deactivate them or move them to another category first.";
    public static final String PRODUCT_SLUG_EXISTS_DETAIL = "A product with this slug already exists.";
    public static final String PRODUCT_NOT_ACTIVATABLE_DETAIL =
            "The product can be activated only while its category is active and it has at least one active variant.";
    public static final String PRODUCT_CATEGORY_INACTIVE_DETAIL =
            "An active product cannot be moved to an inactive category. Deactivate the product first.";
    public static final String VARIANT_NOT_FOUND_DETAIL = "Product variant not found.";
    public static final String VARIANT_ALREADY_EXISTS_DETAIL =
            "The product already has a variant with this size and color.";
    public static final String SKU_EXISTS_DETAIL = "Another variant already uses this SKU.";
    public static final String STOCK_CONFLICT_DETAIL =
            "The stock changed since it was loaded, for example because of a sale. Reload it and try again.";
    public static final String CURRENT_STOCK_QUANTITY_PROPERTY = "currentStockQuantity";
    public static final String INVALID_PAYMENT_SIGNATURE_TITLE = "Invalid payment signature";
    public static final String INVALID_PAYMENT_SIGNATURE_DETAIL = "The payment notification could not be verified.";
    public static final String ORDER_NUMBER_GENERATION_FAILED = "Could not generate a unique order number";
    public static final String HASH_ALGORITHM_UNAVAILABLE = "The access token hash algorithm is unavailable";
    public static final String WEBHOOK_SIGNING_UNAVAILABLE = "The webhook signing algorithm is unavailable";
}
