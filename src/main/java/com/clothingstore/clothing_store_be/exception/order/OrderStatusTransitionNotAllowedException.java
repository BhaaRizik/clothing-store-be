package com.clothingstore.clothing_store_be.exception.order;

import com.clothingstore.clothing_store_be.constants.ErrorMessages;
import com.clothingstore.clothing_store_be.exception.common.ConflictException;
import com.clothingstore.clothing_store_be.exception.common.ErrorCode;

public class OrderStatusTransitionNotAllowedException extends ConflictException {

    public OrderStatusTransitionNotAllowedException() {
        super(ErrorCode.ORDER_STATUS_TRANSITION_NOT_ALLOWED, ErrorMessages.ORDER_STATUS_TRANSITION_NOT_ALLOWED_DETAIL);
    }
}
