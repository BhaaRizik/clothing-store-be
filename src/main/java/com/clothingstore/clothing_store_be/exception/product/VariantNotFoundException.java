package com.clothingstore.clothing_store_be.exception.product;

import com.clothingstore.clothing_store_be.constants.ErrorMessages;
import com.clothingstore.clothing_store_be.exception.common.ErrorCode;
import com.clothingstore.clothing_store_be.exception.common.ResourceNotFoundException;

public class VariantNotFoundException extends ResourceNotFoundException {

    public VariantNotFoundException() {
        super(ErrorCode.VARIANT_NOT_FOUND, ErrorMessages.VARIANT_NOT_FOUND_DETAIL);
    }
}
