package com.clothingstore.clothing_store_be.exception.auth;

import com.clothingstore.clothing_store_be.constants.ErrorMessages;

public class AuthenticationRequiredException extends RuntimeException {

    public AuthenticationRequiredException() {
        super(ErrorMessages.AUTHENTICATION_REQUIRED_DETAIL);
    }
}
