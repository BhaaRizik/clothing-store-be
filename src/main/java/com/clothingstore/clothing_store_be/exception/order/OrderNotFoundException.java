package com.clothingstore.clothing_store_be.exception.order;

import com.clothingstore.clothing_store_be.constants.ErrorMessages;
import com.clothingstore.clothing_store_be.exception.common.ErrorCode;
import com.clothingstore.clothing_store_be.exception.common.ResourceNotFoundException;

public class OrderNotFoundException extends ResourceNotFoundException {

    public OrderNotFoundException() {
        super(ErrorCode.ORDER_NOT_FOUND, ErrorMessages.ORDER_NOT_FOUND_DETAIL);
    }
}
