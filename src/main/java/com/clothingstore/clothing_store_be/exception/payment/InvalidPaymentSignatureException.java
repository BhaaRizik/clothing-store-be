package com.clothingstore.clothing_store_be.exception.payment;

import com.clothingstore.clothing_store_be.constants.ErrorMessages;

public class InvalidPaymentSignatureException extends RuntimeException {

    public InvalidPaymentSignatureException() {
        super(ErrorMessages.INVALID_PAYMENT_SIGNATURE_DETAIL);
    }

    public InvalidPaymentSignatureException(Throwable cause) {
        super(ErrorMessages.INVALID_PAYMENT_SIGNATURE_DETAIL, cause);
    }
}
