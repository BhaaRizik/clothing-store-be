package com.clothingstore.clothing_store_be.constants;

import lombok.AccessLevel;
import lombok.NoArgsConstructor;

@NoArgsConstructor(access = AccessLevel.PRIVATE)
public final class SecurityConstants {

    public static final String ADMIN_ROLE = "ADMIN";
    public static final String HAS_ROLE_ADMIN = "hasRole('" + ADMIN_ROLE + "')";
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
    public static final String RETRY_AFTER_SECONDS_PROPERTY = "retryAfterSeconds";
    public static final String DUMMY_PASSWORD_HASH = "$2y$12$kSN97PHX87k0.oPyNUu.ZOJd8x42cRaMHYSXcvFmxuNkFFRepU9P6";
    public static final int GUEST_ACCESS_TOKEN_BYTES = 32;
    public static final String GUEST_ACCESS_TOKEN_HASH_ALGORITHM = "SHA-256";
}
