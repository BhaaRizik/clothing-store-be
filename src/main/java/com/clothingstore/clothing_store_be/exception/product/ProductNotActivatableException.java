package com.clothingstore.clothing_store_be.exception.product;

import com.clothingstore.clothing_store_be.exception.common.ConflictException;
import com.clothingstore.clothing_store_be.exception.common.ErrorCode;

public class ProductNotActivatableException extends ConflictException {

    public ProductNotActivatableException(String detail) {
        super(ErrorCode.PRODUCT_NOT_ACTIVATABLE, detail);
    }
}
