package com.clothingstore.clothing_store_be.exception.checkout;

import com.clothingstore.clothing_store_be.constants.CheckoutConstants;
import com.clothingstore.clothing_store_be.constants.ErrorMessages;
import com.clothingstore.clothing_store_be.dto.checkout.UnavailableCheckoutItemResponse;
import com.clothingstore.clothing_store_be.exception.common.ConflictException;
import com.clothingstore.clothing_store_be.exception.common.ErrorCode;

import java.util.List;
import java.util.Map;

public class CheckoutItemsUnavailableException extends ConflictException {

    public CheckoutItemsUnavailableException(List<UnavailableCheckoutItemResponse> unavailableItems) {
        super(ErrorCode.CHECKOUT_ITEMS_UNAVAILABLE, ErrorMessages.CHECKOUT_ITEMS_UNAVAILABLE_DETAIL,
                Map.of(CheckoutConstants.UNAVAILABLE_ITEMS_PROPERTY, unavailableItems));
    }
}
