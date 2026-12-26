package com.clothingstore.clothing_store_be.exception.product;

import com.clothingstore.clothing_store_be.constants.ErrorMessages;
import com.clothingstore.clothing_store_be.exception.common.ConflictException;
import com.clothingstore.clothing_store_be.exception.common.ErrorCode;

public class SkuExistsException extends ConflictException {

    public SkuExistsException() {
        super(ErrorCode.SKU_EXISTS, ErrorMessages.SKU_EXISTS_DETAIL);
    }
}
