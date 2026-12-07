package com.clothingstore.clothing_store_be.exception.checkout;

import com.clothingstore.clothing_store_be.constants.ErrorMessages;
import com.clothingstore.clothing_store_be.exception.common.ConflictException;
import com.clothingstore.clothing_store_be.exception.common.ErrorCode;

public class CartEmptyException extends ConflictException {

    public CartEmptyException() {
        super(ErrorCode.CART_EMPTY, ErrorMessages.CART_EMPTY_DETAIL);
    }
}
