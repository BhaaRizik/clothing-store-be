package com.clothingstore.clothing_store_be.exception.product;

import com.clothingstore.clothing_store_be.constants.ErrorMessages;
import com.clothingstore.clothing_store_be.exception.common.ConflictException;
import com.clothingstore.clothing_store_be.exception.common.ErrorCode;

public class VariantAlreadyExistsException extends ConflictException {

    public VariantAlreadyExistsException() {
        super(ErrorCode.VARIANT_ALREADY_EXISTS, ErrorMessages.VARIANT_ALREADY_EXISTS_DETAIL);
    }
}
