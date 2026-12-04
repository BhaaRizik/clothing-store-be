package com.clothingstore.clothing_store_be.exception.auth;

import com.clothingstore.clothing_store_be.constants.ErrorMessages;
import lombok.Getter;

@Getter
public class TooManyLoginAttemptsException extends RuntimeException {

    private final long retryAfterSeconds;

    public TooManyLoginAttemptsException(long retryAfterSeconds) {
        super(ErrorMessages.TOO_MANY_LOGIN_ATTEMPTS_DETAIL);
        this.retryAfterSeconds = retryAfterSeconds;
    }
}
