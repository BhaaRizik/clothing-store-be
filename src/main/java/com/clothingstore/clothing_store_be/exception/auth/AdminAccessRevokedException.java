package com.clothingstore.clothing_store_be.exception.auth;

import com.clothingstore.clothing_store_be.constants.ErrorMessages;
import org.springframework.security.oauth2.server.resource.InvalidBearerTokenException;

public class AdminAccessRevokedException extends InvalidBearerTokenException {

    public AdminAccessRevokedException() {
        super(ErrorMessages.ADMIN_ACCESS_REVOKED_DETAIL);
    }
}
