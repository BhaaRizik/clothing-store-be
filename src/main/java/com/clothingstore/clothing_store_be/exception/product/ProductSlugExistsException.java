package com.clothingstore.clothing_store_be.exception.product;

import com.clothingstore.clothing_store_be.constants.ErrorMessages;
import com.clothingstore.clothing_store_be.exception.common.ConflictException;
import com.clothingstore.clothing_store_be.exception.common.ErrorCode;

public class ProductSlugExistsException extends ConflictException {

    public ProductSlugExistsException() {
        super(ErrorCode.PRODUCT_SLUG_EXISTS, ErrorMessages.PRODUCT_SLUG_EXISTS_DETAIL);
    }
}
