package com.clothingstore.clothing_store_be.constants;

import lombok.AccessLevel;
import lombok.NoArgsConstructor;

@NoArgsConstructor(access = AccessLevel.PRIVATE)
public final class SecurityConstants {

    public static final String ADMIN_ROLE = "ADMIN";
    public static final String HAS_ROLE_ADMIN = "hasRole('" + ADMIN_ROLE + "')";
    public static final String CUSTOMER_ROLE = "CUSTOMER";
    public static final String HAS_ROLE_CUSTOMER = "hasRole('" + CUSTOMER_ROLE + "')";
    public static final String ROLE_AUTHORITY_PREFIX = "ROLE_";
    public static final String ROLES_CLAIM = "roles";
    public static final String EMAIL_CLAIM = "email";
    public static final String JWT_TYPE = "JWT";
    public static final String JWT_SIGNING_KEY_ALGORITHM = "HmacSHA256";
    public static final int MIN_JWT_SECRET_LENGTH = 32;
    public static final String BEARER_TOKEN_TYPE = "Bearer";
    public static final String BEARER_SECURITY_SCHEME = "bearerAuth";
    public static final String BEARER_SCHEME = "bearer";
    public static final String ADMIN_PATH = "/api/v1/admin";
    public static final String ADMIN_PATH_PATTERN = ADMIN_PATH + "/**";
    public static final String ADMIN_CURRENT_ACCOUNT_PATH = "/me";
    public static final String AUTH_PATH = "/api/v1/auth";
    public static final String AUTH_PATH_PATTERN = AUTH_PATH + "/**";
    public static final String ADMIN_LOGIN_PATH = "/admin/login";
    public static final String CUSTOMER_REGISTER_PATH = "/customer/register";
    public static final String CUSTOMER_LOGIN_PATH = "/customer/login";
    public static final String ACCOUNT_PATH = "/api/v1/account";
    public static final String ACCOUNT_PATH_PATTERN = ACCOUNT_PATH + "/**";
    public static final String ACCOUNT_CURRENT_CUSTOMER_PATH = "/me";
    public static final String ACCOUNT_ORDERS_PATH = "/orders";
    public static final String ACCOUNT_ORDER_PATH = "/orders/{orderNumber}";
    public static final String RETRY_AFTER_SECONDS_PROPERTY = "retryAfterSeconds";
    public static final String PBKDF2_PASSWORD_ENCODING_ID = "pbkdf2@SpringSecurity_v5_8";
    public static final String BCRYPT_PASSWORD_ENCODING_ID = "bcrypt";
    public static final int DUMMY_PASSWORD_BYTES = 32;
    public static final String ADMIN_LOGIN_ATTEMPT_PREFIX = "admin:";
    public static final String CUSTOMER_LOGIN_ATTEMPT_PREFIX = "customer:";
    public static final int GUEST_ACCESS_TOKEN_BYTES = 32;
    public static final String GUEST_ACCESS_TOKEN_HASH_ALGORITHM = "SHA-256";
}
