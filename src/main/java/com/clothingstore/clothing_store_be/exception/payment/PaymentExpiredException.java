package com.clothingstore.clothing_store_be.exception.payment;

import com.clothingstore.clothing_store_be.constants.ErrorMessages;
import com.clothingstore.clothing_store_be.exception.common.ConflictException;
import com.clothingstore.clothing_store_be.exception.common.ErrorCode;

public class PaymentExpiredException extends ConflictException {

    public PaymentExpiredException() {
        super(ErrorCode.PAYMENT_EXPIRED, ErrorMessages.PAYMENT_EXPIRED_DETAIL);
    }
}
