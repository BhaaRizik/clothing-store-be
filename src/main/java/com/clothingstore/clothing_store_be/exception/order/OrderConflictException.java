package com.clothingstore.clothing_store_be.exception.order;

import com.clothingstore.clothing_store_be.constants.ErrorMessages;
import com.clothingstore.clothing_store_be.exception.common.ConflictException;
import com.clothingstore.clothing_store_be.exception.common.ErrorCode;

public class OrderConflictException extends ConflictException {

    public OrderConflictException() {
        super(ErrorCode.ORDER_CONFLICT, ErrorMessages.ORDER_CONFLICT_DETAIL);
    }
}
