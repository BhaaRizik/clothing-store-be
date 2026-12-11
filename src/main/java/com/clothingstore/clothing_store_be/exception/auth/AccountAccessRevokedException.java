package com.clothingstore.clothing_store_be.exception.auth;

import com.clothingstore.clothing_store_be.constants.ErrorMessages;
import org.springframework.security.oauth2.server.resource.InvalidBearerTokenException;

public class AccountAccessRevokedException extends InvalidBearerTokenException {

    public AccountAccessRevokedException() {
        super(ErrorMessages.ACCOUNT_ACCESS_REVOKED_DETAIL);
    }
}
