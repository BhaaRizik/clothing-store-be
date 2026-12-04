package com.clothingstore.clothing_store_be.exception.auth;

import com.clothingstore.clothing_store_be.constants.ErrorMessages;

public class InvalidCredentialsException extends RuntimeException {

    public InvalidCredentialsException() {
        super(ErrorMessages.INVALID_CREDENTIALS_DETAIL);
    }
}
