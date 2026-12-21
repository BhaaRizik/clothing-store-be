package com.clothingstore.clothing_store_be.exception.category;

import com.clothingstore.clothing_store_be.constants.ErrorMessages;
import com.clothingstore.clothing_store_be.exception.common.ConflictException;
import com.clothingstore.clothing_store_be.exception.common.ErrorCode;

public class CategoryHasActiveProductsException extends ConflictException {

    public CategoryHasActiveProductsException() {
        super(ErrorCode.CATEGORY_HAS_ACTIVE_PRODUCTS, ErrorMessages.CATEGORY_HAS_ACTIVE_PRODUCTS_DETAIL);
    }
}
