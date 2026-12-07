package com.clothingstore.clothing_store_be.exception.checkout;

import com.clothingstore.clothing_store_be.constants.CheckoutConstants;
import com.clothingstore.clothing_store_be.constants.ErrorMessages;
import com.clothingstore.clothing_store_be.dto.common.Money;
import com.clothingstore.clothing_store_be.exception.common.ConflictException;
import com.clothingstore.clothing_store_be.exception.common.ErrorCode;

import java.util.Map;

public class CheckoutTotalChangedException extends ConflictException {

    public CheckoutTotalChangedException(Money currentTotal) {
        super(ErrorCode.CHECKOUT_TOTAL_CHANGED, ErrorMessages.CHECKOUT_TOTAL_CHANGED_DETAIL,
                Map.of(CheckoutConstants.TOTAL_PROPERTY, currentTotal));
    }
}
